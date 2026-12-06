package com.hfstudio.minopp.gui;

import com.mojang.blaze3d.platform.InputConstants;

public class SettingsKeys {
    public static final int SHIFT = InputConstants.MOD_SHIFT;
    public static final int CONTROL = InputConstants.MOD_CONTROL;

    private SettingsKeys() {
    }

    public static int mouseButton(int nativeButton) {
        return switch (nativeButton) {
            case InputConstants.MOUSE_BUTTON_LEFT -> 0;
            case InputConstants.MOUSE_BUTTON_RIGHT -> 1;
            case InputConstants.MOUSE_BUTTON_MIDDLE -> 2;
            default -> nativeButton - 1;
        };
    }

    public static int nativeMouseButton(int button) {
        return switch (button) {
            case 0 -> InputConstants.MOUSE_BUTTON_LEFT;
            case 1 -> InputConstants.MOUSE_BUTTON_RIGHT;
            case 2 -> InputConstants.MOUSE_BUTTON_MIDDLE;
            default -> button + 1;
        };
    }
}
