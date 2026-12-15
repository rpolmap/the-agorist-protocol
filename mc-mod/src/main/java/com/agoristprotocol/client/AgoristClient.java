package com.agoristprotocol.client;

import com.agoristprotocol.game.GameRuntime;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class AgoristClient implements ClientModInitializer {
    public static final String MOD_ID = "agoristprotocol";
    public static final String KEY_CATEGORY = "key.categories." + MOD_ID;

    public static KeyBinding openWorldKey;
    public static KeyBinding openMenuKey;
    public static KeyBinding toggleOverlayKey;

    private static boolean topDownEnabled = true;

    public static boolean isTopDownEnabled() {
        return topDownEnabled;
    }

    public static void setTopDownEnabled(boolean enabled) {
        topDownEnabled = enabled;
    }

    private static GameRuntime runtimeInstance() {
        // Replace GameRuntime.getInstance() with your GameRuntime's static accessor method,
        // or return null if GameRuntime is managed elsewhere.
        return GameRuntime.getInstance();
    }

    @Override
    public void onInitializeClient() {
        openWorldKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key." + MOD_ID + ".open_world",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_G,
                KEY_CATEGORY
        ));

        openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key." + MOD_ID + ".open_menu",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_M,
                KEY_CATEGORY
        ));

        toggleOverlayKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key." + MOD_ID + ".toggle_hud",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_O,
                KEY_CATEGORY
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) {
                return;
            }

            while (openWorldKey.wasPressed()) {
                if (client.currentScreen instanceof AgoristWorldScreen) {
                    client.setScreen(null);
                } else {
                    client.setScreen(new AgoristWorldScreen(runtimeInstance()));
                }
            }

            while (openMenuKey.wasPressed()) {
                if (client.currentScreen instanceof AgoristScreen) {
                    client.setScreen(new AgoristWorldScreen(runtimeInstance()));
                } else {
                    client.setScreen(new AgoristScreen(runtimeInstance()));
                }
            }

            while (toggleOverlayKey.wasPressed()) {
                if (client.currentScreen instanceof AgoristWorldScreen screen) {
                    screen.toggleCompactHud();
                } else {
                    topDownEnabled = !topDownEnabled;
                }
            }
        });
    }
}
