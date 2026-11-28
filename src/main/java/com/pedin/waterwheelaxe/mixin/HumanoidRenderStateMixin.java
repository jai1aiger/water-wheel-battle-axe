package com.pedin.waterwheelaxe.mixin;

import com.pedin.waterwheelaxe.client.WaterWheelAvatarRenderStateAccess;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(HumanoidRenderState.class)
public class HumanoidRenderStateMixin implements WaterWheelAvatarRenderStateAccess {
    @Unique
    private boolean waterWheelCharging;

    @Unique
    private boolean waterWheelChargingPose;

    @Unique
    private float waterWheelSpinAngle;

    @Unique
    private float waterWheelSlamAgeTicks = -1.0F;

    @Unique
    private final ItemStackRenderState waterWheelAuraRenderState = new ItemStackRenderState();

    @Unique
    private final ItemStackRenderState waterWheelCenteredAxeRenderState = new ItemStackRenderState();

    @Override
    public boolean water_wheel_axe$isChargingWheel() {
        return waterWheelCharging;
    }

    @Override
    public void water_wheel_axe$setChargingWheel(boolean charging) {
        this.waterWheelCharging = charging;
    }

    @Override
    public boolean water_wheel_axe$isChargingPose() {
        return waterWheelChargingPose;
    }

    @Override
    public void water_wheel_axe$setChargingPose(boolean chargingPose) {
        this.waterWheelChargingPose = chargingPose;
    }

    @Override
    public float water_wheel_axe$getWheelSpinAngle() {
        return waterWheelSpinAngle;
    }

    @Override
    public void water_wheel_axe$setWheelSpinAngle(float angle) {
        this.waterWheelSpinAngle = angle;
    }

    @Override
    public ItemStackRenderState water_wheel_axe$getAuraRenderState() {
        return waterWheelAuraRenderState;
    }

    @Override
    public ItemStackRenderState water_wheel_axe$getCenteredAxeRenderState() {
        return waterWheelCenteredAxeRenderState;
    }

    @Override
    public float water_wheel_axe$getSlamAgeTicks() {
        return waterWheelSlamAgeTicks;
    }

    @Override
    public void water_wheel_axe$setSlamAgeTicks(float ageTicks) {
        this.waterWheelSlamAgeTicks = ageTicks;
    }
}
