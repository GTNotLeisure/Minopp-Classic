package com.hfstudio.minopp.render;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.hfstudio.minopp.game.CardColor;
import com.hfstudio.minopp.game.CardFace;
import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPlayer;

public record TableFxView(int topUid, CardFace alternate, int pendingDraw, int victimSeat, List<Integer> skipped,
                          int signNumber, List<CardColor> colors, UUID balloonHolder, int balloonSeat, int balloonFuse,
                          int shoutSequence, int shoutSeat, List<Player> players) {
    public record Player(UUID id, int seat, boolean shouted, boolean coinUsed, int coinSequence, boolean noMercy) {
    }

    public static final TableFxView EMPTY = new TableFxView(-1, null, 0, -1, List.of(), 0, List.of(),
            null, -1, 0, 0, -1, List.of());

    public TableFxView {
        skipped = List.copyOf(skipped);
        colors = List.copyOf(colors);
        players = List.copyOf(players);
    }

    public static TableFxView capture(CardGame game, CardFace alternate) {
        List<Player> players = new ArrayList<>();
        for (CardPlayer p : game.players)
            players.add(new Player(p.uuid, p.seat, p.hasShoutedMino, p.coinUsed, p.coinUseSeq, p.coinUsed && p.coinNoMercy));
        int victim = game.debugHold && game.debugNext >= 0 ? game.debugNext : game.currentPlayerIndex;
        return new TableFxView(game.topCard == null ? -1 : game.topCard.uid,
                alternate,
                game.pendingDraw, victim >= 0 && victim < game.players.size() ? game.players.get(victim).seat : -1,
                skipped(game), game.signNumber, game.colors(), game.balloonHolder, seat(game, game.balloonHolder),
                game.balloonFuse, game.debugShoutSeq, seat(game, game.debugShoutBy), players);
    }

    private static int seat(CardGame game, UUID id) {
        if (id != null) for (CardPlayer p : game.players) if (p.uuid.equals(id)) return p.seat;
        return -1;
    }

    private static List<Integer> skipped(CardGame game) {
        List<Integer> result = new ArrayList<>();
        int count = game.players.size();
        int from = -1;
        UUID owner = game.topCard == null ? null : game.topCard.owner;
        for (int i = 0; i < count; i++) if (game.players.get(i).uuid.equals(owner)) from = i;
        if (from < 0) return result;
        int until = game.debugHold && game.debugNext >= 0 ? game.debugNext : game.currentPlayerIndex;
        int step = game.isAntiClockwise ? -1 : 1;
        if (count >= 2) {
            for (int i = Math.floorMod(from + step, count), guard = 0; i != until && guard < count;
                 i = Math.floorMod(i + step, count), guard++) {
                CardPlayer player = game.players.get(i);
                if (!player.eliminated && i != from) result.add(player.seat);
            }
        }
        if (result.isEmpty() && game.debug) result.add(game.players.get(from).seat);
        return result;
    }
}
