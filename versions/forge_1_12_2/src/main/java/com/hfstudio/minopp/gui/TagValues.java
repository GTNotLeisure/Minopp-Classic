package com.hfstudio.minopp.gui;

import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTPrimitive;

public class TagValues {
    private TagValues() {
    }

    public static Number number(NBTBase tag) {
        return tag instanceof NBTPrimitive value ? value.getInt() : 0;
    }
}
