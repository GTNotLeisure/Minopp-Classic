package com.hfstudio.minopp.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.tileentity.TileEntityItemStackRenderer;

import net.minecraft.item.ItemStack;

public class TableItemRenderer extends TileEntityItemStackRenderer {
    @Override
    public void renderByItem(ItemStack stack, float partialTick) {
        Minecraft client = Minecraft.getMinecraft();
        TableItemModel model = (TableItemModel) client.getRenderItem().getItemModelMesher().getItemModel(stack);
        GlStateManager.pushMatrix();
        GlStateManager.translate(.5f, .5f, .5f);
        client.getRenderItem().renderItem(stack, model.original());
        GlStateManager.popMatrix();
        TableCardGraphics.draw(TableDecorationRenderer.capture());
    }
}
