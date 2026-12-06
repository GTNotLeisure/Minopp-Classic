package com.hfstudio.minopp.render;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.hfstudio.minopp.game.CardFace;
import com.hfstudio.minopp.game.CardColor;
import com.hfstudio.minopp.render.TableCards.Played;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

public class TableCardsData {
    private TableCardsData() {
    }

    public static NBTTagCompound write(TableCards cards) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setBoolean("active", cards.active());
        if (!cards.active()) return tag;
        tag.setLong("game", cards.game());
        tag.setBoolean("dark", cards.dark());
        tag.setString("currentColor", cards.currentColor().id());
        tag.setTag("turn", TableTurnData.write(cards.turn()));
        tag.setTag("rolls", TableRollsData.write(cards.rolls()));
        tag.setTag("effects", TableFxData.write(cards.effects()));
        if (cards.drawBack() != null) tag.setTag("drawBack", cards.drawBack().toTag());
        if (cards.top() != null) tag.setTag("top", cards.top().toTag());
        if (cards.owner() != null) tag.setString("owner", cards.owner().toString());
        if (cards.lastPlayedBy() != null) tag.setString("lastPlayedBy", cards.lastPlayedBy().toString());
        tag.setTag("played", writeCards(cards.played()));
        tag.setTag("discarded", writeCards(cards.discarded()));
        tag.setTag("hands", TableHandsData.write(cards.hands()));
        return tag;
    }

    private static NBTTagList writeCards(List<Played> cards) {
        NBTTagList list = new NBTTagList();
        for (Played card : cards) {
            NBTTagCompound item = new NBTTagCompound();
            item.setTag("face", card.face().toTag());
            if (card.owner() != null) item.setString("owner", card.owner().toString());
            item.setInteger("index", card.index());
            list.appendTag(item);
        }
        return list;
    }

    public static TableCards read(NBTTagCompound tag) {
        if (!tag.getBoolean("active")) return TableCards.EMPTY;
        return new TableCards(tag.getLong("game"), true, tag.getBoolean("dark"),
                tag.hasKey("drawBack") ? CardFace.fromTag(tag.getCompoundTag("drawBack")) : null,
                tag.hasKey("top") ? CardFace.fromTag(tag.getCompoundTag("top")) : null,
                tag.hasKey("owner") ? UUID.fromString(tag.getString("owner")) : null,
                readCards(tag.getTagList("played", 10)), readCards(tag.getTagList("discarded", 10)), TableHandsData.read(tag.getCompoundTag("hands")),
                color(tag.getString("currentColor")), TableTurnData.read(tag.getCompoundTag("turn")), TableRollsData.read(tag.getCompoundTag("rolls")), TableFxData.read(tag.getCompoundTag("effects")),
                tag.hasKey("lastPlayedBy") ? UUID.fromString(tag.getString("lastPlayedBy")) : null);
    }

    private static CardColor color(String id) {
        CardColor color = CardColor.byId(id);
        return color == null ? CardColor.WILD : color;
    }

    private static List<Played> readCards(NBTTagList list) {
        List<Played> cards = new ArrayList<>();
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound item = list.getCompoundTagAt(i);
            cards.add(new Played(CardFace.fromTag(item.getCompoundTag("face")),
                    item.hasKey("owner") ? UUID.fromString(item.getString("owner")) : null, item.getInteger("index")));
        }
        return cards;
    }
}
