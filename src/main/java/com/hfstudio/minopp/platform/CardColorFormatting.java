package com.hfstudio.minopp.platform;

import net.minecraft.util.EnumChatFormatting;

import com.hfstudio.minopp.game.CardColor;

public class CardColorFormatting {

    private CardColorFormatting() {}

    public static EnumChatFormatting chatColor(CardColor color) {
        return switch (color) {
            case RED -> EnumChatFormatting.RED;
            case YELLOW, ORANGE, TOPAZ, COPPER -> EnumChatFormatting.GOLD;
            case GREEN, PERIDOT -> EnumChatFormatting.GREEN;
            case BLUE, AQUAMARINE -> EnumChatFormatting.AQUA;
            case PINK, FLUORITE -> EnumChatFormatting.LIGHT_PURPLE;
            case TEAL -> EnumChatFormatting.DARK_AQUA;
            case PURPLE -> EnumChatFormatting.DARK_PURPLE;
            case WILD, QUARTZ -> EnumChatFormatting.WHITE;
            case COLORLESS -> EnumChatFormatting.GRAY;
            case RUBY -> EnumChatFormatting.DARK_RED;
            case LAPIS -> EnumChatFormatting.BLUE;
        };
    }
}
