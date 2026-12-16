java
package com.agoristprotocol.client;

import com.agoristprotocol.game.GameRuntime;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.Perspective;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.WorldSavePath;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class AgoristClient implements ClientModInitializer {
    public static final String MOD_ID = "agoristprotocol";
    private static final int SPACING = 256, FEET = 64;

    /** True only while the Agorist map is loaded, so other worlds stay vanilla. */
    private static volatile boolean active = false;
    private static Perspective previousPerspective;
    private static int padCooldown = 0;

    public static boolean isActive() {
        return active && MinecraftClient.getInstance().world != null;
    }

    private static Path saveFile(MinecraftServer server) {
        return server.getSavePath(WorldSavePath.ROOT).resolve("agorist_save.properties");
    }

    @Override
    public void onInitializeClient() {
        GameRuntime game = GameRuntime.get();

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            active = Files.exists(server.getSavePath(WorldSavePath.ROOT).resolve("agorist_map.txt"));
            if (!active) return;
            game.resetNewGame();
            if (Files.exists(saveFile(server))) {
                try {
                    game.load(saveFile(server));
                } catch (IOException | IllegalArgumentException e) {
                    game.notifyStatus("Save could not be read: " + e.getMessage());
                }
            }
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            if (!active) return;
            try {
                game.save(saveFile(server));
            } catch (IOException e) {
                System.err.println("[agorist] save failed: " + e.getMessage());
            }
            active = false;
        });

        ClientTickEvents.START_CLIENT_TICK.register(client -> {
            if (client.player == null || !isActive()) {
                if (previousPerspective != null) {
                    client.options.setPerspective(previousPerspective);
                    previousPerspective = null;
                }
                return;
            }
            if (previousPerspective == null) previousPerspective = client.options.getPerspective();

            // Third person makes the player model render; CameraMixin then moves the camera overhead.
            client.options.setPerspective(Perspective.THIRD_PERSON_BACK);
            client.player.setYaw(180f); // north is always up, so W/A/S/D match the screen
            client.player.setPitch(0f);
            game.tickWorld();

            // E is the game's action key here, so the vanilla inventory never opens.
            while (client.options.inventoryKey.wasPressed()) talk(client, game);
            checkTransit(client, game);
        });

        HudRenderCallback.EVENT.register((context, tickCounter) -> drawHud(context, game));
    }

    private static GameRuntime.NpcContact nearest(MinecraftClient client, GameRuntime game) {
        for (GameRuntime.NpcContact npc : game.npcsInCurrentZone()) {
            int i = GameRuntime.ZONES.indexOf(npc.zone());

            // Mara stands inside the clinic on the built map.
            double x = npc.id().equals("mara") ? 31.5 : npc.x() + (npc.x() % 1 == 0 ? 0.5 : 0);
            double z = npc.id().equals("mara") ? 21.5 : npc.y() + (npc.y() % 1 == 0 ? 0.5 : 0);

            if (Math.hypot(client.player.getX() - (i * SPACING + x), client.player.getZ() - z) <= 3.0) return npc;
        }
        return null;
    }

    private static void talk(MinecraftClient client, GameRuntime game) {
        GameRuntime.NpcContact npc = nearest(client, game);
        if (npc == null) return;

        String id = npc.id().equals("vex") && game.hasFlag("met_vex") ? "vex_offer" : npc.dialogueId();
        client.setScreen(new DialogueScreen(game, game.dialogue(id)));
    }

    private static void checkTransit(MinecraftClient client, GameRuntime game) {
        if (padCooldown > 0) {
            padCooldown--;
            return;
        }

        int zone = GameRuntime.ZONES.indexOf(game.district());
        double localX = client.player.getX() - zone * SPACING;
        double z = client.player.getZ();
        MinecraftServer server = client.getServer();

        if (server == null) return;

        // After a reload or emergency extraction, bring the player to the district the save says.
        if (localX < 0 || localX > 48) {
            teleport(client, server, zone * SPACING + 19.5, 27.5);
            return;
        }

        if (z < 23 || z >= 26) return;

        int target = localX >= 42 && localX < 45 ? zone + 1 : localX >= 3 && localX < 6 ? zone - 1 : -1;

        if (target < 0 || target >= GameRuntime.ZONES.size()) return;

        padCooldown = 40;

        if (game.travel(GameRuntime.ZONES.get(target))) {
            teleport(client, server, target * SPACING + (target > zone ? 8.5 : 39.5), 24.5);
        }
    }

    private static void teleport(MinecraftClient client, MinecraftServer server, double x, double z) {
        padCooldown = 40;
        var uuid = client.player.getUuid();

        server.execute(() -> {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(uuid);
            if (player != null) player.requestTeleport(x, FEET, z);
        });
    }

    private static void drawHud(DrawContext context, GameRuntime game) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player == null || !isActive() || client.options.hudHidden) return;

        var font = client.textRenderer;
        int width = Math.min(260, context.getScaledWindowWidth() - 12);
        var note = font.wrapLines(Ui.text(game.lastNotification()), width - 12);

        context.fill(6, 6, 6 + width, 62 + note.size() * 11, 0xD8101418);

        context.drawText(font, Ui.text(game.locationName()), 12, 12, 0xFFD19A45, false);

        context.drawText(font,
                Ui.text(String.format("XMR-X %.1f  GOLD %.1fg  DAY %d",
                        game.credits(), game.goldGrams(), game.day())),
                12, 24, 0xFFE0AD58, false);

        context.drawText(font,
                Ui.text(String.format("HP %d/%d  LV %d",
                        game.health(), game.maxHealth(), game.level())),
                12, 36, 0xFFFFFFFF, false);

        context.drawText(font,
                Ui.text(String.format("REP %.0f  HEAT %.0f%%  COLLAPSE %.1f%%",
                        game.generalReputation(), game.heat(), game.collapseIndex())),
                12, 48, 0xFF9BA7A9, false);

        for (int i = 0; i < note.size(); i++) {
            context.drawText(font, note.get(i), 12, 60 + i * 11, 0xFFD0D2D1, false);
        }

        if (client.currentScreen == null && nearest(client, game) != null) {
            String key = client.options.inventoryKey.getBoundKeyLocalizedText().getString();

            context.drawCenteredTextWithShadow(
                    font,
                    Ui.text("[" + key + "] TALK"),
                    context.getScaledWindowWidth() / 2,
                    context.getScaledWindowHeight() - 32,
                    0xFFFFFFFF
            );
        }
    }
}
