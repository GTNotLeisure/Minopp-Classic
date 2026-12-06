package com.hfstudio.minopp.gui.ui;

import com.hfstudio.minopp.gui.SettingsFont;

public class ChoiceButton extends UiButton {
    public ChoiceButton(int id, int x, int y, int width, int height, String text) {
        super(id, x, y, width, height, text);
    }

    public ChoiceButton(int id, int x, int y, int width, int height, String text, int accent) {
        super(id, x, y, width, height, text, accent);
    }

    @Override
    protected void drawLabel(SettingsDraw ui, SettingsFont font, int y, int color) {
        ui.fittedCentered(font, displayString, xPosition + width / 2f, y + (height - 8) / 2f, width - 10, color);
    }
}
