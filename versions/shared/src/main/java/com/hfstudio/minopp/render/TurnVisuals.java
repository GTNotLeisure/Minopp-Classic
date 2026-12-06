package com.hfstudio.minopp.render;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPlayer;

public class TurnVisuals {
    private TurnVisuals() {
    }

    public static boolean isSkip(String id) {
        return switch (id) {
            case "skip", "skip_everyone", "aw_skip", "aw_skip_two", "flex_skip", "reverse_skip" -> true;
            default -> false;
        };
    }

    public static List<Integer> skippedSeats(CardGame game) {
        List<Integer> result = new ArrayList<>();
        int count = game.players.size(), from = -1;
        UUID owner = game.topCard == null ? null : game.topCard.owner;
        for (int i = 0; i < count; i++) if (game.players.get(i).uuid.equals(owner)) from = i;
        if (from < 0) return result;
        int until = game.debugHold && game.debugNext >= 0 ? game.debugNext : game.currentPlayerIndex;
        int step = game.isAntiClockwise ? -1 : 1;
        if (count >= 2) for (int i = Math.floorMod(from + step, count), visited = 0; i != until && visited < count;
                             i = Math.floorMod(i + step, count), visited++) {
            CardPlayer player = game.players.get(i);
            if (!player.eliminated && i != from) result.add(player.seat);
        }
        if (result.isEmpty() && game.debug) result.add(game.players.get(from).seat);
        return result;
    }
}
