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
        return value instanceof StringTag text ? text.value() : "";
    }

    public static Number number(Tag value) {
        return value instanceof NumericTag number ? number.box() : 0;
    }

    public static int getInt(Tag value) {
        return value instanceof NumericTag number ? number.intValue() : 0;
    }

    public static long getLong(Tag value) {
        return value instanceof NumericTag number ? number.longValue() : 0;
    }

    public static float getFloat(Tag value) {
        return value instanceof NumericTag number ? number.floatValue() : 0;
    }

    public static byte getByte(Tag value) {
        return value instanceof NumericTag number ? number.byteValue() : 0;
    }

    public static Set<String> keys(CompoundTag value) {
        return value.keySet();
    }
}
