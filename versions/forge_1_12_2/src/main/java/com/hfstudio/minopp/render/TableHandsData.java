package com.hfstudio.minopp.render;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.hfstudio.minopp.game.CardFace;
import com.hfstudio.minopp.render.TableHands.Hand;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

public class TableHandsData {
    private TableHandsData() {
    }

    public static NBTTagCompound write(TableHands hands) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("seats", hands.seats());
        tag.setInteger("move", hands.move());
        tag.setInteger("kind", hands.kind());
        tag.setBoolean("reverse", hands.reverse());
        if (hands.from() != null) tag.setString("from", hands.from().toString());
        if (hands.to() != null) tag.setString("to", hands.to().toString());
        NBTTagList players = new NBTTagList();
        for (Hand hand : hands.players()) {
            NBTTagCompound player = new NBTTagCompound();
            player.setString("player", hand.player().toString());
            player.setInteger("seat", hand.seat());
            player.setInteger("count", hand.count());
            player.setBoolean("active", hand.active());
            NBTTagList backs = new NBTTagList();
            for (CardFace face : hand.backs()) backs.appendTag(face.toTag());
            player.setTag("backs", backs);
            players.appendTag(player);
        }
        tag.setTag("players", players);
        return tag;
    }

    public static TableHands read(NBTTagCompound tag) {
        List<Hand> result = new ArrayList<>();
        NBTTagList players = tag.getTagList("players", 10);
        for (int i = 0; i < players.tagCount(); i++) {
            NBTTagCompound player = players.getCompoundTagAt(i);
            List<CardFace> faces = new ArrayList<>();
            NBTTagList backs = player.getTagList("backs", 10);
            for (int j = 0; j < backs.tagCount(); j++) faces.add(CardFace.fromTag(backs.getCompoundTagAt(j)));
            result.add(new Hand(UUID.fromString(player.getString("player")), player.getInteger("seat"),
                    player.getInteger("count"), player.getBoolean("active"), faces));
        }
        return new TableHands(tag.getInteger("seats"), tag.getInteger("move"), tag.getInteger("kind"), tag.getBoolean("reverse"),
                tag.hasKey("from") ? UUID.fromString(tag.getString("from")) : null,
                tag.hasKey("to") ? UUID.fromString(tag.getString("to")) : null, result);
    }
}
