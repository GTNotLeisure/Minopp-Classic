package com.hfstudio.minopp.gui.ui;

public class SettingsTileLayout {
    private SettingsTileLayout() {
    }

    public static int titleY(int bottom) {
        return bottom - 12;
    }

    public static int valueY(int bottom) {
        return titleY(bottom) - 12;
    }

    public static int iconY(int top, int bottom, int size, String title, String value) {
        int contentTop = top + 2;
        int contentBottom = bottom - 2;
        if (title != null && !title.isEmpty()) contentBottom = titleY(bottom) - 2;
        if (value != null && !value.isEmpty()) contentBottom = valueY(bottom) - 2;
        return contentTop + Math.max(0, contentBottom - contentTop - size) / 2;
    }
}
