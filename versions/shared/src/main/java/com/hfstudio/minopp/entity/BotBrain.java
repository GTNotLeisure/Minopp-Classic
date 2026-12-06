package com.hfstudio.minopp.entity;

import java.util.UUID;
import java.util.function.IntUnaryOperator;

import com.hfstudio.minopp.game.AutoPlayer;
import com.hfstudio.minopp.game.CardGame;

public class BotBrain {
    public enum Action {
        WAIT, LOOK, PLAY, JUMP, START
    }

    private final AutoPlayer strategy = new AutoPlayer();
    private long lastTick, thinkingUntil, gameEnd;
    private boolean thinking;

    public AutoPlayer strategy() {
        return strategy;
    }

    public Action update(CardGame game, UUID player, long tick, boolean onGround, IntUnaryOperator random) {
        if (strategy.aiNoDelay < 2 && tick - lastTick < 10) return Action.WAIT;
        lastTick = tick;
        if (game != null) {
            if (game.awaitingCutIn || !game.decisions.isEmpty() || game.isTurnTransitioning()
                    || !game.currentPlayer().uuid.equals(player)) {
                thinking = false;
                return Action.LOOK;
            }
            if (!thinking) {
                int delay = strategy.aiNoDelay > 0 ? AutoPlayer.MIN_REACTION_TICKS
                        : 10 + random.applyAsInt(game.currentPlayerPhase == CardGame.PlayerActionPhase.DISCARD_DRAWN ? 10 : 40);
                thinkingUntil = tick + delay;
                thinking = true;
                return Action.LOOK;
            }
            if (tick < thinkingUntil) return Action.LOOK;
            thinking = false;
            gameEnd = -1;
            return Action.PLAY;
        }
        if (gameEnd == -1) gameEnd = tick + 100;
        else if (tick - gameEnd <= 20 * 3) return onGround ? Action.JUMP : Action.LOOK;
        else if (strategy.aiStartGame) return Action.START;
        return Action.LOOK;
    }
}
