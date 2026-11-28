package com.pedin.waterwheelaxe.network;

import com.pedin.waterwheelaxe.WaterWheelAxeMod;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.UUID;

public record SlamStatePayload(UUID playerId, boolean active, int durationTicks, int impactTick) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SlamStatePayload> TYPE =
            new CustomPacketPayload.Type<>(WaterWheelAxeMod.id("slam_state"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SlamStatePayload> STREAM_CODEC =
            StreamCodec.composite(
                    UUIDUtil.STREAM_CODEC, SlamStatePayload::playerId,
                    ByteBufCodecs.BOOL, SlamStatePayload::active,
                    ByteBufCodecs.VAR_INT, SlamStatePayload::durationTicks,
                    ByteBufCodecs.VAR_INT, SlamStatePayload::impactTick,
                    SlamStatePayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
