package com.pedin.waterwheelaxe.mixin;

import com.pedin.waterwheelaxe.client.WaterWheelAvatarRenderStateAccess;
import com.pedin.waterwheelaxe.client.WaterWheelClientUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin<AvatarlikeEntity extends Avatar & ClientAvatarEntity> {
    @Inject(
            method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
            at = @At("TAIL")
    )
    private void onExtractRenderState(AvatarlikeEntity entity, AvatarRenderState state, float partialTick, CallbackInfo ci) {
        boolean active = WaterWheelClientUtil.isChargingOrReadyWheel(entity);
        boolean chargingPose = WaterWheelClientUtil.isChargingPose(entity);
        float slamAge = WaterWheelClientUtil.getSlamAgeTicks(entity);
        WaterWheelAvatarRenderStateAccess access = (WaterWheelAvatarRenderStateAccess) state;
        access.water_wheel_axe$setChargingWheel(active);
        access.water_wheel_axe$setChargingPose(chargingPose);
        access.water_wheel_axe$setSlamAgeTicks(slamAge);
        access.water_wheel_axe$setWheelSpinAngle(((entity.tickCount + partialTick) * 9.0F) % 360.0F);
        if (active) {
            Minecraft.getInstance().getItemModelResolver().updateForNonLiving(
                    access.water_wheel_axe$getAuraRenderState(),
                    WaterWheelClientUtil.getWaterWheelRingStack(),
                    ItemDisplayContext.FIXED,
                    entity
            );
        } else {
            access.water_wheel_axe$getAuraRenderState().clear();
        }
        if (chargingPose || slamAge >= 0.0F) {
            Minecraft.getInstance().getItemModelResolver().updateForNonLiving(
                    access.water_wheel_axe$getCenteredAxeRenderState(),
                    WaterWheelClientUtil.getHeldAxeStack(entity),
                    ItemDisplayContext.NONE,
                    entity
            );
        } else {
            access.water_wheel_axe$getCenteredAxeRenderState().clear();
        }
    }
}
