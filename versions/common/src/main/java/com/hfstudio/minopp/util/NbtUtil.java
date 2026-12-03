package com.hfstudio.minopp.util;

import java.util.UUID;

import com.hfstudio.minopp.data.GameData;

public class NbtUtil {

    private NbtUtil() {
    }

    public static void putUUID(GameData tag, String key, UUID uuid) {
        tag.putLong(key + "M", uuid.getMostSignificantBits());
        tag.putLong(key + "L", uuid.getLeastSignificantBits());
    }

    public static boolean hasUUID(GameData tag, String key) {
        return tag.contains(key + "M", 4) && tag.contains(key + "L", 4);
    }

    public static UUID getUUID(GameData tag, String key) {
        return new UUID(tag.getLong(key + "M"), tag.getLong(key + "L"));
    }
}
