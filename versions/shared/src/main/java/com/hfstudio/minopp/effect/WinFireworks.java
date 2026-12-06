package com.hfstudio.minopp.effect;

import java.util.List;

public class WinFireworks {
    public record Explosion(int shape, List<Integer> colors, List<Integer> fadeColors, boolean flicker, boolean trail) {
        public Explosion {
            colors = List.copyOf(colors);
            fadeColors = List.copyOf(fadeColors);
        }
    }

    public static final List<Explosion> EXPLOSIONS = List.of(
            new Explosion(0, List.of(0xD32F2F, 0xF4511E), List.of(0xEF9A9A, 0xFFAB91), false, false),
            new Explosion(1, List.of(0xFDD835, 0xC0CA33), List.of(0xFFF59D, 0xE6EE9C), false, false));

    private WinFireworks() {
    }
}
