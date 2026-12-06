package com.hfstudio.minopp.gui;

import java.util.function.BiFunction;

import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.RoundSummary;
import com.hfstudio.minopp.gui.ui.SettingsDraw;

public class SettlementPanel {
    private final SettingsFont font;
    private final SettingsDraw ui;
    private final BiFunction<String, Object[], String> text;

    public SettlementPanel(SettingsCanvas canvas, BiFunction<String, Object[], String> text) {
        font = new SettingsFont(canvas);
        ui = new SettingsDraw(canvas);
        this.text = text;
    }

    private String translate(String key, Object... args) {
        return text.apply(key, args);
    }

    private void line(String text, int x, int y, int color) {
        ui.drawStringWithBackdrop(font, text, x, y, color);
    }

    public int draw(RoundSummary summary, int x, int y) {
        if (summary.entries().isEmpty()) return 0;
        int lineHeight = font.lineHeight();
        int top = y;
        line(translate("gui.minopp.settle.title"), x, y, 0xFFFFD040);
        y += lineHeight + 2;
        int rank = 1;
        for (RoundSummary.Entry entry : summary.entries()) {
            String label;
            if (entry.winner()) {
                label = "§6★ §f" + translate("gui.minopp.settle.winner", entry.name(), CardGame.formatPoints(entry.gained()));
                if (summary.target() > 0)
                    label += "§7" + translate("gui.minopp.settle.total", CardGame.formatPoints(entry.total()), summary.target());
            } else
                label = "§7" + (++rank) + ". §f" + translate("gui.minopp.settle.loser", entry.name(), entry.cards(), CardGame.formatPoints(entry.points()));
            line(label, x, y, -1);
            y += lineHeight;
        }
        if (!summary.matchWinner().isEmpty()) {
            line(translate("gui.minopp.settle.match", summary.matchWinner()), x, y + 2, 0xFFFFD040);
            y += lineHeight + 2;
        }
        return y - top;
    }
}
