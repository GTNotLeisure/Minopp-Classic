package com.hfstudio.minopp.platform;

import net.minecraft.util.text.TextFormatting;

import com.hfstudio.minopp.game.CardColor;

public class CardColorFormatting {

    private CardColorFormatting() {
    }

    public static TextFormatting chatColor(CardColor color) {
        return switch (color) {
            case RED -> TextFormatting.RED;
            case YELLOW, ORANGE, TOPAZ, COPPER -> TextFormatting.GOLD;
            case GREEN, PERIDOT -> TextFormatting.GREEN;
            case BLUE, AQUAMARINE -> TextFormatting.AQUA;
            case PINK, FLUORITE -> TextFormatting.LIGHT_PURPLE;
            case TEAL -> TextFormatting.DARK_AQUA;
            case PURPLE -> TextFormatting.DARK_PURPLE;
            case WILD, QUARTZ -> TextFormatting.WHITE;
            case COLORLESS -> TextFormatting.GRAY;
            case RUBY -> TextFormatting.DARK_RED;
            case LAPIS -> TextFormatting.BLUE;
        };
    }
}
