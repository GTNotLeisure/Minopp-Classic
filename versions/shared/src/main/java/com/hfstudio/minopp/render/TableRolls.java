package com.hfstudio.minopp.render;

import java.util.UUID;

import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPlayer;

public record TableRolls(Die die, Toss toss, Lucky lucky) {
    public record Die(int sequence, int seat, int sides, int result) {
    }

    public record Toss(int sequence, int heads, int tails, boolean headsUp) {
    }

    public record Lucky(int sequence, int seat, int result) {
    }

    public static final TableRolls EMPTY = new TableRolls(new Die(0, -1, 0, 0), new Toss(0, -1, -1, false), new Lucky(0, -1, 0));

    public static TableRolls capture(CardGame game) {
        return new TableRolls(new Die(game.diceSeq, seat(game, game.diceRoller), game.diceSides, game.diceResult),
                new Toss(game.tossSeq, seat(game, game.tossHeads), seat(game, game.tossTails), game.tossHeadsUp),
                new Lucky(game.luckySeq, seat(game, game.luckyPlayer), game.luckyResult));
    }

    private static int seat(CardGame game, UUID player) {
        if (player != null) for (CardPlayer entry : game.players) if (entry.uuid.equals(player)) return entry.seat;
        return -1;
    }
}
