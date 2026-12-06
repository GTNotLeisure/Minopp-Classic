package com.hfstudio.minopp.game;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.hfstudio.minopp.data.GameData;
import com.hfstudio.minopp.data.GameList;
import com.hfstudio.minopp.util.NbtUtil;

public class HandMask {

    private HandMask() {
    }

    public static final String HIDDEN_TYPE = "hidden";

    public static final int HIDDEN_HAND_SIZE = 24;

    private static final GameData HIDDEN_FACE = new CardFace(HIDDEN_TYPE, CardColor.WILD, -1).toTag();

    public static GameData maskTableTag(GameData tableTag, UUID viewer) {
        return maskTableTag(tableTag, viewer, true);
    }

    /**
     * Hides the faces of everyone else's hand and of the deck. With {@code showBacks} the side facing away from its
     * holder stays visible, as with real Flip cards; without it both sides are hidden.
     */
    public static GameData maskTableTag(GameData tableTag, UUID viewer, boolean showBacks) {
        return clientTableTag(tableTag, viewer, showBacks, false);
    }

    /**
     * Creates a client snapshot, excluding server-only challenge evidence even when all hands are revealed.
     */
    public static GameData clientTableTag(GameData tableTag, UUID viewer, boolean showBacks,
                                          boolean revealHands) {
        GameData copy = tableTag.copy();
        copy.remove("handAccess");
        copy.remove("bots");
        GameData seats = copy.compound("seats");
        for (String key : seats.keys())
            seats.compound(key)
                    .remove("hand");
        if (!copy.contains("game", 10)) return copy;
        GameData game = copy.compound("game");
        game.remove("challengeableHadColor");
        game.remove("suspendedDraw");
        long now = System.currentTimeMillis();
        boolean darkSide = game.getBoolean("darkSide");
        GameList players = game.list("players", 10);
        boolean participant = false;
        for (int i = 0; i < players.size(); i++) {
            GameData player = players.compound(i);
            if (viewer != null && NbtUtil.hasUUID(player, "uuid")
                    && viewer.equals(NbtUtil.getUUID(player, "uuid"))
                    && !player.getBoolean("eliminated")) {
                participant = true;
                break;
            }
        }
        long allUntil = revealHands || game.getInt("revealTurns") > 0 ? Long.MAX_VALUE
                : Math.max(game.getLong("revealUntil"), deadline(game.list("peekUntil", 10), viewer));
        UUID revealed = game.getInt("revealOneTurns") > 0 && NbtUtil.hasUUID(game, "revealedOne")
                ? NbtUtil.getUUID(game, "revealedOne")
                : null;
        Map<UUID, Long> shown = new HashMap<>();
        GameList timed = game.list("shownUntil", 10);
        for (int i = 0; i < timed.size(); i++) {
            GameData entry = timed.compound(i);
            if (NbtUtil.hasUUID(entry, "player")) shown.put(NbtUtil.getUUID(entry, "player"), entry.getLong("until"));
        }
        if (revealed != null) shown.put(revealed, Long.MAX_VALUE);
        GameList peeks = game.list("targetedPeeks", 10);
        if (participant) for (int i = 0; i < peeks.size(); i++) {
            GameData peek = peeks.compound(i);
            if (NbtUtil.hasUUID(peek, "viewer") && viewer.equals(NbtUtil.getUUID(peek, "viewer"))
                    && NbtUtil.hasUUID(peek, "target")) {
                shown.merge(NbtUtil.getUUID(peek, "target"), peek.getLong("until"), Math::max);
            }
        }
        GameList decisions = game.list("decisions", 10);
        for (int i = 0; i < decisions.size(); i++) {
            GameData decision = decisions.compound(i);
            if (viewer == null || !viewer.equals(NbtUtil.getUUID(decision, "player"))) {
                decision.remove("data");
                if (decision.getInt("answer") >= 0) decision.putInt("answer", 0);
                continue;
            }
            GameData data = decision.compound("data");
            if (CardDecisions.SWAP.equals(decision.getString("typeId")) && viewer != null
                    && NbtUtil.hasUUID(decision, "player")
                    && viewer.equals(NbtUtil.getUUID(decision, "player"))
                    && data.contains("offered")
                    && NbtUtil.hasUUID(data, "target"))
                shown.merge(NbtUtil.getUUID(data, "target"), decision.getLong("deadline"), Math::max);
        }
        Set<String> hiddenHolders = new HashSet<>();
        GameList hidden = game.list("hiddenCounts", 8);
        for (int i = 0; i < hidden.size(); i++) hiddenHolders.add(hidden.string(i));
        int placeholder = -2;
        int current = game.getInt("currentPlayer");
        if (viewer == null || current < 0 || current >= players.size()
                || !viewer.equals(NbtUtil.getUUID(players.compound(current), "uuid"))) game.putInt("drawnCard", -1);
        for (int i = 0; i < players.size(); i++) {
            GameData player = players.compound(i);
            UUID holder = NbtUtil.hasUUID(player, "uuid") ? NbtUtil.getUUID(player, "uuid") : null;
            boolean own = holder != null && holder.equals(viewer);
            long until = own || revealHands ? Long.MAX_VALUE
                    : participant && holder != null && !player.getBoolean("eliminated")
                    ? Math.max(allUntil, shown.getOrDefault(holder, 0L))
                    : 0;
            player.putLong("handVisibleFor", until == Long.MAX_VALUE ? Long.MAX_VALUE : Math.max(0, until - now));
            if (own) continue;
            if (holder != null && !player.getBoolean("eliminated") && hiddenHolders.contains(holder.toString()) && until <= now) {
                GameList obscured = new GameList();
                for (int j = 0; j < HIDDEN_HAND_SIZE; j++) {
                    GameData card = new GameData();
                    card.put("l", HIDDEN_FACE.copy());
                    card.put("d", HIDDEN_FACE.copy());
                    card.putInt("u", placeholder--);
                    obscured.add(card);
                }
                player.put("hand", obscured);
                continue;
            }

            GameList hand = player.list("hand", 10);
            for (int j = 0; j < hand.size(); j++) {
                GameData card = hand.compound(j);
                maskCard(card, darkSide, showBacks, until <= now);
                if (until <= now) card.putInt("u", placeholder--);
            }
        }
        GameList deck = game.list("deck", 10);
        for (int i = 0; i < deck.size(); i++) {
            maskCard(deck.compound(i), darkSide, showBacks && i == deck.size() - 1, true);
            deck.compound(i).putInt("u", placeholder--);
        }
        game.remove("peekUntil");
        game.remove("shownUntil");
        game.remove("targetedPeeks");
        if (viewer == null || !NbtUtil.hasUUID(game, "debugger") || !viewer.equals(NbtUtil.getUUID(game, "debugger"))) {
            game.remove("debugHand");
            game.remove("debugDrawn");
        }
        return copy;
    }

    private static long deadline(GameList list, UUID viewer) {
        if (viewer == null) return 0;
        for (int i = 0; i < list.size(); i++) {
            GameData entry = list.compound(i);
            if (NbtUtil.hasUUID(entry, "player") && viewer.equals(NbtUtil.getUUID(entry, "player")))
                return entry.getLong("until");
        }
        return 0;
    }

    private static void maskCard(GameData card, boolean darkSide, boolean showBacks, boolean hideActive) {
        String active = darkSide && card.contains("d") ? "d" : "l";
        if (hideActive) card.put(active, HIDDEN_FACE.copy());
        if (!showBacks && card.contains("d")) card.put(active.equals("d") ? "l" : "d", HIDDEN_FACE.copy());
    }
}
