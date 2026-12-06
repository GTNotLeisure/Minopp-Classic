package com.hfstudio.minopp.platform;

import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;

public class TextComponents {
    private static final Map<String, ChatFormatting> FORMATTING = Arrays.stream(ChatFormatting.values())
            .collect(Collectors.toMap(value -> value.name().toLowerCase(Locale.ROOT), Function.identity()));

    private TextComponents() {
    }

    public static String encode(Component text) {
        return PlatformTextCodec.encode(text);
    }

    public static Component decode(String json) {
        return PlatformTextCodec.decode(json);
    }

    public static String formatted(FormattedText text) {
        StringBuilder result = new StringBuilder();
        text.visit((style, part) -> {
            result.append(ChatFormatting.RESET);
            if (style.getColor() != null) {
                ChatFormatting color = FORMATTING.get(style.getColor().serialize());
                if (color != null) result.append(color);
            }
            if (style.isBold()) result.append(ChatFormatting.BOLD);
            if (style.isItalic()) result.append(ChatFormatting.ITALIC);
            if (style.isUnderlined()) result.append(ChatFormatting.UNDERLINE);
            if (style.isStrikethrough()) result.append(ChatFormatting.STRIKETHROUGH);
            if (style.isObfuscated()) result.append(ChatFormatting.OBFUSCATED);
            result.append(part);
            return Optional.empty();
        }, Style.EMPTY);
        return result.toString();
    }
}
