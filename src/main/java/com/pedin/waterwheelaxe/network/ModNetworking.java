package com.pedin.waterwheelaxe.network;

import com.pedin.waterwheelaxe.client.ClientChargeStateStore;
import com.pedin.waterwheelaxe.client.ScreenShakeManager;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class ModNetworking {
    private ModNetworking() {}

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(ChargeStatePayload.TYPE, ChargeStatePayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(ImpactShakePayload.TYPE, ImpactShakePayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(SlamStatePayload.TYPE, SlamStatePayload.STREAM_CODEC);
    }

    public static void registerClient() {
        ClientPlayNetworking.registerGlobalReceiver(ChargeStatePayload.TYPE, (payload, context) ->
                context.client().execute(() ->
                        ClientChargeStateStore.update(payload.playerId(), payload.phase(), payload.progress())
                )
        );
        ClientPlayNetworking.registerGlobalReceiver(ImpactShakePayload.TYPE, (payload, context) ->
                context.client().execute(() ->
                        ScreenShakeManager.trigger(payload.x(), payload.y(), payload.z(), payload.intensity(), payload.durationTicks())
                )
        );
        ClientPlayNetworking.registerGlobalReceiver(SlamStatePayload.TYPE, (payload, context) ->
                context.client().execute(() ->
                        ClientChargeStateStore.updateSlam(payload.playerId(), payload.active(), payload.durationTicks())
                )
        );
    }

    public static void broadcastToTrackingAndSelf(ServerPlayer source, CustomPacketPayload payload) {
        if (ServerPlayNetworking.canSend(source, payload.type())) {
            ServerPlayNetworking.send(source, payload);
        }
        for (ServerPlayer watcher : PlayerLookup.tracking(source)) {
            if (!watcher.getUUID().equals(source.getUUID()) && ServerPlayNetworking.canSend(watcher, payload.type())) {
                ServerPlayNetworking.send(watcher, payload);
            }
        }
    }

    public static void broadcastAround(ServerLevel level, Vec3 pos, double radius, CustomPacketPayload payload) {
        for (ServerPlayer nearby : PlayerLookup.around(level, pos, radius)) {
            if (ServerPlayNetworking.canSend(nearby, payload.type())) {
                ServerPlayNetworking.send(nearby, payload);
            }
        }
    }
}
