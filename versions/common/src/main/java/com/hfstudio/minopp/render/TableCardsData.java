package com.hfstudio.minopp.render;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.hfstudio.minopp.game.CardFace;
import com.hfstudio.minopp.game.CardColor;
import com.hfstudio.minopp.render.TableCards.Played;
import com.hfstudio.minopp.data.GameData;
import com.hfstudio.minopp.data.GameList;

public class TableCardsData {
    private TableCardsData() {
    }

    public static GameData write(TableCards cards) {
        GameData tag = new GameData();
        tag.putBoolean("active", cards.active());
        if (!cards.active()) return tag;
        tag.putLong("game", cards.game());
        tag.putBoolean("dark", cards.dark());
        tag.putString("currentColor", cards.currentColor().id());
        tag.put("turn", TableTurnData.write(cards.turn()));
        tag.put("rolls", TableRollsData.write(cards.rolls()));
        tag.put("effects", TableFxData.write(cards.effects()));
        if (cards.drawBack() != null) tag.put("drawBack", cards.drawBack().toTag());
        if (cards.top() != null) tag.put("top", cards.top().toTag());
        if (cards.owner() != null) tag.putString("owner", cards.owner().toString());
        if (cards.lastPlayedBy() != null) tag.putString("lastPlayedBy", cards.lastPlayedBy().toString());
        tag.put("played", writeCards(cards.played()));
        tag.put("discarded", writeCards(cards.discarded()));
        tag.put("hands", TableHandsData.write(cards.hands()));
        return tag;
    }

    private static GameList writeCards(List<Played> cards) {
        GameList list = new GameList();
        for (Played card : cards) {
            GameData item = new GameData();
            item.put("face", card.face().toTag());
            if (card.owner() != null) item.putString("owner", card.owner().toString());
            item.putInt("index", card.index());
            list.add(item);
        }
        return list;
    }

    public static TableCards read(GameData tag) {
        if (!tag.getBoolean("active")) return TableCards.EMPTY;
        return new TableCards(tag.getLong("game"), true, tag.getBoolean("dark"),
                tag.contains("drawBack") ? CardFace.fromTag(tag.compound("drawBack")) : null,
                tag.contains("top") ? CardFace.fromTag(tag.compound("top")) : null,
                tag.contains("owner") ? UUID.fromString(tag.getString("owner")) : null,
                readCards(tag.list("played", 10)), readCards(tag.list("discarded", 10)), TableHandsData.read(tag.compound("hands")),
                color(tag.getString("currentColor")), TableTurnData.read(tag.compound("turn")), TableRollsData.read(tag.compound("rolls")), TableFxData.read(tag.compound("effects")),
                tag.contains("lastPlayedBy") ? UUID.fromString(tag.getString("lastPlayedBy")) : null);
    }

    private static CardColor color(String id) {
        CardColor color = CardColor.byId(id);
        return color == null ? CardColor.WILD : color;
    }

    private static List<Played> readCards(GameList list) {
        List<Played> cards = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            GameData item = list.compound(i);
            cards.add(new Played(CardFace.fromTag(item.compound("face")),
                    item.contains("owner") ? UUID.fromString(item.getString("owner")) : null, item.getInt("index")));
        }
        return cards;
    }
}
