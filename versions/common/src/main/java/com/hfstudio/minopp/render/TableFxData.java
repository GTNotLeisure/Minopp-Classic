package com.hfstudio.minopp.render;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.hfstudio.minopp.data.GameData;
import com.hfstudio.minopp.data.GameList;
import com.hfstudio.minopp.game.CardColor;
import com.hfstudio.minopp.game.CardFace;
import com.hfstudio.minopp.render.TableFxView.Player;

public class TableFxData {
    private TableFxData() {
    }

    public static GameData write(TableFxView view) {
        GameData tag = new GameData();
        tag.putInt("top", view.topUid());
        if (view.alternate() != null) tag.put("alternate", view.alternate().toTag());
        tag.putInt("draw", view.pendingDraw());
        tag.putInt("victim", view.victimSeat());
        tag.putIntArray("skipped", view.skipped().stream().mapToInt(Integer::intValue).toArray());
        tag.putInt("sign", view.signNumber());
        GameList colors = new GameList();
        for (CardColor color : view.colors()) {
            GameData item = new GameData();
            item.putString("color", color.id());
            colors.add(item);
        }
        tag.put("colors", colors);
        if (view.balloonHolder() != null) tag.putString("balloon", view.balloonHolder().toString());
        tag.putInt("balloonSeat", view.balloonSeat());
        tag.putInt("fuse", view.balloonFuse());
        tag.putInt("shout", view.shoutSequence());
        tag.putInt("shoutSeat", view.shoutSeat());
        GameList players = new GameList();
        for (Player player : view.players()) {
            GameData item = new GameData();
            item.putString("id", player.id().toString());
            item.putInt("seat", player.seat());
            item.putBoolean("shouted", player.shouted());
            item.putBoolean("coinUsed", player.coinUsed());
            item.putInt("coinSequence", player.coinSequence());
            item.putBoolean("noMercy", player.noMercy());
            players.add(item);
        }
        tag.put("players", players);
        return tag;
    }

    public static TableFxView read(GameData tag) {
        if (!tag.contains("top")) return TableFxView.EMPTY;
        List<Integer> skipped = new ArrayList<>();
        for (int seat : tag.getIntArray("skipped")) skipped.add(seat);
        List<CardColor> colors = new ArrayList<>();
        GameList colorTags = tag.list("colors", 10);
        for (int i = 0; i < colorTags.size(); i++) colors.add(CardColor.byId(colorTags.compound(i).getString("color")));
        List<Player> players = new ArrayList<>();
        GameList playerTags = tag.list("players", 10);
        for (int i = 0; i < playerTags.size(); i++) {
            GameData item = playerTags.compound(i);
            players.add(new Player(UUID.fromString(item.getString("id")), item.getInt("seat"), item.getBoolean("shouted"),
                    item.getBoolean("coinUsed"), item.getInt("coinSequence"), item.getBoolean("noMercy")));
        }
        return new TableFxView(tag.getInt("top"), tag.contains("alternate") ? CardFace.fromTag(tag.compound("alternate")) : null,
                tag.getInt("draw"), tag.getInt("victim"), skipped, tag.getInt("sign"), colors,
                tag.contains("balloon") ? UUID.fromString(tag.getString("balloon")) : null,
                tag.getInt("balloonSeat"), tag.getInt("fuse"), tag.getInt("shout"), tag.getInt("shoutSeat"), players);
    }
}
