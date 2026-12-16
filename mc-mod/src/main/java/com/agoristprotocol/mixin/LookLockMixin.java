
package com.agoristprotocol.mixin;

import com.agoristprotocol.client.AgoristClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Mouse movement cannot turn the player on the Agorist map. */
@Mixin(Entity.class)
public abstract class LookLockMixin {
    @Inject(method = "changeLookDirection", at = @At("HEAD"), cancellable = true)
    private void agorist$lockLook(double dx, double dy, CallbackInfo ci) {
        if ((Object) this instanceof ClientPlayerEntity && AgoristClient.isActive()) ci.cancel();
    }
}
