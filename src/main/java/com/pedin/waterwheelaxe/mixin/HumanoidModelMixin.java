package com.pedin.waterwheelaxe.mixin;

import com.pedin.waterwheelaxe.client.WaterWheelAvatarRenderStateAccess;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin<T extends HumanoidRenderState> {
    @Shadow
    @Final
    public ModelPart head;

    @Shadow
    @Final
    public ModelPart rightArm;

    @Shadow
    @Final
    public ModelPart leftArm;

    @Inject(
            method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V",
            at = @At("TAIL")
    )
    private void onSetupAnim(T state, CallbackInfo ci) {
        WaterWheelAvatarRenderStateAccess access = (WaterWheelAvatarRenderStateAccess) state;
        float slamAge = access.water_wheel_axe$getSlamAgeTicks();
        if (slamAge >= 0.0F) {
            applyGroundChopPose(slamAge);
            return;
        }
        if (access.water_wheel_axe$isChargingPose()) {
            // Centered two-handed forward stance in third-person / external view
            this.head.xRot = Math.max(this.head.xRot, 0.25F);

            this.rightArm.xRot = -0.95F;
            this.leftArm.xRot = -0.95F;
            this.rightArm.yRot = -0.48F;
            this.leftArm.yRot = 0.48F;
            this.rightArm.zRot = 0.0F;
            this.leftArm.zRot = 0.0F;
        }
    }

    @Unique
    private void applyGroundChopPose(float t) {
        float armX;
        float armYMag;
        float armZ;
        float headX;

        if (t < 6.0F) {
            float u = easeOutCubic(t / 6.0F);
            armX = Mth.lerp(u, -0.85F, -2.85F);
            armYMag = Mth.lerp(u, 0.35F, 0.0F);
            armZ = Mth.lerp(u, 0.05F, 0.42F);
            headX = Mth.lerp(u, 0.0F, -0.22F);
        } else if (t < 9.0F) {
            float c = easeInQuad((t - 6.0F) / 3.0F);
            armX = Mth.lerp(c, -2.85F, -0.62F);
            armYMag = Mth.lerp(c, 0.0F, 0.55F);
            armZ = Mth.lerp(c, 0.42F, -0.12F);
            headX = Mth.lerp(c, -0.22F, 0.42F);
        } else if (t < 13.0F) {
            float vib = t < 11.0F ? Mth.sin((t - 9.0F) * 8.0F) * 0.03F * (1.0F - (t - 9.0F) / 2.0F) : 0.0F;
            armX = -0.62F + vib;
            armYMag = 0.55F;
            armZ = -0.12F;
            headX = 0.42F;
        } else {
            float r = easeOutCubic(Mth.clamp((t - 13.0F) / 3.0F, 0.0F, 1.0F));
            armX = Mth.lerp(r, -0.62F, -0.35F);
            armYMag = Mth.lerp(r, 0.55F, 0.0F);
            armZ = Mth.lerp(r, -0.12F, 0.0F);
            headX = Mth.lerp(r, 0.42F, 0.0F);
        }

        this.head.xRot = Mth.clamp(this.head.xRot + headX, -1.2F, 1.2F);
        this.rightArm.xRot = armX;
        this.leftArm.xRot = armX;
        this.rightArm.yRot = -armYMag;
        this.leftArm.yRot = armYMag;
        this.rightArm.zRot = armZ;
        this.leftArm.zRot = -armZ;
    }

    @Unique
    private static float easeOutCubic(float x) {
        float t = Mth.clamp(x, 0.0F, 1.0F);
        float inv = 1.0F - t;
        return 1.0F - inv * inv * inv;
    }

    @Unique
    private static float easeInQuad(float x) {
        float t = Mth.clamp(x, 0.0F, 1.0F);
        return t * t;
    }
}
