package com.pedin.waterwheelaxe.client;

import com.pedin.waterwheelaxe.WaterWheelAxeMod;
import com.pedin.waterwheelaxe.registry.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public final class WaterWheelClientUtil {
    private static ItemStack waterWheelRingStack;

    private WaterWheelClientUtil() {}

    public static boolean isHoldingAxe(LivingEntity entity) {
        return entity.getMainHandItem().is(ModItems.WATER_WHEEL_AXE)
                || entity.getOffhandItem().is(ModItems.WATER_WHEEL_AXE);
    }

    public static ItemStack getHeldAxeStack(LivingEntity entity) {
        if (entity.getMainHandItem().is(ModItems.WATER_WHEEL_AXE)) {
            return entity.getMainHandItem();
        }
        return entity.getOffhandItem();
    }

    public static boolean isChargingOrReadyWheel(LivingEntity entity) {
        if (!isHoldingAxe(entity) || ClientChargeStateStore.isSlamActive(entity.getUUID())) {
            return false;
        }
        return ClientChargeStateStore.isWheelActive(entity.getUUID())
                || (entity.isUsingItem() && entity.getUseItem().is(ModItems.WATER_WHEEL_AXE) && entity.getTicksUsingItem() >= 5);
    }

    public static boolean isChargingPose(LivingEntity entity) {
        if (!isHoldingAxe(entity) || ClientChargeStateStore.isSlamActive(entity.getUUID())) {
            return false;
        }
        int phase = ClientChargeStateStore.get(entity.getUUID()).phase();
        if (phase == ClientChargeStateStore.PHASE_READY) {
            return false;
        }
        return phase == ClientChargeStateStore.PHASE_CHARGING
                || (entity.isUsingItem() && entity.getUseItem().is(ModItems.WATER_WHEEL_AXE) && entity.getTicksUsingItem() >= 5);
    }

    public static float getSlamAgeTicks(LivingEntity entity) {
        if (!isHoldingAxe(entity)) {
            return -1.0F;
        }
        return ClientChargeStateStore.getSlamAgeTicks(entity);
    }

    public static ItemStack getWaterWheelRingStack() {
        if (waterWheelRingStack == null) {
            ItemStack stack = new ItemStack(ModItems.WATER_WHEEL_AXE);
            stack.set(DataComponents.ITEM_MODEL, WaterWheelAxeMod.id("water_wheel_ring"));
            waterWheelRingStack = stack;
        }
        return waterWheelRingStack;
    }
}
