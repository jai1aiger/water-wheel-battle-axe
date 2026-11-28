package com.pedin.waterwheelaxe.registry;

import com.pedin.waterwheelaxe.WaterWheelAxeMod;
import com.pedin.waterwheelaxe.entity.ThrownWaterAxeEntity;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntities {
    public static final ResourceKey<EntityType<?>> THROWN_WATER_AXE_KEY = ResourceKey.create(
            Registries.ENTITY_TYPE,
            WaterWheelAxeMod.id("thrown_water_axe")
    );

    public static final EntityType<ThrownWaterAxeEntity> THROWN_WATER_AXE = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            THROWN_WATER_AXE_KEY,
            EntityType.Builder.<ThrownWaterAxeEntity>of(ThrownWaterAxeEntity::new, MobCategory.MISC)
                    .sized(0.9F, 0.9F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .fireImmune()
                    .build(THROWN_WATER_AXE_KEY)
    );

    private ModEntities() {}

    public static void register() {
        // Static initialization registers THROWN_WATER_AXE.
    }
}
