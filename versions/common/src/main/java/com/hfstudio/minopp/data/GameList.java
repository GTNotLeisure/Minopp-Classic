package com.hfstudio.minopp.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;

public record GameList(ListTag tag) {

    public GameList() {
        this(new ListTag());
    }

    public GameData compound(int index) {
        return tag.get(index) instanceof CompoundTag value ? new GameData(value) : new GameData();
    }

    public String string(int index) {
        return TagValues.string(tag.get(index));
    }

    public int size() {
        return tag.size();
    }

    public GameData remove(int index) {
        return new GameData((CompoundTag) tag.remove(index));
    }

    public void add(GameData value) {
        tag.add(value.tag());
    }

    public void add(String value) {
        tag.add(StringTag.valueOf(value));
    }
}
