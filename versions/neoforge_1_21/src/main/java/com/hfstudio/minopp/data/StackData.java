package com.hfstudio.minopp.data;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.ItemStack;

public class StackData {

    private StackData() {
    }

    public static Tag get(ItemStack stack, String key) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? null : data.copyTag().get(key);
    }

    public static void put(ItemStack stack, String key, Tag value) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.put(key, value));
    }
}
