package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPlayer;

public class CoinMotion {
    public record Frame(float scaleX, float scale, float use) {
    }

    private long game;
    private boolean side, spent;
    private int sequence;
    private long flippedAt, usedAt;

    public Frame update(CardGame game, CardPlayer me, long now) {
        if (this.game != game.id) {
            this.game = game.id;
            side = me.coinNoMercy;
            spent = me.coinUsed;
            sequence = me.coinUseSeq;
            flippedAt = usedAt = 0;
        }
        if (me.coinNoMercy != side) {
            side = me.coinNoMercy;
            flippedAt = now;
        }
        if (me.coinUsed && (!spent || sequence != me.coinUseSeq)) usedAt = now;
        spent = me.coinUsed;
        sequence = me.coinUseSeq;
        float flip = Math.min(1, (now - flippedAt) / 350f), use = Math.min(1, (now - usedAt) / 900f);
        float scaleX = flip < 1 ? (float) Math.abs(Math.cos(flip * Math.PI)) : 1, scale = 1;
        if (use < 1) {
            scaleX = (float) Math.abs(Math.cos(use * Math.PI * 6));
            scale = 1 + .45f * (float) Math.sin(use * Math.PI);
        }
        return new Frame(scaleX, scale, use);
    }

    public void clear() {
        game = 0;
        flippedAt = usedAt = 0;
    }
}
