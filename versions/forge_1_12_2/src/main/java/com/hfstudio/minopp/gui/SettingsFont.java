package com.hfstudio.minopp.gui;

import java.util.List;

import net.minecraft.client.Minecraft;

public class SettingsFont {
    private final SettingsCanvas canvas;

    public SettingsFont(SettingsCanvas canvas) {
        this.canvas = canvas;
    }

    public long resourceRevision() {
        return CardThemes.INSTANCE.resourceRevision();
    }

    public int getStringWidth(String text) {
        return Minecraft.getMinecraft().fontRenderer.getStringWidth(text);
    }

    public int lineHeight() {
        return Minecraft.getMinecraft().fontRenderer.FONT_HEIGHT;
    }

    public List<String> listFormattedStringToWidth(String text, int width) {
        return Minecraft.getMinecraft().fontRenderer.listFormattedStringToWidth(text, width);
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
