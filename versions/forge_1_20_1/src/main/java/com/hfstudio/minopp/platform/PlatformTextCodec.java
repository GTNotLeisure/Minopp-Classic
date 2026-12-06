package com.hfstudio.minopp.platform;

import net.minecraft.network.chat.Component;

public class PlatformTextCodec {
    private PlatformTextCodec() {
    }

    public static String encode(Component text) {
        return Component.Serializer.toJson(text);
    }

    public static Component decode(String json) {
        return Component.Serializer.fromJson(json);
    }
}
