package com.hfstudio.minopp.gui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.hfstudio.minopp.game.Card;
import com.hfstudio.minopp.game.CardFace;
import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPack;
import com.hfstudio.minopp.gui.ui.SearchMatch;
import com.hfstudio.minopp.util.Chat;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextFormatting;

public class CardTooltips {
    private static final Map<CardFace, Boolean> MATCHES = new HashMap<>();
    private static String searchQuery, languageMarker;
    private static long resources = -1;

    private CardTooltips() {
    }

    public static boolean matches(CardFace face, String query) {
        if (face.isHidden()) return false;
        if (query == null || query.isEmpty()) return true;
        String marker = I18n.format("gui.minopp.hand.search");
        long revision = CardThemes.INSTANCE.resourceRevision();
        if (!query.equals(searchQuery) || !marker.equals(languageMarker) || resources != revision) {
            MATCHES.clear();
            searchQuery = query;
            languageMarker = marker;
            resources = revision;
        }
        return MATCHES.computeIfAbsent(face, value -> SearchMatch.matches(value.getDisplayName().getUnformattedText()
                + '\n' + description(value) + '\n' + packLine(value), query));
    }

    public static String name(CardFace face) {
        return face.getDisplayName().getFormattedText();
    }

    public static void clearSearchCache() {
        MATCHES.clear();
        searchQuery = null;
        languageMarker = null;
        resources = -1;
    }

    public static String title(CardGame game, Card card) {
        return Chat.translatable("gui.minopp.hand.card_points", game.face(card).getDisplayName().getFormattedText(),
                CardGame.formatPoints(game.cardPoints(card))).getFormattedText();
    }

    public static String description(CardFace face) {
        String key = "game.minopp.card.type." + face.typeId + ".desc";
        return I18n.format(I18n.hasKey(key) ? key : "gui.minopp.hand.card_number");
    }

    public static String packLine(CardFace face) {
        String pack = CardPack.alias(face.type().packId);
        String key = "gui.minopp.pack." + pack;
        return TextFormatting.BLUE.toString() + TextFormatting.ITALIC + (I18n.hasKey(key) ? I18n.format(key) : pack);
    }

    public static List<String> lines(SettingsFont font, CardGame game, Card card, int width) {
        List<String> lines = new ArrayList<>();
        CardFace face = game.face(card);
        lines.add(title(game, card));
        lines.addAll(font.listFormattedStringToWidth(TextFormatting.GRAY + description(face), Math.max(80, Math.min(280, width - 32))));
        lines.add(packLine(face));
        return lines;
    }
}
