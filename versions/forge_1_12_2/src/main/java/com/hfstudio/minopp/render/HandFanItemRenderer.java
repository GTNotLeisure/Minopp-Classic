package com.hfstudio.minopp.render;

import net.minecraft.client.renderer.tileentity.TileEntityItemStackRenderer;
import net.minecraft.item.ItemStack;

public class HandFanItemRenderer extends TileEntityItemStackRenderer {
    private static boolean left;

    public static void left(boolean value) {
        left = value;
    }

    @Override
    public void renderByItem(ItemStack stack, float partialTick) {
        TableCardGraphics.draw(HandFanRenderer.capture(stack, left));
    }
}
