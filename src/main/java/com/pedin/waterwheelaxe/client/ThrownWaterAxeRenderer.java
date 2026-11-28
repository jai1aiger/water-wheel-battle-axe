package com.pedin.waterwheelaxe.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.pedin.waterwheelaxe.WaterWheelAxeMod;
import com.pedin.waterwheelaxe.entity.ThrownWaterAxeEntity;
import com.pedin.waterwheelaxe.registry.ModItems;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class ThrownWaterAxeRenderer extends EntityRenderer<ThrownWaterAxeEntity, ThrownWaterAxeRenderState> {
    private final ItemModelResolver itemModelResolver;
    private static ItemStack thrownModelStack;

    public ThrownWaterAxeRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemModelResolver = context.getItemModelResolver();
    }

    private static ItemStack getThrownModelStack() {
        if (thrownModelStack == null) {
            ItemStack stack = new ItemStack(ModItems.WATER_WHEEL_AXE);
            stack.set(DataComponents.ITEM_MODEL, WaterWheelAxeMod.id("water_wheel_axe_thrown"));
            thrownModelStack = stack;
        }
        return thrownModelStack;
    }

    @Override
    public ThrownWaterAxeRenderState createRenderState() {
        return new ThrownWaterAxeRenderState();
    }

    @Override
    public void extractRenderState(ThrownWaterAxeEntity entity, ThrownWaterAxeRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.yRot = entity.getYRot(partialTick);
        state.spinDeg = ((entity.tickCount + partialTick) * 38.0F) % 360.0F;
        this.itemModelResolver.updateForNonLiving(
                state.itemState,
                getThrownModelStack(),
                ItemDisplayContext.FIXED,
                entity
        );
    }

    @Override
    public void submit(
            ThrownWaterAxeRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            CameraRenderState cameraRenderState
    ) {
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.55F, 0.0F);
        // Align XY axe + Water Wheel plane vertically along the throw direction, spinning fast end-over-end
        poseStack.mulPose(Axis.YP.rotationDegrees(state.yRot - 90.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(-state.spinDeg));
        poseStack.scale(2.1F, 2.1F, 2.1F);

        state.itemState.submit(poseStack, collector, 0x00F000F0, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();
        super.submit(state, poseStack, collector, cameraRenderState);
    }
}
