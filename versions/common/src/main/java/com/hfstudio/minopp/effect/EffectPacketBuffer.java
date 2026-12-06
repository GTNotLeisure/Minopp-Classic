package com.hfstudio.minopp.effect;

import net.minecraft.network.FriendlyByteBuf;

public record EffectPacketBuffer(FriendlyByteBuf buffer) implements EffectBuffer {
    @Override
    public int readInt() {
        return buffer.readInt();
    }

    @Override
    public void writeInt(int value) {
        buffer.writeInt(value);
    }

    @Override
    public long readLong() {
        return buffer.readLong();
    }

    @Override
    public void writeLong(long value) {
        buffer.writeLong(value);
    }

    @Override
    public float readFloat() {
        return buffer.readFloat();
    }

    @Override
    public void writeFloat(float value) {
        buffer.writeFloat(value);
    }

    @Override
    public String readString() {
        return buffer.readUtf();
    }

    @Override
    public void writeString(String value) {
        buffer.writeUtf(value);
    }

    @Override
    public boolean readBoolean() {
        return buffer.readBoolean();
    }

    @Override
    public void writeBoolean(boolean value) {
        buffer.writeBoolean(value);
    }
}
