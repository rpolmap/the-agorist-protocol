package com.agoristprotocol.client;

import com.agoristprotocol.game.GameRuntime;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class AgoristScreen extends Screen {
    private final GameRuntime runtime;

    public AgoristScreen(GameRuntime runtime) {
        super(Text.literal("Agorist Protocol Menu"));
        this.runtime = runtime;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, 0xB8090D11);
    }

    @Override
    protected void init() {
        int btnW = 220;
        int btnH = 20;
        int centerX = (this.width - btnW) / 2;
        int startY = this.height / 2 - 24;

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Resume Mod World"), button -> {
            if (this.client != null) {
                this.client.setScreen(new AgoristWorldScreen(this.runtime));
            }
        }).dimensions(centerX, startY, btnW, btnH).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Return to Vanilla Minecraft"), button -> {
            if (this.client != null) {
                this.client.setScreen(null);
            }
        }).dimensions(centerX, startY + 26, btnW, btnH).build());
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if ((keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_M) && this.client != null) {
            this.client.setScreen(new AgoristWorldScreen(this.runtime));
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        // Screen.render() draws the background and widgets; draw our title on top afterwards.
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(
                this.textRenderer,
                Text.literal("THE AGORIST PROTOCOL // MENU"),
                this.width / 2,
                this.height / 2 - 52,
                0xFF39E58C
        );
    }
}
