
package com.agoristprotocol.mixin;

import com.agoristprotocol.client.AgoristClient;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {

    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Shadow
    protected abstract void setPos(double x, double y, double z);

    @Inject(method = "update", at = @At("TAIL"))
    private void agorist$forceOverhead(
            BlockView area,
            Entity focused,
            boolean thirdPerson,
            boolean inverseView,
            float tickDelta,
            CallbackInfo ci
    ) {
        if (!AgoristClient.isActive() || focused == null) {
            return;
        }

        final float pitch = 62.0f;
        final double distance = 14.0;

        double playerX = MathHelper.lerp(
                tickDelta, focused.prevX, focused.getX()
        );

        double playerY = MathHelper.lerp(
                tickDelta, focused.prevY, focused.getY()
        );

        double playerZ = MathHelper.lerp(
                tickDelta, focused.prevZ, focused.getZ()
        );

        // Aim at the centre of the character.
        double targetY = playerY + focused.getHeight() * 0.5;

        double radians = Math.toRadians(pitch);

        // Camera offset: above and behind the player.
        double heightOffset = Math.sin(radians) * distance;
        double depthOffset = Math.cos(radians) * distance;

        setRotation(180.0f, pitch);

        setPos(
                playerX,
                targetY + heightOffset,
                playerZ + depthOffset
        );
    }
}
