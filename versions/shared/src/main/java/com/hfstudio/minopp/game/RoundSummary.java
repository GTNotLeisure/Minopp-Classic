package com.hfstudio.minopp.game;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record RoundSummary(List<Entry> entries, int target, String matchWinner) {
    public static final RoundSummary EMPTY = new RoundSummary(List.of(), 0, "");

    public record Entry(String name, int cards, int points, int gained, int total, boolean winner) {
    }

    public RoundSummary {
        entries = List.copyOf(entries);
    }

    public static RoundSummary score(CardGame game, List<CardPlayer> winners, Map<UUID, Integer> scores, int target) {
        if (winners.isEmpty()) return EMPTY;
        List<CardPlayer> losers = new ArrayList<>(game.players);
        losers.removeAll(winners);
        int points = game.handPoints(losers);
        List<Entry> entries = new ArrayList<>();
        CardPlayer best = null;
        int bestScore = -1;
        for (CardPlayer winner : winners) {
            int total = target > 0 ? scores.merge(winner.uuid, points,
                    (a, b) -> (int) Math.min(Integer.MAX_VALUE, (long) a + b)) : points;
            entries.add(new Entry(winner.name, winner.hand.size(), 0, points, total, true));
            if (total > bestScore) {
                best = winner;
                bestScore = total;
            }
        }
        losers.sort(Comparator.comparingInt(player -> game.handPoints(List.of(player))));
        for (CardPlayer player : losers)
            entries.add(new Entry(player.name, player.hand.size(), game.handPoints(List.of(player)),
                    0, scores.getOrDefault(player.uuid, 0), false));
        String matchWinner = target > 0 && best != null && bestScore >= target ? best.name : "";
        if (!matchWinner.isEmpty()) scores.clear();
        return new RoundSummary(entries, target, matchWinner);
    }
}
