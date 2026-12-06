package com.hfstudio.minopp.gui;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.resources.ResourceLocation;

public class SettingsResources {
    private static final Map<String, ResourceLocation> IDS = new HashMap<>();

    private SettingsResources() {
    }

    public static ResourceLocation id(String name) {
        return IDS.computeIfAbsent(name, key -> {
            int colon = key.indexOf(':');
            return ResourceLocation.fromNamespaceAndPath(colon < 0 ? "minopp" : key.substring(0, colon), key.substring(colon + 1));
        });
    }
}
