package com.hfstudio.minopp.gui;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class PlatformCardModel {

    private PlatformCardModel() {
    }

    public static void apply(ItemStack stack, int id) {
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(id));
    }

    public static int model(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_MODEL_DATA, CustomModelData.DEFAULT).value();
    }

    public static Item dye(DyeColor color) {
        return DyeItem.byColor(color);
    }
}
