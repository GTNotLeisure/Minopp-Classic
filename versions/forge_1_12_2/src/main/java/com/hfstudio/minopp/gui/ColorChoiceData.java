package com.hfstudio.minopp.gui;

import java.util.Arrays;
import java.util.UUID;

import com.hfstudio.minopp.game.CardColor;
import net.minecraft.nbt.NBTTagCompound;

public class ColorChoiceData {
    private ColorChoiceData() {
    }

    public static NBTTagCompound write(ColorChoice choice, long revision) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setBoolean("active", choice.player() != null);
        tag.setLong("revision", revision);
        if (choice.player() == null) return tag;
        tag.setString("player", choice.player().toString());
        tag.setBoolean("ring", choice.ring());
        tag.setInteger("hovered", choice.hovered());
        tag.setInteger("seat", choice.seat());
        tag.setInteger("seats", choice.seats());
        tag.setIntArray("colors", choice.colors().stream().mapToInt(CardColor::ordinal).toArray());
        return tag;
    }

    public static ColorChoice read(NBTTagCompound tag) {
        if (!tag.getBoolean("active")) return ColorChoice.NONE;
        return new ColorChoice(UUID.fromString(tag.getString("player")), tag.getBoolean("ring"),
                tag.getInteger("hovered"), Arrays.stream(tag.getIntArray("colors"))
                .mapToObj(index -> CardColor.values()[index]).toList(), tag.getInteger("seat"), tag.getInteger("seats"));
    }
}
