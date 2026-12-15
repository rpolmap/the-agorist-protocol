package com.agoristprotocol.client;

import com.agoristprotocol.game.GameRuntime;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public final class AgoristWorldScreen extends Screen {
    private static final int TILE = 16;
    private static final int MAP_W = 96;
    private static final int MAP_H = 72;

    private static final byte GRASS = 0;
    private static final byte ROAD = 1;
    private static final byte SIDEWALK = 2;
    private static final byte WATER = 3;
    private static final byte BUILDING = 4;
    private static final byte RUBBLE = 5;
    private static final byte PARK = 6;
    private static final byte CONCRETE = 7;

    private static final byte[][] MAP = makeMap();

    private float playerX = 18.5f;
    private float playerY = 18.5f;
    private int walkFrame = 0;
    private int ambientTick = 0;
    private boolean showHelp = true;
    private boolean helpWasDown = false;
    private boolean interactWasDown = false;
    private boolean menuWasDown = false;
    private String activeDialogueId = null;
    private int dialogueChoiceIndex = 0;
    private boolean upChoiceWasDown = false;
    private boolean downChoiceWasDown = false;
    private boolean confirmChoiceWasDown = false;

    public AgoristWorldScreen() {
        super(Text.literal("The Agorist Protocol — 2038"));
    }

    private static byte[][] makeMap() {
        byte[][] m = new byte[MAP_H][MAP_W];
        for (int y = 0; y < MAP_H; y++) {
            for (int x = 0; x < MAP_W; x++) {
                int noise = Math.floorMod(x * 31 + y * 17 + x * y * 3, 19);
                m[y][x] = noise == 0 ? RUBBLE : GRASS;
            }
        }
        for (int x = 4; x < MAP_W - 4; x++) {
            m[16][x] = ROAD;
            m[15][x] = SIDEWALK;
            m[17][x] = SIDEWALK;
            m[36][x] = ROAD;
            m[35][x] = SIDEWALK;
            m[37][x] = SIDEWALK;
        }
        for (int y = 4; y < MAP_H - 4; y++) {
            m[y][22] = ROAD;
            m[y][54] = ROAD;
        }
        rect(m, 4, 46, MAP_W - 4, 52, WATER);
        rect(m, 20, 45, 25, 53, ROAD);
        rect(m, 52, 45, 57, 53, ROAD);
        rect(m, 32, 22, 46, 31, PARK);
        rect(m, 14, 18, 26, 25, CONCRETE);
        rect(m, 8, 7, 17, 13, BUILDING);
        rect(m, 27, 7, 38, 13, BUILDING);
        rect(m, 58, 19, 72, 29, BUILDING);
        rect(m, 10, 55, 24, 64, BUILDING);
        rect(m, 34, 55, 50, 64, CONCRETE);
        return m;
    }

    private static void rect(byte[][] m, int x1, int y1, int x2, int y2, byte tile) {
        for (int y = Math.max(0, y1); y < Math.min(MAP_H, y2); y++) {
            for (int x = Math.max(0, x1); x < Math.min(MAP_W, x2); x++) {
                m[y][x] = tile;
            }
        }
    }

    private static boolean inside(int x, int y) {
        return x >= 0 && y >= 0 && x < MAP_W && y < MAP_H;
    }

    private static boolean walkable(float x, float y) {
        int tx = (int) Math.floor(x);
        int ty = (int) Math.floor(y);
        if (!inside(tx, ty)) return false;
        byte t = MAP[ty][tx];
        return t != BUILDING && t != WATER && t != RUBBLE;
    }

    @Override
    public void tick() {
        ambientTick++;
        if (client == null || client.getWindow() == null) return;
        long h = client.getWindow().getHandle();

        boolean helpDown = down(h, GLFW.GLFW_KEY_H);
        if (helpDown && !helpWasDown) showHelp = !showHelp;
        helpWasDown = helpDown;

        boolean menuDown = down(h, GLFW.GLFW_KEY_M) || down(h, GLFW.GLFW_KEY_TAB);
        if (menuDown && !menuWasDown && activeDialogueId == null && client != null) {
            client.setScreen(new AgoristScreen(AgoristScreen.Page.CONTRACTS));
            menuWasDown = menuDown;
            return;
        }
        menuWasDown = menuDown;

        if (activeDialogueId != null) {
            GameRuntime.DialogueNode node = GameRuntime.get().dialogue(activeDialogueId);
            if (node != null && !node.choices().isEmpty()) {
                boolean upDown = down(h, GLFW.GLFW_KEY_UP) || down(h, GLFW.GLFW_KEY_W);
                boolean dnDown = down(h, GLFW.GLFW_KEY_DOWN) || down(h, GLFW.GLFW_KEY_S);
                boolean okDown = down(h, GLFW.GLFW_KEY_ENTER) || down(h, GLFW.GLFW_KEY_E) || down(h, GLFW.GLFW_KEY_SPACE);
                if (upDown && !upChoiceWasDown) {
                    dialogueChoiceIndex = (dialogueChoiceIndex - 1 + node.choices().size()) % node.choices().size();
                }
                if (dnDown && !downChoiceWasDown) {
                    dialogueChoiceIndex = (dialogueChoiceIndex + 1) % node.choices().size();
                }
                if (okDown && !confirmChoiceWasDown) {
                    GameRuntime.DialogueChoice ch = node.choices().get(dialogueChoiceIndex);
                    String next = GameRuntime.get().choose(ch);
                    if (next == null || next.isBlank() || "END".equalsIgnoreCase(next) || GameRuntime.get().dialogue(next) == null) {
                        activeDialogueId = null;
                        dialogueChoiceIndex = 0;
                    } else {
                        activeDialogueId = next;
                        dialogueChoiceIndex = 0;
                    }
                }
                upChoiceWasDown = upDown;
                downChoiceWasDown = dnDown;
                confirmChoiceWasDown = okDown;
            } else {
                activeDialogueId = null;
            }
            return;
        }

        boolean eDown = down(h, GLFW.GLFW_KEY_E);
        if (eDown && !interactWasDown) {
            GameRuntime.NpcContact nearest = nearestNpc();
            if (nearest != null) {
                activeDialogueId = nearest.dialogueId();
                dialogueChoiceIndex = 0;
            } else {
                GameRuntime.get().notifyStatus("No contact within reach. Walk near a contact or press [M].");
            }
        }
        interactWasDown = eDown;

        float dx = 0f;
        float dy = 0f;
        if (down(h, GLFW.GLFW_KEY_A) || down(h, GLFW.GLFW_KEY_LEFT)) dx -= 1f;
        if (down(h, GLFW.GLFW_KEY_D) || down(h, GLFW.GLFW_KEY_RIGHT)) dx += 1f;
        if (down(h, GLFW.GLFW_KEY_W) || down(h, GLFW.GLFW_KEY_UP)) dy -= 1f;
        if (down(h, GLFW.GLFW_KEY_S) || down(h, GLFW.GLFW_KEY_DOWN)) dy += 1f;

        if (dx != 0f || dy != 0f) {
            float len = (float) Math.sqrt(dx * dx + dy * dy);
            dx /= len;
            dy /= len;
            float speed = down(h, GLFW.GLFW_KEY_LEFT_SHIFT) ? 0.19f : 0.115f;
            move(dx * speed, dy * speed);
            walkFrame++;
        }
    }

    private GameRuntime.NpcContact nearestNpc() {
        List<GameRuntime.NpcContact> list = GameRuntime.get().npcsInCurrentZone();
        GameRuntime.NpcContact best = null;
        float bestDist = 4.5f;
        for (GameRuntime.NpcContact n : list) {
            float d = (float) Math.hypot(n.x() - playerX, n.y() - playerY);
            if (d < bestDist) {
                bestDist = d;
                best = n;
            }
        }
        return best;
    }

    private void move(float dx, float dy) {
        if (walkable(playerX + dx, playerY)) playerX += dx;
        if (walkable(playerX, playerY + dy)) playerY += dy;
        playerX = clamp(playerX, 1.5f, MAP_W - 1.5f);
        playerY = clamp(playerY, 1.5f, MAP_H - 1.5f);
    }

    private static boolean down(long window, int key) {
        try { return GLFW.glfwGetKey(window, key) == GLFW.GLFW_PRESS; }
        catch (Throwable ignored) { return false; }
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0xFF06090F);
        float camX = clamp(playerX * TILE - width / 2f, 0f, Math.max(0f, MAP_W * TILE - width));
        float camY = clamp(playerY * TILE - height / 2f, 0f, Math.max(0f, MAP_H * TILE - height));

        int startX = Math.max(0, (int) (camX / TILE));
        int endX = Math.min(MAP_W - 1, (int) ((camX + width) / TILE) + 1);
        int startY = Math.max(0, (int) (camY / TILE));
        int endY = Math.min(MAP_H - 1, (int) ((camY + height) / TILE) + 1);

        for (int y = startY; y <= endY; y++) {
            for (int x = startX; x <= endX; x++) {
                int sx = Math.round(x * TILE - camX);
                int sy = Math.round(y * TILE - camY);
                drawTile(ctx, sx, sy, MAP[y][x], x, y);
            }
        }

        for (GameRuntime.NpcContact npc : GameRuntime.get().npcsInCurrentZone()) {
            int nx = Math.round(npc.x() * TILE - camX);
            int ny = Math.round(npc.y() * TILE - camY);
            ctx.fill(nx - 5, ny - 6, nx + 5, ny + 6, 0xFFE5A84B);
            ctx.drawText(textRenderer, npc.name() + " [E]", nx - 16, ny - 16, 0xFFFFE082, true);
        }

        drawPlayer(ctx, Math.round(playerX * TILE - camX), Math.round(playerY * TILE - camY));
        drawHud(ctx);

        if (activeDialogueId != null) {
            drawDialogueBox(ctx);
        }
        super.render(ctx, mouseX, mouseY, delta);
    }

    private void drawTile(DrawContext ctx, int sx, int sy, byte tile, int gx, int gy) {
        int color = switch (tile) {
            case ROAD -> 0xFF2B2E36;
            case SIDEWALK -> 0xFF565B66;
            case WATER -> ((gx + gy + (ambientTick / 8)) % 4 == 0) ? 0xFF145374 : 0xFF0E3A52;
            case BUILDING -> 0xFF151924;
            case RUBBLE -> 0xFF3E352F;
            case PARK -> 0xFF1B4328;
            case CONCRETE -> 0xFF383C42;
            default -> ((gx + gy) % 2 == 0) ? 0xFF182E1E : 0xFF142719;
        };
        ctx.fill(sx, sy, sx + TILE, sy + TILE, color);
    }

    private void drawPlayer(DrawContext ctx, int px, int py) {
        int bob = (walkFrame / 4) % 2 == 0 ? 0 : -1;
        ctx.fill(px - 4, py - 7 + bob, px + 4, py + 5, 0xFF28B473);
        ctx.fill(px - 3, py - 11 + bob, px + 3, py - 7 + bob, 0xFFE0C8A8);
        ctx.fill(px - 2, py - 1 + bob, px + 2, py + 1 + bob, 0xFFF2C14E);
    }

    private void drawHud(DrawContext ctx) {
        GameRuntime rt = GameRuntime.get();
        ctx.fill(8, 8, 340, 116, 0xD80A101C);
        ctx.drawBorder(8, 8, 332, 108, 0xFF35D18B);
        ctx.drawText(textRenderer, "THE AGORIST PROTOCOL // 2038", 14, 14, 0xFF35D18B, true);
        ctx.drawText(textRenderer, rt.locationName() + " | Act " + rt.act() + ": " + rt.actName(), 14, 26, 0xFFD0D8E0, false);
        ctx.drawText(textRenderer, String.format("XMR-X: %.1f | Gold: %.1fg | Contraband: %.1f", rt.credits(), rt.goldGrams(), rt.contrabandValue()), 14, 38, 0xFFF2C14E, false);
        ctx.drawText(textRenderer, String.format("Rep: %.0f/100 | Heat: %.0f%% | Collapse: %.1f%%", rt.generalReputation(), rt.heat(), rt.collapseIndex()), 14, 50, 0xFF9EE493, false);
        ctx.drawText(textRenderer, String.format("HP: %d/%d | Lv.%d | Day %d", rt.health(), rt.maxHealth(), rt.level(), rt.day()), 14, 62, 0xFFA5C8E1, false);
        ctx.drawText(textRenderer, rt.lastNotification(), 14, 78, 0xFFFFD166, false);
        ctx.drawText(textRenderer, "[WASD] Move [Shift] Run [E] Talk [M] Menu [J/I] Journal/Inv [O] World", 14, 96, 0xFF8A9BA8, false);

        if (showHelp) {
            int hx = width - 270;
            ctx.fill(hx, 8, width - 8, 82, 0xD80A101C);
            ctx.drawBorder(hx, 8, width - 8 - hx, 74, 0xFFE5A84B);
            ctx.drawText(textRenderer, "COUNTER-ECONOMICS BRIEF [H]", hx + 8, 14, 0xFFE5A84B, true);
            ctx.drawText(textRenderer, "Starve the GHD via voluntary trade,", hx + 8, 28, 0xFFD0D8E0, false);
            ctx.drawText(textRenderer, "DROs, seasteads & NAP compliance.", hx + 8, 40, 0xFFD0D8E0, false);
            ctx.drawText(textRenderer, "Reach 100% Collapse for Ancapistan.", hx + 8, 52, 0xFF35D18B, false);
        }
    }

    private void drawDialogueBox(DrawContext ctx) {
        GameRuntime.DialogueNode node = GameRuntime.get().dialogue(activeDialogueId);
        if (node == null) return;
        int x1 = 40;
        int y1 = height - 155;
        int x2 = width - 40;
        int y2 = height - 16;
        ctx.fill(x1, y1, x2, y2, 0xF0080D16);
        ctx.drawBorder(x1, y1, x2 - x1, y2 - y1, 0xFF35D18B);
        ctx.drawText(textRenderer, node.speaker(), x1 + 12, y1 + 10, 0xFF35D18B, true);
        ctx.drawText(textRenderer, node.text(), x1 + 12, y1 + 24, 0xFFE6ECF2, false);
        List<GameRuntime.DialogueChoice> choices = node.choices();
        for (int i = 0; i < choices.size(); i++) {
            String prefix = (i == dialogueChoiceIndex) ? "> " : "  ";
            int col = (i == dialogueChoiceIndex) ? 0xFFF2C14E : 0xFFB0BEC5;
            ctx.drawText(textRenderer, prefix + choices.get(i).text(), x1 + 16, y1 + 48 + i * 16, col, i == dialogueChoiceIndex);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(null);
    }
}
