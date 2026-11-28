package com.pedin.waterwheelaxe;

import com.pedin.waterwheelaxe.ability.WaterWheelStateManager;
import com.pedin.waterwheelaxe.client.ClientChargeStateStore;
import com.pedin.waterwheelaxe.network.ModNetworking;
import com.pedin.waterwheelaxe.registry.ModEntities;
import com.pedin.waterwheelaxe.registry.ModItems;
import com.pedin.waterwheelaxe.registry.ModSounds;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class WaterWheelAxeMod implements ModInitializer {
    public static final String MOD_ID = "water_wheel_axe";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ModSounds.register();
        ModItems.register();
        ModEntities.register();
        ModNetworking.register();

        UseEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
            if (!player.getItemInHand(hand).is(ModItems.WATER_WHEEL_AXE)) {
                return InteractionResult.PASS;
            }
            if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
                if (WaterWheelStateManager.isReadyToThrow(serverPlayer)) {
                    WaterWheelStateManager.consumeReadyThrow(serverPlayer, hand);
                    return InteractionResult.SUCCESS;
                }
                if (WaterWheelStateManager.isSlamActive(serverPlayer)) {
                    return InteractionResult.CONSUME;
                }
                if (WaterWheelStateManager.tryTriggerDoubleClickSlam(serverPlayer, hand)) {
                    return InteractionResult.CONSUME;
                }
            } else if (level.isClientSide()) {
                if (ClientChargeStateStore.isReady(player.getUUID())) {
                    return InteractionResult.SUCCESS;
                }
                if (ClientChargeStateStore.isSlamActive(player.getUUID())) {
                    return InteractionResult.CONSUME;
                }
                if (ClientChargeStateStore.consumeLocalDoubleClickForSlam(player.getUUID())) {
                    return InteractionResult.CONSUME;
                }
            }
            return InteractionResult.PASS;
        });

        ServerTickEvents.END_SERVER_TICK.register(WaterWheelStateManager::tickServer);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                WaterWheelStateManager.clearPlayer(handler.player)
        );

        LOGGER.info("[WaterWheelAxe] Mod initialized for Minecraft 26.2 (Fabric)");
    }
}
