package com.hfstudio.minopp.gui;

import java.util.function.BiFunction;

import com.hfstudio.minopp.gui.ui.SettingsDraw;

public class TurnAlarm {
    private final SettingsCanvas canvas;
    private final SettingsDraw ui;
    private final SettingsFont font;
    private final BiFunction<String, Object[], String> text;

    public TurnAlarm(SettingsCanvas canvas, BiFunction<String, Object[], String> text) {
        this.canvas = canvas;
        this.text = text;
        ui = new SettingsDraw(canvas);
        font = new SettingsFont(canvas);
    }

    public void draw(int width, int height) {
        if (!TurnAttention.LOCAL.alarm()) return;
        String message = text.apply("gui.minopp.play.cursor.dead_man", new Object[0]);
        int lineHeight = font.lineHeight();
        int half = font.getStringWidth(message) / 2;
        float pulse = (float) (.5 + .5 * Math.sin(System.currentTimeMillis() / 1600.0 * Math.PI * 2));
        int glow = (int) (60 + 120 * pulse) << 24 | 0xFFC21E;
        canvas.push();
        canvas.translate(width / 2, height / 2 + 14, 0);
        ui.roundRect(-half - 9, -3, half + 9, lineHeight + 5, 7, glow);
        ui.roundFrame(-half - 7, -1, half + 7, lineHeight + 3, 6, 1, 0xFFFFC21E, 0xE0402A08, 0xE0281A04);
        font.drawStringWithShadow(message, -half, 1, 0xFFFFF2C0);
        canvas.pop();
    }
}
