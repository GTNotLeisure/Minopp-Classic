package com.hfstudio.minopp.render;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.hfstudio.minopp.game.CardFace;
import com.hfstudio.minopp.game.CardColor;
import com.hfstudio.minopp.game.HandMask;
import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.game.GameRules;

public record TableHands(int seats, int move, int kind, boolean reverse, UUID from, UUID to, List<Hand> players) {
    public record Hand(UUID player, int seat, int count, boolean active, List<CardFace> backs) {
        public Hand {
            backs = List.copyOf(backs);
        }
    }

    private static final CardFace PLAIN_BACK = new CardFace(HandMask.HIDDEN_TYPE, CardColor.WILD, -1);
    public static final int FAN_LIMIT = 24;
    public static final TableHands EMPTY = new TableHands(0, 0, 0, false, null, null, List.of());

    public TableHands {
        players = List.copyOf(players);
    }

    public static TableHands capture(CardGame game, boolean showBacks) {
        List<Hand> players = new ArrayList<>();
        for (CardPlayer player : game.players) {
            boolean hidden = !player.eliminated && game.hiddenCounts.contains(player.uuid);
            int count = hidden ? HandMask.HIDDEN_HAND_SIZE : player.hand.size();
            List<CardFace> backs = new ArrayList<>();
            if (hidden && showBacks) for (int i = 0; i < count; i++) backs.add(PLAIN_BACK);
            if (showBacks && !hidden)
                for (int i = Math.max(0, player.hand.size() - FAN_LIMIT); i < player.hand.size(); i++) {
                    CardFace back = player.hand.get(i).backFace(game.darkSide);
                    backs.add(back == null ? PLAIN_BACK : back);
                }
            players.add(new Hand(player.uuid, player.seat, count, !player.eliminated, backs));
        }
        return new TableHands(game.config().getInt(GameRules.MAX_PLAYERS), game.handMoveCounter, game.handMoveKind,
                game.isAntiClockwise, game.lastSwapFromUuid, game.lastSwapToUuid, players);
    }
}
