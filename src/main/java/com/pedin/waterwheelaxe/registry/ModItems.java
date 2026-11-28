package com.pedin.waterwheelaxe.registry;

import com.pedin.waterwheelaxe.WaterWheelAxeMod;
import com.pedin.waterwheelaxe.item.WaterWheelAxeItem;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;

public final class ModItems {
    public static final ResourceKey<Item> WATER_WHEEL_AXE_KEY = ResourceKey.create(
            Registries.ITEM,
            WaterWheelAxeMod.id("water_wheel_axe")
    );

    public static final WaterWheelAxeItem WATER_WHEEL_AXE = Registry.register(
            BuiltInRegistries.ITEM,
            WATER_WHEEL_AXE_KEY,
            new WaterWheelAxeItem(WATER_WHEEL_AXE_KEY)
    );

    private static final ResourceKey<CreativeModeTab> COMBAT_TAB = ResourceKey.create(
            Registries.CREATIVE_MODE_TAB,
            Identifier.withDefaultNamespace("combat")
    );

    private ModItems() {}

    public static void register() {
        CreativeModeTabEvents.modifyOutputEvent(COMBAT_TAB).register(output -> output.accept(WATER_WHEEL_AXE));
    }
}
