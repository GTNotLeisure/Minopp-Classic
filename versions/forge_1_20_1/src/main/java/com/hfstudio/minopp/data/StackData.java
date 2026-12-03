package com.hfstudio.minopp.data;

import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

public class StackData {

    private StackData() {
    }

    public static Tag get(ItemStack stack, String key) {
        return stack.hasTag() ? stack.getTag().get(key) : null;
    }

    public static void put(ItemStack stack, String key, Tag value) {
        stack.getOrCreateTag().put(key, value);
    }
}
