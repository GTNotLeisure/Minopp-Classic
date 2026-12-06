package com.hfstudio.minopp.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiTextField;

public class SettingsField {
    public static int modifiers;
    public int x, y, width, height;
    private final GuiTextField edit;
    private final SettingsCanvas canvas;

    public SettingsField(SettingsCanvas canvas, int x, int y, int width, int height) {
        this.canvas = canvas;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        edit = new GuiTextField(0, Minecraft.getMinecraft().fontRenderer, x, y, width, height);
    }

    public GuiTextField widget() {
        edit.x = x;
        edit.y = y;
        edit.width = width;
        edit.height = height;
        return edit;
    }

    public void setText(String value) {
        edit.setText(value);
    }

    public String getText() {
        return edit.getText();
    }

    public void setFocused(boolean value) {
        edit.setFocused(value);
    }

    public boolean isFocused() {
        return edit.isFocused();
    }

    public void setMaxStringLength(int length) {
        edit.setMaxStringLength(length);
    }

    public void setCursorPositionEnd() {
        edit.setCursorPositionEnd();
    }

    public void setSelectionPos(int value) {
        edit.setSelectionPos(value);
    }

    public void setEnableBackgroundDrawing(boolean value) {
        edit.setEnableBackgroundDrawing(value);
    }

    public void setTextColor(int value) {
        edit.setTextColor(value);
    }

    public void setEnabled(boolean value) {
        edit.setEnabled(value);
    }

    public void drawTextBox() {
        canvas.field(this);
    }

    public void mouseClicked(int x, int y, int button) {
        widget().mouseClicked(x, y, button);
    }

    public boolean textboxKeyTyped(char c, int key) {
        return edit.textboxKeyTyped(c, key);
    }
}
