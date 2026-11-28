package com.pedin.waterwheelaxe.client;

import com.pedin.waterwheelaxe.WaterWheelAxeMod;
import com.pedin.waterwheelaxe.network.ModNetworking;
import com.pedin.waterwheelaxe.registry.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class WaterWheelAxeClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ModNetworking.registerClient();
        EntityRendererRegistry.register(ModEntities.THROWN_WATER_AXE, ThrownWaterAxeRenderer::new);
        // First-person Water Wheel overlay disabled so player POV stays unobstructed while charging/ready.

        ClientTickEvents.END_CLIENT_TICK.register(client -> ScreenShakeManager.tick());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            ClientChargeStateStore.clear();
            ScreenShakeManager.clear();
        });
        WaterWheelAxeMod.LOGGER.info("[WaterWheelAxe] Client initialized for Minecraft 26.2 (Fabric)");
    }
}
