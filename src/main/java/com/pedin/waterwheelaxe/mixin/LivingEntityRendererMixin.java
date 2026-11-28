package com.pedin.waterwheelaxe.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.pedin.waterwheelaxe.client.WaterWheelAvatarRenderStateAccess;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin<S extends LivingEntityRenderState> {
    @Inject(
            method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At("TAIL")
    )
    private void onSubmitHorizontalWaterWheel(
            S state,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            CameraRenderState cameraRenderState,
            CallbackInfo ci
    ) {
        if (!(state instanceof AvatarRenderState avatarState)) {
            return;
        }
        WaterWheelAvatarRenderStateAccess access = (WaterWheelAvatarRenderStateAccess) avatarState;

        if (access.water_wheel_axe$isChargingWheel()) {
            ItemStackRenderState auraRenderState = access.water_wheel_axe$getAuraRenderState();
            if (!auraRenderState.isEmpty()) {
                poseStack.pushPose();
                // Horizontal 4-block radius (8-block diameter) spinning Water Wheel centered around player
                poseStack.translate(0.0F, 0.45F, 0.0F);
                poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
                poseStack.mulPose(Axis.ZP.rotationDegrees(access.water_wheel_axe$getWheelSpinAngle()));
                poseStack.scale(4.74F, 4.74F, 4.74F);

                auraRenderState.submit(poseStack, collector, 0x00F000F0, OverlayTexture.NO_OVERLAY, state.outlineColor);
                poseStack.popPose();
            }
        }

        float slamAge = access.water_wheel_axe$getSlamAgeTicks();
        ItemStackRenderState centeredAxeState = access.water_wheel_axe$getCenteredAxeRenderState();
        if (centeredAxeState.isEmpty()) {
            return;
        }

        if (slamAge >= 0.0F) {
            renderGroundChopCenteredAxe(poseStack, collector, avatarState, centeredAxeState, slamAge);
        } else if (access.water_wheel_axe$isChargingPose()) {
            poseStack.pushPose();
            // Place axe strictly along the body centerline (X = 0) right between both clenched hands
            poseStack.translate(0.0F, 0.88F, 0.0F);
            poseStack.mulPose(Axis.YP.rotationDegrees(-avatarState.bodyRot));
            poseStack.translate(0.0F, 0.0F, 0.44F);
            poseStack.mulPose(Axis.XP.rotationDegrees(26.0F));
            poseStack.scale(1.10F, 1.10F, 1.10F);

            centeredAxeState.submit(poseStack, collector, avatarState.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
            poseStack.popPose();
        }
    }

    @Unique
    private static void renderGroundChopCenteredAxe(
            PoseStack poseStack,
            SubmitNodeCollector collector,
            AvatarRenderState avatarState,
            ItemStackRenderState centeredAxeState,
            float t
    ) {
        float y;
        float z;
        float xDeg;

        if (t < 6.0F) {
            float u = 1.0F - (float) Math.pow(1.0F - Mth.clamp(t / 6.0F, 0.0F, 1.0F), 3.0D);
            y = Mth.lerp(u, 0.96F, 1.88F);
            z = Mth.lerp(u, 0.36F, 0.14F);
            xDeg = Mth.lerp(u, 15.0F, -38.0F);
        } else if (t < 9.0F) {
            float c = Mth.clamp((t - 6.0F) / 3.0F, 0.0F, 1.0F);
            c = c * c;
            y = Mth.lerp(c, 1.88F, 0.82F);
            z = Mth.lerp(c, 0.14F, 0.36F);
            xDeg = Mth.lerp(c, -38.0F, 136.0F);
        } else if (t < 13.0F) {
            float vib = t < 11.0F ? Mth.sin((t - 9.0F) * 8.0F) * 0.025F * (1.0F - (t - 9.0F) / 2.0F) : 0.0F;
            y = 0.82F + vib;
            z = 0.36F;
            xDeg = 136.0F;
        } else {
            float r = 1.0F - (float) Math.pow(1.0F - Mth.clamp((t - 13.0F) / 3.0F, 0.0F, 1.0F), 3.0D);
            y = Mth.lerp(r, 0.82F, 0.96F);
            z = Mth.lerp(r, 0.36F, 0.32F);
            xDeg = Mth.lerp(r, 136.0F, 45.0F);
        }

        poseStack.pushPose();
        poseStack.translate(0.0F, y, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(-avatarState.bodyRot));
        poseStack.translate(0.0F, 0.0F, z);
        poseStack.mulPose(Axis.XP.rotationDegrees(xDeg));
        poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
        poseStack.scale(1.25F, 1.25F, 1.25F);

        centeredAxeState.submit(poseStack, collector, avatarState.lightCoords, OverlayTexture.NO_OVERLAY, avatarState.outlineColor);
        poseStack.popPose();
    }
}
