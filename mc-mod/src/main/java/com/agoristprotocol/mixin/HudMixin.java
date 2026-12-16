
package com.agoristprotocol.mixin;

import com.agoristprotocol.client.AgoristClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hides the vanilla hotbar, hearts and hunger on the Agorist map. */
@Mixin(InGameHud.class)
public abstract class HudMixin {
    @Inject(method = "renderMainHud", at = @At("HEAD"), cancellable = true, require = 0)
    private void agorist$hideVanillaHud(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        if (AgoristClient.isActive()) ci.cancel();
    }
}
