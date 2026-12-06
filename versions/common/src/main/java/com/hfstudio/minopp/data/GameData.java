package com.hfstudio.minopp.data;

import java.util.Set;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.Tag;

public record GameData(CompoundTag tag) {
    private static final int ANY_NUMBER = 99;

    public GameData() {
        this(new CompoundTag());
    }

    public GameData copy() {
        return new GameData(tag.copy());
    }

    public boolean contains(String key) {
        return tag.contains(key);
    }

    public boolean contains(String key, int type) {
        return type == ANY_NUMBER ? tag.get(key) instanceof NumericTag : typeOf(key) == type;
    }

    public int typeOf(String key) {
        Tag value = tag.get(key);
        return value == null ? 0 : value.getId();
    }

    public Set<String> keys() {
        return TagValues.keys(tag);
    }

    public GameData compound(String key) {
        return tag.get(key) instanceof CompoundTag value ? new GameData(value) : new GameData();
    }

    public GameList list(String key, int type) {
        return tag.get(key) instanceof ListTag value && (value.isEmpty() || value.get(0).getId() == type)
                ? new GameList(value) : new GameList();
    }

    public String getString(String key) {
        return TagValues.string(tag.get(key));
    }

    public int[] getIntArray(String key) {
        return tag.get(key) instanceof IntArrayTag value ? value.getAsIntArray() : new int[0];
    }

    public boolean getBoolean(String key) {
        return getByte(key) != 0;
    }

    public int getInt(String key) {
        return TagValues.getInt(tag.get(key));
    }

    public long getLong(String key) {
        return TagValues.getLong(tag.get(key));
    }

    public float getFloat(String key) {
        return TagValues.getFloat(tag.get(key));
    }

    public byte getByte(String key) {
        return TagValues.getByte(tag.get(key));
    }

    public void putInt(String key, int value) {
        tag.putInt(key, value);
    }

    public void putLong(String key, long value) {
        tag.putLong(key, value);
    }

    public void putFloat(String key, float value) {
        tag.putFloat(key, value);
    }

    public void putByte(String key, byte value) {
        tag.putByte(key, value);
    }

    public void putString(String key, String value) {
        tag.putString(key, value);
    }

    public void putIntArray(String key, int[] value) {
        tag.putIntArray(key, value);
    }

    public void putBoolean(String key, boolean value) {
        tag.putBoolean(key, value);
    }

    public void put(String key, GameData value) {
        tag.put(key, value.tag());
    }

    public void put(String key, GameList value) {
        tag.put(key, value.tag());
    }

    public void remove(String key) {
        tag.remove(key);
    }
}
