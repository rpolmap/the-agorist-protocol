package com.agoristprotocol.client;

import com.agoristprotocol.game.GameRuntime;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class AgoristWorldScreen extends Screen {
    private final GameRuntime runtime;
    private boolean compactHud = false;
    private int playerOffsetX = 0;
    private int playerOffsetY = 0;
    private String lastActionMessage = "";

    public AgoristWorldScreen(GameRuntime runtime) {
        super(Text.literal("The Agorist Protocol"));
        this.runtime = runtime;
        this.lastActionMessage = runtime.lastNotification();
    }

    public void toggleCompactHud() {
        this.compactHud = !this.compactHud;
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
        // Intentionally empty: render() paints its own backdrop so Screen.render() does not darken it twice.
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        // Screen.render() at the end draws the background; panels below are drawn on top of it.
        context.fill(0, 0, this.width, this.height, 0xD006090C);

        int pad = 10;
        int leftWidth = Math.min(300, Math.max(160, (this.width / 2) - (pad * 2)));
        int leftHeight = 114;

        int rightX = pad + leftWidth + pad;
        int rightWidth = this.width - rightX - pad;
        int rightHeight = 86;

        // Left status panel
        context.fill(pad, pad, pad + leftWidth, pad + leftHeight, 0xE8101418);
        drawBorder(context, pad, pad, leftWidth, leftHeight, 0xFF66502F);

        context.drawText(this.textRenderer, Text.literal("THE AGORIST PROTOCOL // 2038"), pad + 8, pad + 8, 0xFFD19A45, false);
        context.drawText(this.textRenderer, Text.literal(this.runtime.locationName()), pad + 8, pad + 20, 0xFFCCCCCC, false);
        context.drawText(this.textRenderer, Text.literal(String.format("XMR-X: %.1f | Gold: %.1fg | Contraband: %.1f", this.runtime.credits(), this.runtime.goldGrams(), this.runtime.contrabandValue())), pad + 8, pad + 32, 0xFFE0AD58, false);
        context.drawText(this.textRenderer, Text.literal(String.format("Rep: %.0f/100 | Heat: %.0f%% | Collapse: %.1f%%", this.runtime.generalReputation(), this.runtime.heat(), this.runtime.collapseIndex())), pad + 8, pad + 44, 0xFF9BA7A9, false);
        context.drawText(this.textRenderer, Text.literal(String.format("HP: %d/%d | Lv.%d | Day %d", this.runtime.health(), this.runtime.maxHealth(), this.runtime.level(), this.runtime.day())), pad + 8, pad + 56, 0xFFFFFFFF, false);
        context.drawText(this.textRenderer, Text.literal(this.lastActionMessage), pad + 8, pad + 70, 0xFFE0AD58, false);

        if (!this.compactHud) {
            context.drawText(
                    this.textRenderer,
                    Text.literal("[WASD] Move  [E] Talk  [M] Menu  [G] Exit"),
                    pad + 8,
                    pad + 94,
                    0xFF9BA7A9,
                    false
            );
        }

        // Right brief panel (strictly to the right of the left panel so they never overlap)
        if (rightWidth >= 120) {
            context.fill(rightX, pad, rightX + rightWidth, pad + rightHeight, 0xE80C1014);
            drawBorder(context, rightX, pad, rightWidth, rightHeight, 0xFFD19A45);

            context.drawText(this.textRenderer, Text.literal("FIELD INTELLIGENCE [M]"), rightX + 8, pad + 8, 0xFFE0AD58, false);
            context.drawText(this.textRenderer, Text.literal("Starve the OMD via voluntary trade,"), rightX + 8, pad + 22, 0xFFD8DEE9, false);
            context.drawText(this.textRenderer, Text.literal("DAOs, seasteads & NAP compliance."), rightX + 8, pad + 34, 0xFFD8DEE9, false);
            context.drawText(this.textRenderer, Text.literal("Reach 100% Collapse for Ancapistan."), rightX + 8, pad + 50, 0xFFB7A078, false);
        }

        // Playable marker and nearby NPCs
        int px = (this.width / 2) + this.playerOffsetX;
        int py = (this.height / 2) + 24 + this.playerOffsetY;

        context.fill(px - 4, py - 12, px + 4, py, 0xFFD19A45);
        context.drawText(this.textRenderer, Text.literal("You"), px - 8, py - 22, 0xFFD19A45, false);

        int vexX = (this.width / 2);
        int vexY = (this.height / 2) + 24;

        context.fill(vexX - 4, vexY - 4, vexX + 4, vexY + 4, 0xFFD19A45);
        context.drawText(this.textRenderer, Text.literal("Vex [E]"), vexX - 16, vexY + 8, 0xFFE0AD58, false);

        int maraX = (this.width / 2) + 76;
        int maraY = (this.height / 2) + 36;

        context.fill(maraX - 4, maraY - 4, maraX + 4, maraY + 4, 0xFFD19A45);
        context.drawText(this.textRenderer, Text.literal("Mara [E]"), maraX - 18, maraY + 8, 0xFFE0AD58, false);

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        int step = (modifiers & GLFW.GLFW_MOD_SHIFT) != 0 ? 10 : 5;

        if (keyCode == GLFW.GLFW_KEY_ESCAPE && this.client != null) {
            this.client.setScreen(new AgoristScreen(this.runtime));
            return true;
        }

        if (keyCode == GLFW.GLFW_KEY_G && this.client != null) {
            this.client.setScreen(null);
            return true;
        }

        if (keyCode == GLFW.GLFW_KEY_O) {
            toggleCompactHud();
            return true;
        }

        if (keyCode == GLFW.GLFW_KEY_M && this.client != null) {
            this.client.setScreen(new AgoristScreen(this.runtime));
            return true;
        }

        if (keyCode == GLFW.GLFW_KEY_W) {
            this.playerOffsetY -= step;
            return true;
        }

        if (keyCode == GLFW.GLFW_KEY_S) {
            this.playerOffsetY += step;
            return true;
        }

        if (keyCode == GLFW.GLFW_KEY_A) {
            this.playerOffsetX -= step;
            return true;
        }

        if (keyCode == GLFW.GLFW_KEY_D) {
            this.playerOffsetX += step;
            return true;
        }

        if (keyCode == GLFW.GLFW_KEY_E) {
            int vexX = (this.width / 2);
            int vexY = (this.height / 2) + 24;

            int maraX = (this.width / 2) + 76;
            int maraY = (this.height / 2) + 36;

            int px = (this.width / 2) + this.playerOffsetX;
            int py = (this.height / 2) + 24 + this.playerOffsetY;

            double distVex = Math.hypot(px - vexX, py - vexY);
            double distMara = Math.hypot(px - maraX, py - maraY);

            if (distMara < distVex && distMara <= 45) {
                this.lastActionMessage = "Mara: Dockside prices are shifting fast.";
            } else if (distVex <= 45) {
                this.lastActionMessage = "Vex: Keep your head down and trade smart.";
            } else {
                this.lastActionMessage = "Move closer to Vex or Mara to talk [E].";
            }

            return true;
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private static void drawBorder(DrawContext context, int x, int y, int width, int height, int color) {
        context.fill(x, y, x + width, y + 1, color);
        context.fill(x, y + height - 1, x + width, y + height, color);
        context.fill(x, y, x + 1, y + height, color);
        context.fill(x + width - 1, y, x + width, y + height, color);
    }
}
