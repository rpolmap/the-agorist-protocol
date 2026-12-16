package com.agoristprotocol.client;

import com.agoristprotocol.game.GameRuntime;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class AgoristScreen extends Screen {
    private static final int PANEL = 0xE8101418;
    private static final int AMBER = 0xFFD19A45;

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
        context.fill(0, 0, this.width, this.height, 0xD006090C);

        int panelW = Math.min(340, this.width - 24);
        int panelH = 190;

        int x = (this.width - panelW) / 2;
        int y = (this.height - panelH) / 2;

        context.fill(x, y, x + panelW, y + panelH, PANEL);

        border(context, x, y, panelW, panelH, 0xFF66502F);

        context.fill(x + 1, y + 1, x + panelW - 1, y + 2, AMBER);
    }

    @Override
    protected void init() {
        int btnW = Math.min(220, this.width - 32);
        int btnH = 20;

        int centerX = (this.width - btnW) / 2;
        int startY = this.height / 2 - 18;

        this.addDrawableChild(ButtonWidget.builder(Text.literal("RESUME / FIELD"), button -> {
            if (this.client != null) {
                this.client.setScreen(new AgoristWorldScreen(this.runtime));
            }
        }).dimensions(centerX, startY, btnW, btnH).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("RETURN TO MINECRAFT"), button -> {
            if (this.client != null) {
                this.client.setScreen(null);
            }
        }).dimensions(centerX, startY + 28, btnW, btnH).build());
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
        super.render(context, mouseX, mouseY, delta);

        context.drawCenteredTextWithShadow(
                this.textRenderer,
                Text.literal("THE AGORIST PROTOCOL"),
                this.width / 2,
                this.height / 2 - 76,
                AMBER
        );

        context.drawCenteredTextWithShadow(
                this.textRenderer,
                Text.literal("FIELD OPERATIONS // 2038"),
                this.width / 2,
                this.height / 2 - 62,
                0xFF89939A
        );
    }

    private static void border(DrawContext c, int x, int y, int w, int h, int color) {
        c.fill(x, y, x + w, y + 1, color);
        c.fill(x, y + h - 1, x + w, y + h, color);
        c.fill(x, y, x + 1, y + h, color);
        c.fill(x + w - 1, y, x + w, y + h, color);
    }
}
