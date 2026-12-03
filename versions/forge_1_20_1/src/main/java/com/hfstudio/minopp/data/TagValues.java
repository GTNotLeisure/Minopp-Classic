package com.hfstudio.minopp.data;

import java.util.Set;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

public class TagValues {

    private TagValues() {
    }

    public static String string(Tag value) {
        return value instanceof StringTag text ? text.getAsString() : "";
    }

    public static Number number(Tag value) {
        return value instanceof NumericTag number ? number.getAsNumber() : 0;
    }

    public static Set<String> keys(CompoundTag value) {
        return value.getAllKeys();
    }
}
