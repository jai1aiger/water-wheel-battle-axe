package com.pedin.waterwheelaxe.mixin;

import com.pedin.waterwheelaxe.client.ScreenShakeManager;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraShakeMixin {
    @Shadow
    private float xRot;

    @Shadow
    private float yRot;

    @Shadow
    protected abstract void setRotation(float yRot, float xRot);

    @Shadow
    protected abstract void move(float forwards, float up, float right);

    @Shadow
    public abstract float getCameraEntityPartialTicks(DeltaTracker deltaTracker);

    @Inject(
            method = "update(Lnet/minecraft/client/DeltaTracker;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/Camera;alignWithEntity(F)V",
                    shift = At.Shift.AFTER
            )
    )
    private void onApplyImpactShake(DeltaTracker deltaTracker, CallbackInfo ci) {
        if (!ScreenShakeManager.isActive()) {
            return;
        }
        float pt = getCameraEntityPartialTicks(deltaTracker);
        this.setRotation(
                this.yRot + ScreenShakeManager.yawOffset(pt),
                this.xRot + ScreenShakeManager.pitchOffset(pt)
        );
        this.move(0.0F, ScreenShakeManager.verticalJolt(pt), ScreenShakeManager.lateralJolt(pt));
    }
}
