package com.hfstudio.minopp.gui;

import java.util.UUID;
import java.util.function.BiFunction;

import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.PendingDecision;
import com.hfstudio.minopp.gui.ui.SettingsDraw;

public class CountdownPanel {
    private final SettingsDraw ui;
    private final SettingsFont font;
    private final BiFunction<String, Object[], String> text;

    public CountdownPanel(SettingsCanvas canvas, BiFunction<String, Object[], String> text) {
        ui = new SettingsDraw(canvas);
        font = new SettingsFont(canvas);
        this.text = text;
    }

    public void draw(CardGame game, UUID player, float centerX, int top, int maxWidth) {
        if (game == null) return;
        PendingDecision decision = game.decisionFor(player);
        if (decision == null && game.isTurnTransitioning()) {
            ui.fittedCentered(font, text.apply("gui.minopp.play.turn_handoff", new Object[]{game.currentPlayer().name}),
                    centerX, top, maxWidth, 0xFFFFD85A);
            return;
        }
        int seconds = decision == null ? game.turnSecondsRemaining()
                : (int) Math.max(0, (decision.deadline - System.currentTimeMillis() + 999) / 1000);
        if (seconds >= 0)
            ui.fittedCentered(font, text.apply(decision == null ? "gui.minopp.play.turn_time" : "gui.minopp.decision.time", new Object[]{seconds}),
                    centerX, top, maxWidth, seconds <= 5 ? 0xFFFF7050 : 0xFFFFE070);
    }
}
