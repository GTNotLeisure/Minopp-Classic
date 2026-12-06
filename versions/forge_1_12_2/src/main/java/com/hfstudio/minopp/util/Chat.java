package com.hfstudio.minopp.util;

import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.ITextComponent;

public class Chat {

    private Chat() {
    }

    public static ITextComponent translatable(String key, Object... args) {
        return new TextComponentTranslation(key, args);
    }

    public static ITextComponent literal(String text) {
        return new TextComponentString(text);
    }

    public static ITextComponent empty() {
        return new TextComponentString("");
    }

    public static String toJson(ITextComponent component) {
        return ITextComponent.Serializer.componentToJson(component);
    }

    public static ITextComponent fromJson(String json) {
        return ITextComponent.Serializer.jsonToComponent(json);
    }
}
