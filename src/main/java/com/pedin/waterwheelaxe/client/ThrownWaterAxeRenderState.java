package com.pedin.waterwheelaxe.client;

import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;

public class ThrownWaterAxeRenderState extends EntityRenderState {
    public float yRot;
    public float spinDeg;
    public final ItemStackRenderState itemState = new ItemStackRenderState();
}
