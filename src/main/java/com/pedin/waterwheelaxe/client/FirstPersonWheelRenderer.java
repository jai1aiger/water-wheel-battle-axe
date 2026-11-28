package com.pedin.waterwheelaxe.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;

public final class FirstPersonWheelRenderer {
    private static final RenderStateDataKey<FirstPersonWheelState> WHEEL_STATE_KEY =
            RenderStateDataKey.create(() -> "water_wheel_axe:first_person_wheel");

    private static final class FirstPersonWheelState {
        boolean active;
        double x;
        double y;
        double z;
        float spinAngle;
        final ItemStackRenderState itemState = new ItemStackRenderState();
    }

    private FirstPersonWheelRenderer() {}

    public static void register() {
        // Intentionally disabled: Water Wheel rendering from first-person player POV is turned off.
        // Third-person / remote players (LivingEntityRendererMixin) and thrown axes (ThrownWaterAxeRenderer) still render the wheel.
    }

    @SuppressWarnings("unused")
    private static void registerUnused() {
        LevelExtractionEvents.END_EXTRACTION.register(ctx -> {
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer player = mc.player;
            if (player == null
                    || !mc.options.getCameraType().isFirstPerson()
                    || !WaterWheelClientUtil.isChargingOrReadyWheel(player)) {
                return;
            }

            float partialTick = ctx.deltaTracker().getGameTimeDeltaPartialTick(true);
            Vec3 playerPos = player.getPosition(partialTick);

            FirstPersonWheelState state = new FirstPersonWheelState();
            state.active = true;
            state.x = playerPos.x;
            state.y = playerPos.y;
            state.z = playerPos.z;
            state.spinAngle = ((player.tickCount + partialTick) * 16.0F) % 360.0F;

            mc.getItemModelResolver().updateForNonLiving(
                    state.itemState,
                    WaterWheelClientUtil.getWaterWheelRingStack(),
                    ItemDisplayContext.FIXED,
                    player
            );
            ctx.levelState().setData(WHEEL_STATE_KEY, state);
        });

        LevelRenderEvents.COLLECT_SUBMITS.register(ctx -> {
            FirstPersonWheelState state = ctx.levelState().getData(WHEEL_STATE_KEY);
            if (state == null || !state.active || state.itemState.isEmpty()) {
                return;
            }

            Vec3 camPos = ctx.levelState().cameraRenderState.pos;
            PoseStack poseStack = ctx.poseStack();
            poseStack.pushPose();
            // Horizontal 4-block radius spinning Water Wheel around chest/waist height so it is clearly visible in first-person POV
            poseStack.translate(state.x - camPos.x, (state.y + 0.68D) - camPos.y, state.z - camPos.z);
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            poseStack.mulPose(Axis.ZP.rotationDegrees(state.spinAngle));
            poseStack.scale(4.74F, 4.74F, 4.74F);

            state.itemState.submit(poseStack, ctx.submitNodeCollector(), 0x00F000F0, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        });
    }
}
