package com.agoristprotocol.client;

import com.agoristprotocol.game.GameRuntime;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

public final class AgoristClient implements ClientModInitializer {
    public static final String MOD_ID = "agoristprotocol";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static boolean oWasDown = false;
    private static boolean jWasDown = false;
    private static boolean iWasDown = false;
    private static boolean mWasDown = false;
    private static boolean tWasDown = false;
    private static boolean worldOpened = false;
    private static boolean topDownEnabled = false;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
        LOGGER.info("The Agorist Protocol initialized (client).");
    }

    public static boolean isTopDownEnabled() {
        return topDownEnabled;
    }

    public static void setTopDownEnabled(boolean enabled) {
        topDownEnabled = enabled;
    }

    public static Path saveFilePath(MinecraftClient client) {
        Path runDir = client != null && client.runDirectory != null
            ? client.runDirectory.toPath()
            : Path.of("run");
        return runDir.resolve("saves/agorist_protocol_save.properties");
    }

    private void onTick(MinecraftClient client) {
        if (client == null || client.getWindow() == null) return;

        boolean inWorld = client.world != null && client.player != null;
        if (!inWorld) {
            worldOpened = false;
            return;
        }

        GameRuntime.get().tickWorld();

        if (!worldOpened && client.currentScreen == null) {
            worldOpened = true;
            client.setScreen(new AgoristWorldScreen());
            return;
        }

        long handle = client.getWindow().getHandle();
        boolean oDown = key(handle, GLFW.GLFW_KEY_O);
        boolean jDown = key(handle, GLFW.GLFW_KEY_J);
        boolean iDown = key(handle, GLFW.GLFW_KEY_I);
        boolean mDown = key(handle, GLFW.GLFW_KEY_M);
        boolean tDown = key(handle, GLFW.GLFW_KEY_T);

        if (oDown && !oWasDown) {
            if (client.currentScreen instanceof AgoristWorldScreen) {
                client.setScreen(null);
            } else if (client.currentScreen == null) {
                client.setScreen(new AgoristWorldScreen());
            }
        }
        if (jDown && !jWasDown && !(client.currentScreen instanceof AgoristScreen)) {
            client.setScreen(new AgoristScreen(AgoristScreen.Page.JOURNAL));
        }
        if (iDown && !iWasDown && !(client.currentScreen instanceof AgoristScreen)) {
            client.setScreen(new AgoristScreen(AgoristScreen.Page.INVENTORY));
        }
        if (mDown && !mWasDown && !(client.currentScreen instanceof AgoristScreen)) {
            client.setScreen(new AgoristScreen(AgoristScreen.Page.CONTRACTS));
        }
        if (tDown && !tWasDown) {
            topDownEnabled = !topDownEnabled;
            GameRuntime.get().notifyStatus("Camera top-down override: " + (topDownEnabled ? "ON" : "OFF"));
        }

        oWasDown = oDown;
        jWasDown = jDown;
        iWasDown = iDown;
        mWasDown = mDown;
        tWasDown = tDown;
    }

    private static boolean key(long window, int keyCode) {
        try {
            return GLFW.glfwGetKey(window, keyCode) == GLFW.GLFW_PRESS;
        } catch (Throwable ignored) {
            return false;
        }
    }
}
