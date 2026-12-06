package com.hfstudio.minopp.game;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.hfstudio.minopp.game.GameRules.Rule;

public class Conflicts {

    private Conflicts() {
    }

    private static final ConflictGraph GRAPH = ConflictGraph.standard();

    public static long revision() {
        return GRAPH.revision();
    }

    public static String rule(String id) {
        return ConflictGraph.rule(id);
    }

    public static String card(String typeId) {
        return ConflictGraph.card(typeId);
    }

    /**
     * Marks every key in {@code a} as not recommended with every key in {@code b}.
     */
    public static void link(String[] a, String... b) {
        GRAPH.link(a, b);
    }

    public static void link(String a, String... b) {
        GRAPH.link(a, b);
    }

    /**
     * What a rule or card is not recommended with, in a stable order.
     */
    public static List<String> of(String key) {
        return GRAPH.of(key);
    }

    public static Set<String> keys() {
        return GRAPH.keys();
    }

    /**
     * Returns an immutable snapshot of active rule and card keys, using merged counts and enabled card sides.
     */
    public static Set<String> activeKeys(TableConfig cfg) {
        Set<String> active = new LinkedHashSet<>();
        for (Rule rule : GameRules.all()) if (cfg.getBool(rule.id())) active.add(rule(rule.id()));
        addActiveCards(active, cfg.faceCounts(false));
        if (cfg.getBool(GameRules.FLIP_MODE)) addActiveCards(active, cfg.faceCounts(true));
        return Collections.unmodifiableSet(active);
    }

    private static void addActiveCards(Set<String> active, Map<CardFace, Integer> counts) {
        for (Map.Entry<CardFace, Integer> entry : counts.entrySet()) {
            if (entry.getValue() > 0) active.add(card(entry.getKey().typeId));
        }
    }

    /**
     * Whether a rule is on or a card is in the deck of this table.
     */
    public static boolean isActive(String key, TableConfig cfg) {
        if (key.startsWith("rule:")) return cfg.getBool(key.substring(5));
        return key.startsWith("card:") && activeKeys(cfg).contains(key);
    }

    /**
     * The keys {@code key} clashes with that are active right now, when {@code key} itself is active too.
     */
    public static List<String> clashes(String key, TableConfig cfg) {
        if (!GRAPH.keys().contains(key)) return new ArrayList<>();
        return GRAPH.clashes(key, activeKeys(cfg));
    }
}
