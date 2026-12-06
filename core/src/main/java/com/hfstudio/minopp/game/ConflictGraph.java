package com.hfstudio.minopp.game;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ConflictGraph {

    private final Map<String, Set<String>> links = new LinkedHashMap<>();
    private long revision;

    public long revision() {
        return revision;
    }

    public void link(String[] first, String... second) {
        boolean changed = false;
        for (String x : first) {
            for (String y : second) {
                if (x.equals(y)) continue;
                if (links.computeIfAbsent(x, key -> new LinkedHashSet<>()).add(y)) {
                    links.computeIfAbsent(y, key -> new LinkedHashSet<>()).add(x);
                    changed = true;
                }
            }
        }
        if (changed) revision++;
    }

    public List<String> of(String key) {
        Set<String> adjacent = links.get(key);
        return adjacent == null ? Collections.emptyList() : new ArrayList<>(adjacent);
    }

    public Set<String> keys() {
        return Collections.unmodifiableSet(links.keySet());
    }

    public List<String> clashes(String key, Set<String> active) {
        List<String> result = new ArrayList<>();
        Set<String> adjacent = links.get(key);
        if (adjacent != null && active.contains(key)) {
            for (String other : adjacent) {
                if (active.contains(other)) result.add(other);
            }
        }
        return result;
    }

    public void link(String first, String... second) {
        link(new String[]{first}, second);
    }

    public static String rule(String id) {
        return "rule:" + id;
    }

    public static String card(String typeId) {
        return "card:" + typeId;
    }

    private static String[] cards(String... ids) {
        String[] out = new String[ids.length];
        for (int i = 0; i < ids.length; i++) out[i] = card(ids[i]);
        return out;
    }

    public static ConflictGraph standard() {
        ConflictGraph graph = new ConflictGraph();
        // Broad stacking overlaps with draw defenses without replacing their targeted-effect responses.
        graph.link(
                rule(GameRules.STACK_ANY_DRAW),
                cards(
                        "wild_block",
                        "wild_shield",
                        "wild_no_u",
                        "wild_infinity_no_u",
                        "wild_rebound",
                        "wild_block_rebound",
                        "wild_block_deflect",
                        "wild_redirect"));
        // Skip and Reverse can also pass draw penalties on.
        graph.link(
                rule(GameRules.DEFLECT_DRAW),
                cards(
                        "wild_no_u",
                        "wild_infinity_no_u",
                        "wild_rebound",
                        "wild_block_rebound",
                        "wild_block_deflect",
                        "wild_redirect"));
        // Keep distinct matching symbols, scoring and response rules for these overlapping effects.
        graph.link(card("wild_draw6"), card("wild_plus6"));
        String[] repeatTurns = cards("skip_everyone", "bonus_turn", "play_again_10");
        graph.link(repeatTurns, repeatTurns);
        graph.link(card("wild_drawn_together"), card("wild_eggs_basket"));
        graph.link(card("wild_draw_color"), card("wild_infinity"));
        graph.link(card("wild_block"), card("wild_shield"));
        graph.link(card("wild_no_u"), card("wild_infinity_no_u"));
        // The 7-0 rule already swaps and rotates whole hands.
        graph.link(
                rule(GameRules.SEVEN_ZERO),
                cards(
                        "trade_hands",
                        "wild_swap_hands",
                        "aw_forced_swap",
                        "wild_hand_shuffle",
                        "wild_crossfade",
                        "wild_pass_hands",
                        "wild_force_trade"));
        // Extra plays compound with cards that grant another play or increase the turn quota.
        String[] extraPlays = cards(
                "skip_everyone",
                "bonus_turn",
                "play_again_10",
                "speed_up",
                "wild_double_speed",
                "wild_power_reverse",
                "flex_skip",
                "replay",
                "wild_replay",
                "trick_wild");
        graph.link(rule(GameRules.MULTI_PLAY), extraPlays);
        graph.link(rule(GameRules.MULTI_PLAY), card("fast_number"));
        graph.link(rule(GameRules.MULTI_PLAY), rule(GameRules.BRING_CARD));
        // Public hands remove the information gained from temporary reveals.
        graph.link(rule(GameRules.PEEK_HANDS), cards("reveal_hands", "wild_reveal_one"));
        graph.link(rule(GameRules.STACK_ANY_DRAW), rule(GameRules.STACK_DRAW4_ON_DRAW2));
        // No-bluffing prevents the illegal plays that a challenge detects.
        graph.link(rule(GameRules.CHALLENGE), rule(GameRules.NO_BLUFFING));
        return graph;
    }
}
