package com.hfstudio.minopp.gui.ui;

import java.util.ArrayList;
import java.util.List;

import com.hfstudio.minopp.game.CardFace;
import com.hfstudio.minopp.game.CardType;
import com.hfstudio.minopp.game.CardTypes;

public class CardArtwork {
    private CardArtwork() {
    }

    public static List<String> layers(CardFace face, String symbol) {
        if (face.isHidden()) return List.of("back");
        List<String> layers = new ArrayList<>(5);
        layers.add("frame_" + face.color.id());
        if (face.flexColor != null) layers.add("flex_" + face.flexColor.id());
        if (face.type().fast) layers.add("fast_overlay");
        layers.add(symbol);
        if (face.type() == CardTypes.POWER_NUMBER) layers.add("mark_power");
        return layers;
    }

    public static String symbol(CardFace face) {
        CardType type = face.type();
        if (type.numbered && !type.customSymbol) return "num_" + Math.max(0, face.number);
        int colon = type.symbol.indexOf(':');
        return type.symbol.substring(0, colon + 1) + "symbol_" + type.symbol.substring(colon + 1);
    }
}
