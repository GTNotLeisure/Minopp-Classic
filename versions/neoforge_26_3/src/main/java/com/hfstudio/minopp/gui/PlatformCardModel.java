package com.hfstudio.minopp.gui;

import java.util.List;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;

public class PlatformCardModel {

    private PlatformCardModel() {
    }

    public static void apply(ItemStack stack, int id) {
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of((float) id), List.of(), List.of(), List.of()));
    }

    public static int model(ItemStack stack) {
        var data = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        return data == null || data.floats().isEmpty() ? 0 : data.floats().getFirst().intValue();
    }

    public static Item dye(DyeColor color) {
        return Items.DYE.pick(color);
    }
}
