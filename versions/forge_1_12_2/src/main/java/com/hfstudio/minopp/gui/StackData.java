package com.hfstudio.minopp.gui;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;

public class StackData {
    private StackData() {
    }

    public static NBTBase get(ItemStack stack, String key) {
        return stack.hasTagCompound() ? stack.getTagCompound().getTag(key) : null;
    }

    public static void put(ItemStack stack, String key, NBTBase value) {
        NBTTagCompound tag = stack.hasTagCompound() ? stack.getTagCompound() : new NBTTagCompound();
        tag.setTag(key, value);
        stack.setTagCompound(tag);
    }
}
