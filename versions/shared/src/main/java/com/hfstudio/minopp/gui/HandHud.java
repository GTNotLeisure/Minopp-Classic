package com.hfstudio.minopp.gui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiFunction;

import com.hfstudio.minopp.config.Prefs;
import com.hfstudio.minopp.game.Card;
import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.gui.HandLayout.Mode;
import com.hfstudio.minopp.gui.ui.SettingsDraw;

public class HandHud {
    private final HandSession session;
    private final SettingsCanvas canvas;
    private final SettingsFont font;
    private final HandPainter painter;
    private final CoinPanel coin;
    private final SettingsDraw ui;
    private final BiFunction<String, Object[], String> text;
    private final TablePileInput pile = new TablePileInput();
    private final Map<Integer, Boolean> playable = new HashMap<>();
    private CardGame snapshot;
    private List<Card> cards = List.of();
    private List<Integer> identities = List.of();

    public HandHud(SettingsCanvas canvas, BiFunction<String, Object[], String> text, HandSession session) {
        this.session = session;
        this.canvas = canvas;
        this.text = text;
        font = new SettingsFont(canvas);
        ui = new SettingsDraw(canvas);
        painter = new HandPainter(canvas, ui);
        coin = new CoinPanel(canvas, text, action -> {
        }, session.coin(), session.dice());
    }

    public boolean draw(CardGame game, CardPlayer me, long table, String theme, int width, int height) {
        boolean drawn = drawCards(game, me, table, theme, width, height);
        if (drawn) drawTurn(game, me.uuid, width, height);
        return drawn;
    }

    public boolean drawCards(CardGame game, CardPlayer me, long table, String theme, int width, int height) {
        if (me == null || me.hand.isEmpty()) {
            pile.close();
            return false;
        }
        long now = System.currentTimeMillis();
        session.update(game, me, theme, now);
        if (snapshot != game) {
            snapshot = game;
            playable.clear();
            cards = new ArrayList<>(me.hand);
            cards.sort((a, b) -> a.compareTo(b, game.darkSide));
            identities = cards.stream().map(card -> card.uid).toList();
        }
        pile.open(table);
        boolean ownTurn = game.currentPlayer().equals(me) && !game.awaitingCutIn && !game.isTurnTransitioning();
        boolean vertical = Prefs.get("classicInteraction").value() != 0;
        int scale = Prefs.get("handScale").value();
        HandLayout layout = session.layout();
        layout.cards(game.id, identities);
        layout.arrange(width, height, cards.size(), scale, vertical, Mode.HUD, index -> ownTurn && playable(game, me, cards.get(index)),
                new HandLayout.Frame(TurnAttention.LOCAL.partialTicks(), TurnAttention.LOCAL.handZoomProgress(), me.hand.size()));
        painter.draw(new HandPainter.View(width, height, 0, HandLayout.cardWidth(width, scale), vertical, Mode.HUD,
                        theme, pile.x(width * .5f), pile.y(height * .25f)), game, me, cards, layout,
                session.motion(), card -> playable(game, me, card), now);
        session.callouts().draw(canvas, font, width, height, now);
        coin.draw(game, me, width, height);
        return true;
    }

    public void drawTurn(CardGame game, UUID player, int width, int height) {
        HandLayout layout = session.layout();
        session.turn().draw(game, player, ui, font, text, width / 2,
                layout.turnNoticeTop(height, Prefs.get("classicInteraction").value() != 0), width - 32);
    }

    private boolean playable(CardGame game, CardPlayer me, Card card) {
        return playable.computeIfAbsent(card.uid, uid -> game.decisions.isEmpty()
                && (game.currentPlayer().equals(me) && !game.awaitingCutIn && !game.isTurnTransitioning()
                ? game.canPlay(me, card) : game.whyCannotPlay(me, card, false) == null));
    }

    public void hide() {
        pile.close();
    }

    public void clear() {
        hide();
        snapshot = null;
        cards = List.of();
        identities = List.of();
        playable.clear();
        session.clear();
    }
}
