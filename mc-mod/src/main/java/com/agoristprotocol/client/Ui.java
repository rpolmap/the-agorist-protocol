
package com.agoristprotocol.client;

import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** All mod text goes through here so it renders in OS Pixel Sans. */
final class Ui {
    private static final Style FONT = Style.EMPTY.withFont(Identifier.of(AgoristClient.MOD_ID, "ospixel"));

    static MutableText text(String s) {
        return Text.literal(s).setStyle(FONT);
    }
}
