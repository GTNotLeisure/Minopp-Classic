package com.hfstudio.minopp.gui;

import java.util.function.BiFunction;

import com.hfstudio.minopp.game.RoundSummary;
import com.hfstudio.minopp.gui.ui.SettingsDraw;

public class IdleTablePanel {
    private final SettingsFont font;
    private final SettingsDraw ui;
    private final SettlementPanel settlement;
    private final BiFunction<String, Object[], String> text;

    public IdleTablePanel(SettingsCanvas canvas, BiFunction<String, Object[], String> text) {
        font = new SettingsFont(canvas);
        ui = new SettingsDraw(canvas);
        settlement = new SettlementPanel(canvas, text);
        this.text = text;
    }

    private void line(String text, int x, int y, int color) {
        ui.drawStringWithBackdrop(font, text, x, y, color);
    }

    public void draw(String state, int occupied, int seats, int deck, RoundSummary summary, int x, int y) {
        int lineHeight = font.lineHeight();
        for (String part : state.split("\n")) {
            line(part, x, y, -1);
            y += lineHeight;
        }
        y += lineHeight;
        line(text.apply("gui.minopp.play.start_hint", new Object[0]), x, y, 0xFF00DD55);
        y += lineHeight;
        line(text.apply("gui.minopp.play.seat_info", new Object[]{occupied, seats, deck}), x, y, 0xFFAAAAAA);
        settlement.draw(summary, x, y + lineHeight + 6);
    }
}
