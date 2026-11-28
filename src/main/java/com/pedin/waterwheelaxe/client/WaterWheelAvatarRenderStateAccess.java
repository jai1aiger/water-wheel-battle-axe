package com.pedin.waterwheelaxe.client;

import net.minecraft.client.renderer.item.ItemStackRenderState;

public interface WaterWheelAvatarRenderStateAccess {
    boolean water_wheel_axe$isChargingWheel();

    void water_wheel_axe$setChargingWheel(boolean charging);

    boolean water_wheel_axe$isChargingPose();

    void water_wheel_axe$setChargingPose(boolean chargingPose);

    float water_wheel_axe$getWheelSpinAngle();

    void water_wheel_axe$setWheelSpinAngle(float angle);

    ItemStackRenderState water_wheel_axe$getAuraRenderState();

    ItemStackRenderState water_wheel_axe$getCenteredAxeRenderState();

    float water_wheel_axe$getSlamAgeTicks();

    void water_wheel_axe$setSlamAgeTicks(float ageTicks);
}
