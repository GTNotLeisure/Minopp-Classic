package com.hfstudio.minopp.gui;

import java.util.List;
import java.util.UUID;

import com.hfstudio.minopp.game.CardColor;

public record ColorChoice(UUID player, boolean ring, int hovered, List<CardColor> colors, int seat, int seats) {
    public static final ColorChoice NONE = new ColorChoice(null, false, -1, List.of(), 0, 0);

    public ColorChoice {
        colors = List.copyOf(colors);
    }
}
