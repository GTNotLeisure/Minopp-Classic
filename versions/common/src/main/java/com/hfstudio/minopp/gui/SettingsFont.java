package com.hfstudio.minopp.gui;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;

public class SettingsFont {
    private final SettingsCanvas canvas;

    public SettingsFont(SettingsCanvas canvas) {
        this.canvas = canvas;
    }

    public long resourceRevision() {
        return SettingsThemes.INSTANCE.resourceRevision();
    }

    public int getStringWidth(String text) {
        return Minecraft.getInstance().font.width(text);
    }

    public int lineHeight() {
        return Minecraft.getInstance().font.lineHeight;
    }

    public String trimStringToWidth(String text, int width) {
        return Minecraft.getInstance().font.getSplitter().headByWidth(FormattedText.of(text), width, Style.EMPTY)
                .getString();
    }

    public List<String> listFormattedStringToWidth(String text, int width) {
        List<String> lines = new ArrayList<>();
        if (text.isEmpty()) lines.add(text);
        else Minecraft.getInstance().font.getSplitter().splitLines(text, width, Style.EMPTY)
                .forEach(line -> lines.add(PlatformText.formatted(line)));
        return lines;
    }

    public void drawString(String text, int x, int y, int color) {
        canvas.text(text, x, y, color, false);
    }

    public void drawStringWithShadow(String text, float x, float y, int color) {
        canvas.push();
        canvas.translate(x, y, 0);
        canvas.text(text, 0, 0, color, true);
        canvas.pop();
    }
}
