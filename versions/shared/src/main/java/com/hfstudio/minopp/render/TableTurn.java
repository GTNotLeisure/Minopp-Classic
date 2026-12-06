package com.hfstudio.minopp.render;

import java.util.UUID;

import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.Teams;
import com.hfstudio.minopp.game.TurnTransition;

public record TableTurn(int serial, UUID player, String name, int seat, int color, boolean ready,
                        boolean transitioning, boolean paused, TurnTransition transition) {
    public static final TableTurn EMPTY = new TableTurn(0, null, "", -1, 0xFFD85A, false, false, false, null);

    public static TableTurn capture(CardGame game) {
        var current = game.currentPlayer();
        if (current.eliminated || current.seat < 0) return EMPTY;
        int color = Teams.enabled(game.config()) && current.team >= 0 ? Teams.rgb(current.team) : 0xFFD85A;
        return new TableTurn(game.turnSerial, current.uuid, current.name, current.seat, color,
                !game.isTurnTransitioning() && !game.awaitingCutIn && game.decisions.isEmpty(),
                game.isTurnTransitioning(), !game.decisions.isEmpty(), game.turnTransition());
    }
}
