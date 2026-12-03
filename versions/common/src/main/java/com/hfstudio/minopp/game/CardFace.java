package com.hfstudio.minopp.game;

import java.util.Objects;

import com.hfstudio.minopp.data.GameData;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public class CardFace implements Comparable<CardFace> {

    public final String typeId;
    public final CardColor color;
    public final int number;
    public final CardColor flexColor;

    private final int hash;

    public CardFace(String typeId, CardColor color, int number, CardColor flexColor) {
        this.typeId = typeId;
        this.color = color;
        this.number = number;
        this.flexColor = flexColor;
        this.hash = Objects.hash(typeId, color, number, flexColor);
    }

    public CardFace(String typeId, CardColor color, int number) {
        this(typeId, color, number, null);
    }

    public CardType type() {
        return CardTypes.get(typeId);
    }

    public boolean isHidden() {
        return HandMask.HIDDEN_TYPE.equals(typeId);
    }

    public boolean isWild() {
        return color == CardColor.WILD;
    }

    public boolean isNumber() {
        return type().numbered;
    }

    public String symbolKey() {
        return type().numbered ? "n" + number : type().matchKey;
    }

    public boolean sharesSymbol(CardFace other) {
        if (isHidden() || other.isHidden()) return false;
        CardType first = type(), second = other.type();
        if (first.numbered && second.numbered) return number == other.number;
        return symbolKey().equals(other.symbolKey()) || first.sharesSymbol(second);
    }

    public MutableComponent getDisplayName() {
        if (isWild()) {
            MutableComponent c = Component.translatable("game.minopp.card.wild_prefix");
            c.append(getFaceName());
            return c;
        }
        MutableComponent c = Component.translatable(color.langKey());
        c.append(" ");
        c.append(getFaceName());
        if (flexColor != null) {
            c.append(" / ");
            c.append(Component.translatable(flexColor.langKey()));
        }
        return c;
    }

    public MutableComponent getFaceName() {
        CardType type = type();
        if (type.numbered) return Component.literal(String.valueOf(number));
        return Component.translatable("game.minopp.card.type." + typeId);
    }

    public String shortLabel() {
        CardType type = type();
        if (type.numbered) return String.valueOf(number);
        return type.shortLabel;
    }

    public GameData toTag() {
        GameData tag = new GameData();
        tag.putString("t", typeId);
        tag.putString("c", color.id());
        if (number != -1) tag.putInt("n", number);
        if (flexColor != null) tag.putString("f", flexColor.id());
        return tag;
    }

    public static CardFace fromTag(GameData tag) {
        CardColor color = CardColor.byId(tag.getString("c"));
        return new CardFace(
                tag.getString("t"),
                color == null ? CardColor.WILD : color,
                tag.contains("n") ? tag.getInt("n") : -1,
                CardColor.byId(tag.getString("f")));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CardFace f)) return false;
        return number == f.number && typeId.equals(f.typeId) && color == f.color && flexColor == f.flexColor;
    }

    @Override
    public int hashCode() {
        return hash;
    }

    @Override
    public int compareTo(CardFace o) {
        int c = Integer.compare(color.ordinal(), o.color.ordinal());
        if (c != 0) return c;
        CardType a = type(), b = o.type();
        c = Integer.compare(a.sortOrder, b.sortOrder);
        if (c != 0) return c;
        c = Integer.compare(number, o.number);
        if (c != 0) return c;
        return typeId.compareTo(o.typeId);
    }

    @Override
    public String toString() {
        return color.id() + ":" + typeId + (number >= 0 ? ":" + number : "");
    }
}
