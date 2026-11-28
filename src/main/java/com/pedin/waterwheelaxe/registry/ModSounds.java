package com.pedin.waterwheelaxe.registry;

import com.pedin.waterwheelaxe.WaterWheelAxeMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public final class ModSounds {
    public static final Identifier WATER_BOMB_ID = WaterWheelAxeMod.id("water_bomb");
    public static final SoundEvent WATER_BOMB = Registry.register(
            BuiltInRegistries.SOUND_EVENT,
            WATER_BOMB_ID,
            SoundEvent.createFixedRangeEvent(WATER_BOMB_ID, 96.0F)
    );

    private ModSounds() {}

    public static void register() {
        // Trigger static initialization during mod init
    }
}
