package com.pedin.waterwheelaxe.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pedin.waterwheelaxe.client.WaterWheelAvatarRenderStateAccess;
import com.pedin.waterwheelaxe.registry.ModItems;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandLayer.class)
public abstract class ItemInHandLayerMixin<S extends ArmedEntityRenderState> {
    @Inject(
            method = "submitArmWithItem(Lnet/minecraft/client/renderer/entity/state/ArmedEntityRenderState;Lnet/minecraft/client/renderer/item/ItemStackRenderState;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/HumanoidArm;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void onBeforeSubmitArmItem(
            S state,
            ItemStackRenderState itemRenderState,
            ItemStack itemStack,
            HumanoidArm arm,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            int packedLight,
            CallbackInfo ci
    ) {
        if (state instanceof HumanoidRenderState hs) {
            WaterWheelAvatarRenderStateAccess access = (WaterWheelAvatarRenderStateAccess) hs;
            if ((access.water_wheel_axe$isChargingPose() || access.water_wheel_axe$getSlamAgeTicks() >= 0.0F)
                    && itemStack.is(ModItems.WATER_WHEEL_AXE)) {
                // Hide the single-hand offset axe while LivingEntityRendererMixin draws the dead-center two-handed axe
                ci.cancel();
            }
        }
    }
}
