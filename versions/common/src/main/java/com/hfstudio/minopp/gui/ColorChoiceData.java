package com.hfstudio.minopp.gui;

import java.util.Arrays;
import java.util.UUID;

import com.hfstudio.minopp.game.CardColor;
import com.hfstudio.minopp.data.GameData;

public class ColorChoiceData {
    private ColorChoiceData() {
    }

    public static GameData write(ColorChoice choice, long revision) {
        GameData tag = new GameData();
        tag.putBoolean("active", choice.player() != null);
        tag.putLong("revision", revision);
        if (choice.player() == null) return tag;
        tag.putString("player", choice.player().toString());
        tag.putBoolean("ring", choice.ring());
        tag.putInt("hovered", choice.hovered());
        tag.putInt("seat", choice.seat());
        tag.putInt("seats", choice.seats());
        tag.putIntArray("colors", choice.colors().stream().mapToInt(CardColor::ordinal).toArray());
        return tag;
    }

    public static ColorChoice read(GameData tag) {
        if (!tag.getBoolean("active")) return ColorChoice.NONE;
        return new ColorChoice(UUID.fromString(tag.getString("player")), tag.getBoolean("ring"),
                tag.getInt("hovered"), Arrays.stream(tag.getIntArray("colors"))
                .mapToObj(index -> CardColor.values()[index]).toList(), tag.getInt("seat"), tag.getInt("seats"));
    }
}
