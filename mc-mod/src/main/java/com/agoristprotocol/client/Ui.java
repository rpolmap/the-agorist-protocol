package com.agoristprotocol.client;

import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

/** Shared text helper. Uses Minecraft's vanilla font for reliable glyph coverage. */
final class Ui {
    private Ui() {}

    static MutableText text(String s) {
        return Text.literal(s);
    }
}
