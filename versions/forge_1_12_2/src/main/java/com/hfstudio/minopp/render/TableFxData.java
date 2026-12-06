package com.hfstudio.minopp.render;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import com.hfstudio.minopp.game.CardColor;
import com.hfstudio.minopp.game.CardFace;
import com.hfstudio.minopp.render.TableFxView.Player;

public class TableFxData {
    private TableFxData() {
    }

    public static NBTTagCompound write(TableFxView view) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("top", view.topUid());
        if (view.alternate() != null) tag.setTag("alternate", view.alternate().toTag());
        tag.setInteger("draw", view.pendingDraw());
        tag.setInteger("victim", view.victimSeat());
        tag.setIntArray("skipped", view.skipped().stream().mapToInt(Integer::intValue).toArray());
        tag.setInteger("sign", view.signNumber());
        NBTTagList colors = new NBTTagList();
        for (CardColor color : view.colors()) {
            NBTTagCompound item = new NBTTagCompound();
            item.setString("color", color.id());
            colors.appendTag(item);
        }
        tag.setTag("colors", colors);
        if (view.balloonHolder() != null) tag.setString("balloon", view.balloonHolder().toString());
        tag.setInteger("balloonSeat", view.balloonSeat());
        tag.setInteger("fuse", view.balloonFuse());
        tag.setInteger("shout", view.shoutSequence());
        tag.setInteger("shoutSeat", view.shoutSeat());
        NBTTagList players = new NBTTagList();
        for (Player player : view.players()) {
            NBTTagCompound item = new NBTTagCompound();
            item.setString("id", player.id().toString());
            item.setInteger("seat", player.seat());
            item.setBoolean("shouted", player.shouted());
            item.setBoolean("coinUsed", player.coinUsed());
            item.setInteger("coinSequence", player.coinSequence());
            item.setBoolean("noMercy", player.noMercy());
            players.appendTag(item);
        }
        tag.setTag("players", players);
        return tag;
    }

    public static TableFxView read(NBTTagCompound tag) {
        if (!tag.hasKey("top")) return TableFxView.EMPTY;
        List<Integer> skipped = new ArrayList<>();
        for (int seat : tag.getIntArray("skipped")) skipped.add(seat);
        List<CardColor> colors = new ArrayList<>();
        NBTTagList colorTags = tag.getTagList("colors", 10);
        for (int i = 0; i < colorTags.tagCount(); i++)
            colors.add(CardColor.byId(colorTags.getCompoundTagAt(i).getString("color")));
        List<Player> players = new ArrayList<>();
        NBTTagList playerTags = tag.getTagList("players", 10);
        for (int i = 0; i < playerTags.tagCount(); i++) {
            NBTTagCompound item = playerTags.getCompoundTagAt(i);
            players.add(new Player(UUID.fromString(item.getString("id")), item.getInteger("seat"), item.getBoolean("shouted"),
                    item.getBoolean("coinUsed"), item.getInteger("coinSequence"), item.getBoolean("noMercy")));
        }
        return new TableFxView(tag.getInteger("top"), tag.hasKey("alternate") ? CardFace.fromTag(tag.getCompoundTag("alternate")) : null,
                tag.getInteger("draw"), tag.getInteger("victim"), skipped, tag.getInteger("sign"), colors,
                tag.hasKey("balloon") ? UUID.fromString(tag.getString("balloon")) : null,
                tag.getInteger("balloonSeat"), tag.getInteger("fuse"), tag.getInteger("shout"), tag.getInteger("shoutSeat"), players);
    }
}
