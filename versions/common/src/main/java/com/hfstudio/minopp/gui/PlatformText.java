package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.platform.TextComponents;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;

public class PlatformText {
    private PlatformText() {
    }

    public static int fontColor(int color) {
        return (color & 0xFC000000) == 0 ? color | 0xFF000000 : color;
    }

    public static String encode(Component text) {
        return TextComponents.encode(text);
    }

    public static String display(String json) {
        return formatted(TextComponents.decode(json));
    }

    public static Component decode(String json) {
        return TextComponents.decode(json);
    }

    public static String formatted(FormattedText text) {
        return TextComponents.formatted(text);
    }
}
