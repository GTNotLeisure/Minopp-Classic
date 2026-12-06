package com.hfstudio.minopp.gui.ui;

import com.hfstudio.minopp.game.CardColor;
import com.hfstudio.minopp.game.CardFace;
import com.hfstudio.minopp.game.CardPack;
import com.hfstudio.minopp.game.CardType;
import com.hfstudio.minopp.game.CardTypes;
import com.hfstudio.minopp.game.GameRules;
import com.hfstudio.minopp.game.TableConfig;

import java.util.ArrayList;
import java.util.List;

public class SettingsPreview {
    private SettingsPreview() {
    }

    public static CardFace sampleFace(CardPack.Entry entry, int variant, boolean expandedColors) {
        List<CardColor> colors = CardColor.forSide(entry.dark(), expandedColors);
        CardType type = CardTypes.get(entry.typeId());
        CardColor color = type.wild ? CardColor.WILD
                : type.fixedColor != null ? type.fixedColor : colors.get(Math.floorMod(variant, colors.size()));
        int[] numbers = entry.numbers();
        int number = numbers.length > 0 ? numbers[Math.min(variant, numbers.length - 1)] : -1;
        return new CardFace(type.id, color, number, entry.flexColor() && !entry.single() ? color.flexPartner() : null);
    }

    public static List<CardFace> buildPackPreview(TableConfig cfg) {
        List<CardFace> faces = new ArrayList<>();
        for (String id : cfg.packs) {
            CardPack p = CardPack.get(id);
            if (p != null && !p.entries.isEmpty()) faces.add(
                    sampleFace(p.entries.get(p.entries.size() - 1), faces.size(), cfg.getBool(GameRules.EIGHT_COLORS)));
            if (faces.size() >= 4) break;
        }
        if (faces.isEmpty()) faces.add(new CardFace("number", CardColor.RED, 7));
        return faces;
    }

    public static List<CardFace> buildPackFaces(CardPack pack) {
        List<CardFace> faces = new ArrayList<>();
        List<CardPack.Entry> actions = new ArrayList<>(), wilds = new ArrayList<>(), numbers = new ArrayList<>();
        for (CardPack.Entry e : pack.entries) {
            if (CardTypes.get(e.typeId()).numbered) numbers.add(e);
            else if (e.isWild()) wilds.add(e);
            else actions.add(e);
        }
        for (int i = actions.size() - 1; i >= 0 && faces.size() < 2; i--)
            faces.add(0, sampleFace(actions.get(i), i, false));
        if (!wilds.isEmpty()) faces.add(sampleFace(wilds.get(wilds.size() - 1), 0, false));
        for (int i = wilds.size() - 2; i >= 0 && faces.size() < 3; i--)
            faces.add(0, sampleFace(wilds.get(i), 0, false));
        for (int i = 0; i < numbers.size() && faces.size() < 3; i++)
            faces.add(0, sampleFace(numbers.get(i), 2 + i, false));
        return faces;
    }
}
