package com.hfstudio.minopp.gui;

import java.util.function.BiFunction;

import com.hfstudio.minopp.config.Prefs;
import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.game.GameRules;
import com.hfstudio.minopp.gui.ui.SettingsDraw;

public class CursorHintPanel {
    private final SettingsDraw ui;
    private final SettingsFont font;
    private final BiFunction<String, Object[], String> text;

    public CursorHintPanel(SettingsCanvas canvas, BiFunction<String, Object[], String> text) {
        ui = new SettingsDraw(canvas);
        font = new SettingsFont(canvas);
        this.text = text;
    }

    private String translate(String key) {
        return text.apply(key, new Object[0]);
    }

    public void draw(CardGame game, CardPlayer me, boolean pointed, boolean overPile, boolean shoutHeld,
                     boolean flexHeld, int width, int height) {
        if (!pointed || me == null || !game.currentPlayer().equals(me)) return;
        boolean classic = Prefs.get("classicInteraction").value() != 0;
        boolean pass = classic && overPile;
        String key = switch (game.currentPlayerPhase) {
            case DISCARD_HAND -> pass ? "pass_draw" : "play";
            case DISCARD_DRAWN, CHAIN, BRING, SPEED, FAST -> pass ? "pass" : "play";
        };
        String message = translate("gui.minopp.play.cursor." + (classic ? key : "open_hand"));
        String shout = translate("gui.minopp.play.cursor.shout");
        String flex = translate("gui.minopp.play.cursor.flex");
        boolean shouting = classic && !pass && me.hand.size() == 2 && shoutHeld;
        boolean flexing = classic && !pass && flexHeld && me.powerOn && game.config().getBool(GameRules.FLEX_POWER);
        int lineHeight = font.lineHeight();
        int messageWidth = Math.max(font.getStringWidth(message),
                Math.max(shouting ? font.getStringWidth(shout) : 0, flexing ? font.getStringWidth(flex) : 0));
        int messageHeight = lineHeight * (1 + (shouting ? 1 : 0) + (flexing ? 1 : 0));
        ui.roundFrame(width / 2 + 8, height / 2 - messageHeight / 2 - 3,
                width / 2 + messageWidth + 17, height / 2 + messageHeight / 2 + 3, 3, 1,
                pass ? 0xC0FFC21E : 0x60FFFFFF, pass ? 0xC0402A08 : 0xA0101010, pass ? 0xC0281A04 : 0xA0000000);
        int top = height / 2 - messageHeight / 2;
        font.drawStringWithShadow(message, width / 2 + 12, top, pass ? 0xFFFFE15A : 0xFFFFFFDD);
        if (shouting) font.drawStringWithShadow(shout, width / 2 + 12, top += lineHeight, 0xFFFFFFDD);
        if (flexing) font.drawStringWithShadow(flex, width / 2 + 12, top + lineHeight, 0xFFFFD040);
    }
}
