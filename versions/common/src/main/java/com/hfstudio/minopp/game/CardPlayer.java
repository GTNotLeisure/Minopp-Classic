package com.hfstudio.minopp.game;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.hfstudio.minopp.data.GameData;
import com.hfstudio.minopp.data.GameList;
import com.hfstudio.minopp.util.NbtUtil;

import net.minecraft.world.entity.player.Player;

public class CardPlayer {

    public UUID uuid;
    public String name;

    public List<Card> hand = new ArrayList<>();

    public boolean hasShoutedMino = false;

    public int seat = -1;
    public boolean eliminated = false;
    public boolean bot;
    /**
     * Client snapshot deadline for viewing this hand; zero hides it and Long.MAX_VALUE permits an untimed view.
     */
    public long handVisibleUntil;
    public boolean powerOn = true;
    public int team = -1;
    /**
     * Show 'Em No Mercy coin: which side was declared, whether it is spent, locked in, or armed to double a draw.
     */
    public boolean coinNoMercy, coinUsed, coinLocked, coinArmed;
    public int coinUseSeq;

    public CardPlayer(Player mcPlayer) {
        this.uuid = mcPlayer.getUUID();
        this.name = mcPlayer.getName().getString();
    }

    public CardPlayer(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name;
    }

    public CardPlayer(GameData tag) {
        this.uuid = NbtUtil.getUUID(tag, "uuid");
        this.name = tag.getString("name");
        this.hand = new ArrayList<>();
        GameList handTag = tag.list("hand", 10);
        for (int i = 0; i < handTag.size(); i++) hand.add(Card.fromTag(handTag.compound(i)));
        this.hasShoutedMino = tag.getBoolean("hasShoutedMino");
        this.seat = tag.contains("seat") ? tag.getInt("seat") : -1;
        this.eliminated = tag.getBoolean("eliminated");
        this.bot = tag.getBoolean("bot");
        long visibleFor = tag.getLong("handVisibleFor");
        this.handVisibleUntil = visibleFor == Long.MAX_VALUE ? Long.MAX_VALUE
                : visibleFor > 0 ? System.currentTimeMillis() + visibleFor : 0;
        this.powerOn = !tag.contains("powerOn") || tag.getBoolean("powerOn");
        this.team = tag.contains("team") ? tag.getInt("team") : -1;
        this.coinNoMercy = tag.getBoolean("coinNoMercy");
        this.coinUsed = tag.getBoolean("coinUsed");
        this.coinUseSeq = tag.contains("coinUseSeq") ? tag.getInt("coinUseSeq") : coinUsed ? 1 : 0;
        this.coinLocked = tag.getBoolean("coinLocked");
        this.coinArmed = tag.getBoolean("coinArmed");
    }

    public GameData toTag() {
        GameData tag = new GameData();
        NbtUtil.putUUID(tag, "uuid", uuid);
        tag.putString("name", name);
        GameList handTag = new GameList();
        for (Card card : hand) handTag.add(card.toTag());
        tag.put("hand", handTag);
        tag.putBoolean("hasShoutedMino", hasShoutedMino);
        tag.putInt("seat", seat);
        tag.putBoolean("eliminated", eliminated);
        tag.putBoolean("bot", bot);
        tag.putBoolean("powerOn", powerOn);
        tag.putInt("team", team);
        tag.putBoolean("coinNoMercy", coinNoMercy);
        tag.putBoolean("coinUsed", coinUsed);
        tag.putInt("coinUseSeq", coinUseSeq);
        tag.putBoolean("coinLocked", coinLocked);
        tag.putBoolean("coinArmed", coinArmed);
        return tag;
    }

    public CardPlayer seatCopy() {
        CardPlayer p = new CardPlayer(uuid, name);
        p.seat = seat;
        p.team = team;
        p.bot = bot;
        return p;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        return o instanceof CardPlayer that && Objects.equals(uuid, that.uuid);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(uuid);
    }
}
