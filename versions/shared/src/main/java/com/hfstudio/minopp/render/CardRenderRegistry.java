package com.hfstudio.minopp.render;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

import com.hfstudio.minopp.game.CardFace;
import com.hfstudio.minopp.game.CardTypes;
import com.hfstudio.minopp.gui.ui.CardArtwork;

public class CardRenderRegistry {
    private static final Map<String, Function<CardFace, List<String>>> LAYERS = new HashMap<>();
    private static final Map<String, Function<CardFace, String>> SYMBOLS = new HashMap<>();
    private static long revision;

    private CardRenderRegistry() {
    }

    public static void register(String type, Function<CardFace, List<String>> layers) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(layers, "layers");
        if (!CardTypes.exists(type)) throw new IllegalArgumentException("Unknown card type: " + type);
        if (LAYERS.putIfAbsent(type, layers) != null)
            throw new IllegalArgumentException("Card artwork already registered: " + type);
        revision++;
    }

    public static void registerSymbol(String type, Function<CardFace, String> symbol) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(symbol, "symbol");
        if (!CardTypes.exists(type)) throw new IllegalArgumentException("Unknown card type: " + type);
        if (SYMBOLS.putIfAbsent(type, symbol) != null)
            throw new IllegalArgumentException("Card symbol already registered: " + type);
        revision++;
    }

    public static List<String> layers(CardFace face) {
        if (face.isHidden()) return List.of("back");
        Function<CardFace, List<String>> provider = LAYERS.get(face.typeId);
        return provider == null ? CardArtwork.layers(face, symbol(face)) : List.copyOf(provider.apply(face));
    }

    public static String symbol(CardFace face) {
        Function<CardFace, String> provider = SYMBOLS.get(face.typeId);
        return provider == null ? CardArtwork.symbol(face) : Objects.requireNonNull(provider.apply(face), "symbol layer");
    }

    public static int layerTint(CardFace face, boolean enabled, String texture) {
        if (!enabled || face == null || face.color.isWild()) return 0xFFFFFF;
        int nameStart = texture.lastIndexOf('/') + 1;
        return texture.startsWith("num_", nameStart) || texture.startsWith("corner_num_", nameStart)
                ? face.color.rgb & 0xFFFFFF : 0xFFFFFF;
    }

    public static long revision() {
        return revision;
    }
}
