package com.hfstudio.minopp.render;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.client.renderer.entity.layers.LayerHeldItem;
import net.minecraft.util.EnumHandSide;

public class ClassicBotHeldItemLayer extends LayerHeldItem {
    public ClassicBotHeldItemLayer(RenderLivingBase<?> renderer) {
        super(renderer);
    }

    @Override
    protected void translateToHand(EnumHandSide side) {
        if (((ModelBiped) livingEntityRenderer.getMainModel()).isSneak)
            GlStateManager.translate(0, -.2f, 0);
        super.translateToHand(side);
    }
}
