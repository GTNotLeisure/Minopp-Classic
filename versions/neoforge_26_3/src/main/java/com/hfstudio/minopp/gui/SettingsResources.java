package com.hfstudio.minopp.gui;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.resources.Identifier;

public class SettingsResources {
    private static final Map<String, Identifier> IDS = new HashMap<>();

    private SettingsResources() {
    }

    public static Identifier id(String name) {
        return IDS.computeIfAbsent(name, key -> {
            int colon = key.indexOf(':');
            return Identifier.fromNamespaceAndPath(colon < 0 ? "minopp" : key.substring(0, colon), key.substring(colon + 1));
        });
    }
}
