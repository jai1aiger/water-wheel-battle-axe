package com.pedin.waterwheelaxe.network;

import com.pedin.waterwheelaxe.WaterWheelAxeMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ImpactShakePayload(
        double x,
        double y,
        double z,
        float intensity,
        int durationTicks
) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ImpactShakePayload> TYPE =
            new CustomPacketPayload.Type<>(WaterWheelAxeMod.id("impact_shake"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ImpactShakePayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, p) -> {
                        buf.writeDouble(p.x);
                        buf.writeDouble(p.y);
                        buf.writeDouble(p.z);
                        buf.writeFloat(p.intensity);
                        buf.writeVarInt(p.durationTicks);
                    },
                    buf -> new ImpactShakePayload(
                            buf.readDouble(),
                            buf.readDouble(),
                            buf.readDouble(),
                            buf.readFloat(),
                            buf.readVarInt()
                    )
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
