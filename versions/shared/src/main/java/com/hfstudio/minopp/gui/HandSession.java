package com.hfstudio.minopp.gui;

import java.util.UUID;

import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPlayer;

public class HandSession {
    public static final HandSession LOCAL = new HandSession();
    private final HandLayout layout = new HandLayout();
    private final HandMotion motion = new HandMotion();
    private final CoinMotion coin = new CoinMotion();
    private final DiceTray dice = new DiceTray();
    private final HandCallouts callouts = new HandCallouts();
    private final TurnNotice turn = new TurnNotice();
    private long game;
    private UUID player;
    private CardGame snapshot;

    public HandLayout layout() {
        return layout;
    }

    public HandMotion motion() {
        return motion;
    }

    public CoinMotion coin() {
        return coin;
    }

    public DiceTray dice() {
        return dice;
    }

    public HandCallouts callouts() {
        return callouts;
    }

    public TurnNotice turn() {
        return turn;
    }

    public void update(CardGame game, CardPlayer me, String theme, long now) {
        if (game == null || me == null) {
            clear();
            return;
        }
        if (this.game != game.id || !me.uuid.equals(player)) {
            layout.clear();
            this.game = game.id;
            player = me.uuid;
        }
        if (snapshot != game) {
            motion.update(game, me, theme, now);
            callouts.update(game, me, now);
            snapshot = game;
        }
        motion.advance(now);
    }

    public void clear() {
        layout.clear();
        motion.clear();
        coin.clear();
        dice.clear();
        callouts.clear();
        turn.clear();
        game = 0;
        player = null;
        snapshot = null;
    }
}
