package com.pedin.waterwheelaxe.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.pedin.waterwheelaxe.client.ClientChargeStateStore;
import com.pedin.waterwheelaxe.client.WaterWheelClientUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    @Final
    private EntityRenderDispatcher entityRenderDispatcher;

    @Shadow
    public abstract void renderItem(
            LivingEntity entity,
            ItemStack itemStack,
            ItemDisplayContext displayContext,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            int packedLight
    );

    @Inject(
            method = "submitHandsWithItems(FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/player/LocalPlayer;I)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void onSubmitHandsWithItems(
            float partialTick,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            LocalPlayer player,
            int packedLight,
            CallbackInfo ci
    ) {
        float slamAge = WaterWheelClientUtil.getSlamAgeTicks(player);
        if (slamAge >= 0.0F) {
            ItemStack axeStack = WaterWheelClientUtil.getHeldAxeStack(player);
            if (!axeStack.isEmpty()) {
                ci.cancel();
                renderFirstPersonAxePiercingGround(partialTick, poseStack, collector, player, packedLight, axeStack, slamAge);
            }
            return;
        }

        if (!WaterWheelClientUtil.isChargingPose(player)) {
            return;
        }

        ItemStack axeStack = WaterWheelClientUtil.getHeldAxeStack(player);
        if (axeStack.isEmpty()) {
            return;
        }

        ci.cancel();

        float progress = ClientChargeStateStore.get(player.getUUID()).progress();
        float xBob = Mth.lerp(partialTick, player.xBobO, player.xBob);
        float yBob = Mth.lerp(partialTick, player.yBobO, player.yBob);
        poseStack.mulPose(Axis.XP.rotationDegrees((player.getViewXRot(partialTick) - xBob) * 0.1F));
        poseStack.mulPose(Axis.YP.rotationDegrees((player.getViewYRot(partialTick) - yBob) * 0.1F));

        float time = player.tickCount + partialTick;
        float shake = progress > 0.05F ? (Mth.sin(time * 1.4F) * 0.004F * progress) : 0.0F;
        float rise = Math.min(0.05F, progress * 0.05F);

        // Render both left and right player arms symmetrically gripping the centered shaft
        renderCenteredArm(poseStack, collector, packedLight, player, HumanoidArm.RIGHT, shake, rise);
        renderCenteredArm(poseStack, collector, packedLight, player, HumanoidArm.LEFT, shake, rise);

        // Render the Blue Battle Axe dead-center between both hands pointing straight forward
        poseStack.pushPose();
        poseStack.translate(shake, -0.62F + rise, -0.84F);
        poseStack.mulPose(Axis.XP.rotationDegrees(-22.0F));
        poseStack.scale(0.56F, 0.56F, 0.56F);
        this.renderItem(player, axeStack, ItemDisplayContext.NONE, poseStack, collector, packedLight);
        poseStack.popPose();
    }

    @Unique
    private void renderFirstPersonAxePiercingGround(
            float partialTick,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            LocalPlayer player,
            int packedLight,
            ItemStack axeStack,
            float t
    ) {
        float xBob = Mth.lerp(partialTick, player.xBobO, player.xBob);
        float yBob = Mth.lerp(partialTick, player.yBobO, player.yBob);
        poseStack.mulPose(Axis.XP.rotationDegrees((player.getViewXRot(partialTick) - xBob) * 0.1F));
        poseStack.mulPose(Axis.YP.rotationDegrees((player.getViewYRot(partialTick) - yBob) * 0.1F));

        float tx;
        float ty;
        float tz;
        float xDeg;

        if (t < 6.0F) {
            float u = 1.0F - (float) Math.pow(1.0F - Mth.clamp(t / 6.0F, 0.0F, 1.0F), 3.0D);
            tx = Mth.lerp(u, 0.06F, 0.0F);
            ty = Mth.lerp(u, -0.45F, 0.14F);
            tz = Mth.lerp(u, -0.90F, -0.78F);
            xDeg = Mth.lerp(u, -12.0F, 22.0F);
        } else if (t < 9.0F) {
            float c = Mth.clamp((t - 6.0F) / 3.0F, 0.0F, 1.0F);
            c = c * c;
            tx = 0.0F;
            ty = Mth.lerp(c, 0.14F, -0.62F);
            tz = Mth.lerp(c, -0.78F, -1.16F);
            xDeg = Mth.lerp(c, 22.0F, -138.0F);
        } else if (t < 13.0F) {
            float tremor = t < 11.2F ? Mth.sin((t - 9.0F) * 10.0F) * 0.025F * (1.0F - (t - 9.0F) / 2.2F) : 0.0F;
            tx = tremor * 0.5F;
            ty = -0.62F + tremor;
            tz = -1.16F;
            xDeg = -138.0F;
        } else {
            float r = 1.0F - (float) Math.pow(1.0F - Mth.clamp((t - 13.0F) / 3.0F, 0.0F, 1.0F), 3.0D);
            tx = Mth.lerp(r, 0.0F, 0.24F);
            ty = Mth.lerp(r, -0.62F, -0.45F);
            tz = Mth.lerp(r, -1.16F, -0.82F);
            xDeg = Mth.lerp(r, -138.0F, -35.0F);
        }

        // First-person POV: only the axe itself swinging down & piercing into the ground
        poseStack.pushPose();
        poseStack.translate(tx, ty, tz);
        poseStack.mulPose(Axis.XP.rotationDegrees(xDeg));
        poseStack.mulPose(Axis.YP.rotationDegrees(78.0F));
        poseStack.scale(0.74F, 0.74F, 0.74F);
        this.renderItem(player, axeStack, ItemDisplayContext.NONE, poseStack, collector, packedLight);
        poseStack.popPose();
    }

    @Unique
    private void renderCenteredArm(
            PoseStack poseStack,
            SubmitNodeCollector collector,
            int packedLight,
            LocalPlayer player,
            HumanoidArm arm,
            float shake,
            float rise
    ) {
        if (player.isInvisible()) {
            return;
        }
        AvatarRenderer<?> renderer = this.entityRenderDispatcher.getPlayerRenderer(player);
        Identifier skinTexture = player.getSkin().body().texturePath();
        float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;

        poseStack.pushPose();
        // Position arms strictly parallel (| |) vertically in screen space framing the centered axe shaft
        poseStack.translate(side * 0.17F + shake * 0.3F, -0.66F + rise, -0.84F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(side * -4.5F));
        poseStack.mulPose(Axis.XP.rotationDegrees(-24.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(side * -15.0F));
        // Cancel AvatarRenderer.renderRightHand / renderLeftHand internal zRot (+-0.1 rad) and model pivot offset (+-6/16, +4/16, 0)
        poseStack.mulPose(Axis.ZP.rotationDegrees(side * -5.729578F));
        poseStack.translate(side * (6.0F / 16.0F), -4.0F / 16.0F, 0.0F);

        if (arm == HumanoidArm.RIGHT) {
            renderer.renderRightHand(
                    poseStack,
                    collector,
                    packedLight,
                    skinTexture,
                    player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE)
            );
        } else {
            renderer.renderLeftHand(
                    poseStack,
                    collector,
                    packedLight,
                    skinTexture,
                    player.isModelPartShown(PlayerModelPart.LEFT_SLEEVE)
            );
        }
        poseStack.popPose();
    }
}
