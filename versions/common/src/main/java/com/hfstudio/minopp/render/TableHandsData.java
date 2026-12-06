package com.hfstudio.minopp.render;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.hfstudio.minopp.data.GameData;
import com.hfstudio.minopp.data.GameList;
import com.hfstudio.minopp.game.CardFace;
import com.hfstudio.minopp.render.TableHands.Hand;

public class TableHandsData {
    private TableHandsData() {
    }

    public static GameData write(TableHands hands) {
        GameData tag = new GameData();
        tag.putInt("seats", hands.seats());
        tag.putInt("move", hands.move());
        tag.putInt("kind", hands.kind());
        tag.putBoolean("reverse", hands.reverse());
        if (hands.from() != null) tag.putString("from", hands.from().toString());
        if (hands.to() != null) tag.putString("to", hands.to().toString());
        GameList players = new GameList();
        for (Hand hand : hands.players()) {
            GameData player = new GameData();
            player.putString("player", hand.player().toString());
            player.putInt("seat", hand.seat());
            player.putInt("count", hand.count());
            player.putBoolean("active", hand.active());
            GameList backs = new GameList();
            for (CardFace face : hand.backs()) backs.add(face.toTag());
            player.put("backs", backs);
            players.add(player);
        }
        tag.put("players", players);
        return tag;
    }

    public static TableHands read(GameData tag) {
        List<Hand> result = new ArrayList<>();
        GameList players = tag.list("players", 10);
        for (int i = 0; i < players.size(); i++) {
            GameData player = players.compound(i);
            List<CardFace> faces = new ArrayList<>();
            GameList backs = player.list("backs", 10);
            for (int j = 0; j < backs.size(); j++) faces.add(CardFace.fromTag(backs.compound(j)));
            result.add(new Hand(UUID.fromString(player.getString("player")), player.getInt("seat"),
                    player.getInt("count"), player.getBoolean("active"), faces));
        }
        return new TableHands(tag.getInt("seats"), tag.getInt("move"), tag.getInt("kind"), tag.getBoolean("reverse"),
                tag.contains("from") ? UUID.fromString(tag.getString("from")) : null,
                tag.contains("to") ? UUID.fromString(tag.getString("to")) : null, result);
    }
}
