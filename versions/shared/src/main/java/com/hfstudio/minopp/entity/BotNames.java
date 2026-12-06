package com.hfstudio.minopp.entity;

import java.util.HashSet;
import java.util.Set;
import java.util.function.IntUnaryOperator;

public class BotNames {
    private static final String[] NAMES = {"Pudding", "Luna", "Dusty", "Pepper", "Mochi", "Biscuit", "Nova", "Ziggy",
            "Clover", "Maple", "Pixel", "Sprout", "Tofu", "Juniper", "Waffle", "Comet", "Hazel", "Noodle", "Bean", "Pebble"};

    private BotNames() {
    }

    public static String available(Iterable<String> names, IntUnaryOperator random) {
        Set<String> used = new HashSet<>();
        for (String name : names) used.add(name);
        for (String name : NAMES) if (!used.contains(name)) return name;
        return random(random);
    }

    public static String random(IntUnaryOperator random) {
        return "MinoBot #" + (100 + random.applyAsInt(900));
    }
}
