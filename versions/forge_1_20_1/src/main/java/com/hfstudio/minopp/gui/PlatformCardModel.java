package com.hfstudio.minopp.gui;

import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class PlatformCardModel {

    private PlatformCardModel() {
    }

    public static void apply(ItemStack stack, int id) {
        stack.getOrCreateTag().putInt("CustomModelData", id);
    }

    public static int model(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().getInt("CustomModelData") : 0;
    }

    public static Item dye(DyeColor color) {
        return DyeItem.byColor(color);
    }
}
