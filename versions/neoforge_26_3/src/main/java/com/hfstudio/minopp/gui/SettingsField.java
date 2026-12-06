package com.hfstudio.minopp.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;

public class SettingsField {
    public static int modifiers;
    public static int keycode;
    public int x, y, width, height;
    private final EditBox edit;
    private final SettingsCanvas canvas;
    private boolean suppressCharacters;

    public SettingsField(SettingsCanvas canvas, int x, int y, int width, int height) {
        this.canvas = canvas;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        edit = new EditBox(Minecraft.getInstance().font, x, y, width, height, Component.empty());
        ((ClassicCursor) edit).minopp$useClassicCursor();
    }

    public EditBox widget() {
        edit.setX(x);
        edit.setY(y);
        edit.setWidth(width);
        edit.setHeight(height);
        return edit;
    }

    public void setText(String value) {
        edit.setValue(value);
    }

    public String getText() {
        return edit.getValue();
    }

    public void setFocused(boolean value) {
        suppressCharacters = false;
        var screen = Minecraft.getInstance().gui.screen();
        if (screen != null && (value || screen.getFocused() == edit))
            screen.setFocused(value ? edit : null);
        else edit.setFocused(value);
    }

    public void focusFromKey() {
        setFocused(true);
        suppressCharacters = true;
    }

    public void releaseKey() {
        suppressCharacters = false;
    }

    public boolean isFocused() {
        return edit.isFocused();
    }

    public void setMaxStringLength(int length) {
        edit.setMaxLength(length);
    }

    public void setCursorPositionEnd() {
        edit.setCursorPosition(edit.getValue().length());
        edit.setHighlightPos(edit.getCursorPosition());
    }

    public void setSelectionPos(int value) {
        edit.setHighlightPos(value);
    }

    public void setEnableBackgroundDrawing(boolean value) {
        edit.setBordered(value);
    }

    public void setTextColor(int value) {
        edit.setTextColor(value);
    }

    public void setEnabled(boolean value) {
        edit.setEditable(value);
    }

    public void drawTextBox() {
        canvas.field(this);
    }

    public void mouseClicked(int mx, int my, int button) {
        widget();
        boolean inside = mx >= x && mx < x + width && my >= y && my < y + height;
        setFocused(inside);
        if (inside)
            edit.mouseClicked(new MouseButtonEvent(mx, my, new MouseButtonInfo(SettingsKeys.nativeMouseButton(button), modifiers)), false);
    }

    public boolean textboxKeyTyped(char c, int key) {
        return textboxKeyTyped((int) c, key);
    }

    public boolean textboxKeyTyped(int c, int key) {
        if (key != 0) suppressCharacters = false;
        if (suppressCharacters) return false;
        if (c != 0 && c >= 32) return edit.charTyped(new CharacterEvent(c));
        return edit.keyPressed(new KeyEvent(key, keycode, modifiers));
    }
}
