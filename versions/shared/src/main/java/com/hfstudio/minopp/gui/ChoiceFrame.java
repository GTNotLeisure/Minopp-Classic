package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.gui.ui.SettingsDraw;

public class ChoiceFrame {
    public enum Kind {
        COLOR, NUMBER, TARGETS, PICKS, CARD_DECISION, DECISION, CUSTOM, OVERVIEW
    }

    private final SettingsDraw ui;
    private final SettingsFont font;

    public ChoiceFrame(SettingsCanvas canvas) {
        ui = new SettingsDraw(canvas);
        font = new SettingsFont(canvas);
    }

    public void draw(Kind kind, String title, int contentLeft, int width, int height, int centerX, int titleY) {
        int top = 0, topColor = 0xB0601010, bottomColor = 0xE0200404;
        switch (kind) {
            case COLOR, NUMBER -> {
                top = titleY - 10;
                topColor = 0x00200404;
                bottomColor = 0xB0200404;
            }
            case TARGETS -> {
                top = titleY - 6;
                topColor = 0x80200404;
                bottomColor = 0xC0200404;
            }
            case PICKS -> {
                top = titleY - 8;
                topColor = 0x80200404;
                bottomColor = 0xD0200404;
            }
            case CARD_DECISION -> {
                top = 20;
                topColor = 0xB0200404;
            }
            case CUSTOM -> {
                topColor = 0x00200404;
                bottomColor = 0xB0200404;
            }
            case OVERVIEW -> {
                top = 20;
                topColor = 0x90200404;
                bottomColor = 0xD0200404;
            }
            case DECISION -> {
            }
        }
        ui.roundRect(contentLeft, top, width, height, 0, topColor, bottomColor);
        if (kind == Kind.COLOR || kind == Kind.NUMBER) {
            int half = font.getStringWidth(title) / 2;
            ui.roundRect(centerX - half - 8, titleY - 3, centerX + half + 8, titleY + 10, 5, 0xC0101010);
        }
        if (kind == Kind.DECISION || kind == Kind.CUSTOM)
            ui.fittedCentered(font, title, centerX, titleY, width - contentLeft - 24, -1);
        else centered(title, centerX, titleY, 0xFFFFE070);
    }

    public void centered(String text, int centerX, int y, int color) {
        font.drawStringWithShadow(text, centerX - font.getStringWidth(text) / 2, y, color);
    }

    public void markers(String shout, String flex, int left, int bottom) {
        if (shout != null) font.drawStringWithShadow(shout, left + 8, bottom - 20, -1);
        if (flex != null) font.drawStringWithShadow(flex, left + 8, bottom - 32, 0xFFFFD040);
    }

    public void colorLabel(String name, int color, int mouseX, int mouseY) {
        int width = font.getStringWidth(name);
        ui.roundRect(mouseX + 8, mouseY - 14, mouseX + 16 + width, mouseY - 2, 3, 0xC0000000);
        font.drawStringWithShadow(name, mouseX + 12, mouseY - 12, color | 0xFF000000);
    }
}
