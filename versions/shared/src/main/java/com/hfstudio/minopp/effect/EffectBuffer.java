package com.hfstudio.minopp.effect;

import java.util.UUID;

public interface EffectBuffer {
    int readInt();

    void writeInt(int value);

    long readLong();

    void writeLong(long value);

    float readFloat();

    void writeFloat(float value);

    String readString();

    void writeString(String value);

    boolean readBoolean();

    void writeBoolean(boolean value);

    default UUID readUUID() {
        return new UUID(readLong(), readLong());
    }

    default void writeUUID(UUID value) {
        writeLong(value.getMostSignificantBits());
        writeLong(value.getLeastSignificantBits());
    }
}
