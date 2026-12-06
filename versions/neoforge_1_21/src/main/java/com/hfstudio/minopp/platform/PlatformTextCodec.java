package com.hfstudio.minopp.platform;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;

public class PlatformTextCodec {
    private PlatformTextCodec() {
    }

    public static String encode(Component text) {
        return ComponentSerialization.CODEC.encodeStart(JsonOps.INSTANCE, text).getOrThrow().toString();
    }

    public static Component decode(String json) {
        return ComponentSerialization.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow();
    }
}
