package com.agoristprotocol.client;

import com.agoristprotocol.game.GameRuntime;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;

/** A subdued amber-accented conversation box over the live world. */
public class DialogueScreen extends Screen {
    private final GameRuntime game;
    private final GameRuntime.DialogueNode node;

    public DialogueScreen(GameRuntime game, GameRuntime.DialogueNode node) {
        super(Ui.text(node.speaker()));
        this.game = game;
        this.node = node;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    protected void init() {
        int w = Math.min(360, width - 20);
        int y = height - 8 - node.choices().size() * 22;

        for (GameRuntime.DialogueChoice choice : node.choices()) {
            addDrawableChild(ButtonWidget.builder(Ui.text(choice.text()), button -> {
                String next = game.choose(choice);
                GameRuntime.DialogueNode following = next == null ? null : game.dialogue(next);

                client.setScreen(following == null ? null : new DialogueScreen(game, following));
            }).dimensions((width - w) / 2, y, w, 20).build());

            y += 22;
        }
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        int w = Math.min(372, width - 8);
        var lines = textRenderer.wrapLines(Ui.text(node.text()), w - 16);

        int x = (width - w) / 2;
        int top = height - 14 - node.choices().size() * 22 - 22 - lines.size() * 11;

        context.fill(x, top, x + w, height - 2, 0xEA0A0E12);
        context.fill(x, top, x + w, top + 1, 0xFFD19A45);
        context.fill(x, top, x + 1, height - 2, 0xFF66502F);
        context.fill(x + w - 1, top, x + w, height - 2, 0xFF66502F);

        context.drawText(textRenderer, Ui.text(node.speaker()), x + 8, top + 6, 0xFFE0AD58, false);

        for (int i = 0; i < lines.size(); i++) {
            context.drawText(textRenderer, lines.get(i), x + 8, top + 20 + i * 11, 0xFFD0D2D1, false);
        }
    }
}
