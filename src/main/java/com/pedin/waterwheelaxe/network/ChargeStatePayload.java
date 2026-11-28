package com.pedin.waterwheelaxe.network;

import com.pedin.waterwheelaxe.WaterWheelAxeMod;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.UUID;

public record ChargeStatePayload(UUID playerId, int phase, float progress) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ChargeStatePayload> TYPE =
            new CustomPacketPayload.Type<>(WaterWheelAxeMod.id("charge_state"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ChargeStatePayload> STREAM_CODEC =
            StreamCodec.composite(
                    UUIDUtil.STREAM_CODEC, ChargeStatePayload::playerId,
                    ByteBufCodecs.VAR_INT, ChargeStatePayload::phase,
                    ByteBufCodecs.FLOAT, ChargeStatePayload::progress,
                    ChargeStatePayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
