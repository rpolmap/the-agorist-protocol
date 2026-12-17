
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
        if (AgoristClient.isActive()) {

            // Less extreme overhead camera angle.
            setRotation(180f, 62f);

            // Keep the existing camera height/distance.
            setPos(
                    MathHelper.lerp(
                        tickDelta,
                        focused.prevX,
                        focused.getX()
                    ),
                    MathHelper.lerp(
                        tickDelta,
                        focused.prevY,
                        focused.getY()
                    ) + 14.0,
                    MathHelper.lerp(
                        tickDelta,
                        focused.prevZ,
                        focused.getZ()
                    )
            );
        }
    }
}
