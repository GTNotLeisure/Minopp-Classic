package com.hfstudio.minopp.gui;

import java.util.ArrayList;
import java.util.List;

import com.hfstudio.minopp.gui.ui.SettingsDraw;

public class StatusPanel {
    private final SettingsCanvas canvas;
    private final SettingsFont font;
    private final SettingsDraw ui;

    public StatusPanel(SettingsCanvas canvas) {
        this.canvas = canvas;
        font = new SettingsFont(canvas);
        ui = new SettingsDraw(canvas);
    }

    public int draw(List<GameStatusText.Line> source, int x, int y, int width, int height, boolean compact) {
        if (width <= 0 || height <= 0) return 0;
        float scale = compact ? .9f : 1;
        List<GameStatusText.Line> lines = new ArrayList<>();
        for (GameStatusText.Line line : source) {
            if (line.text().isEmpty()) lines.add(line);
            else for (String part : font.listFormattedStringToWidth(line.text(), (int) (width / scale)))
                lines.add(new GameStatusText.Line(part, line.color()));
        }
        int lineHeight = font.lineHeight();
        int fullHeight = lines.size() * lineHeight;
        if (compact && fullHeight > 0) scale = Math.min(scale, height / (float) fullHeight);
        canvas.scissor(x - 2, y, x + width + 2, y + height);
        canvas.push();
        canvas.translate(x, y, 0);
        canvas.scale(scale, scale, 1);
        int lineY = 0;
        for (GameStatusText.Line line : lines) {
            if ((lineY + lineHeight) * scale > height) break;
            if (!line.text().isEmpty()) {
                int color = line.color() == GameStatusText.PULSE ? ui.lerpColor(-1, 0xFFFFE15A,
                        (float) (.5 + .5 * Math.sin(System.currentTimeMillis() / 1600.0 * Math.PI * 2))) : line.color();
                ui.drawStringWithBackdrop(font, line.text(), 0, lineY, color);
            }
            lineY += lineHeight;
        }
        canvas.pop();
        canvas.endScissor();
        return Math.min(height, (int) Math.ceil(fullHeight * scale));
    }
}
