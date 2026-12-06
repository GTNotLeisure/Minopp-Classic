package com.hfstudio.minopp.render;

import java.util.UUID;

import com.hfstudio.minopp.data.GameData;
import com.hfstudio.minopp.game.TurnTransition;

public class TableTurnData {
    private TableTurnData() {
    }

    public static GameData write(TableTurn turn) {
        GameData tag = new GameData();
        if (turn.player() == null) return tag;
        tag.putString("player", turn.player().toString());
        tag.putString("name", turn.name());
        tag.putInt("serial", turn.serial());
        tag.putInt("seat", turn.seat());
        tag.putInt("color", turn.color());
        tag.putBoolean("ready", turn.ready());
        tag.putBoolean("transitioning", turn.transitioning());
        tag.putBoolean("paused", turn.paused());
        if (turn.transition() != null) {
            TurnTransition motion = turn.transition();
            GameData transition = new GameData();
            transition.putInt("from", motion.fromSeat());
            transition.putInt("to", motion.toSeat());
            transition.putBoolean("reverse", motion.antiClockwise());
            transition.putInt("remaining", motion.remainingTicks());
            tag.put("motion", transition);
        }
        return tag;
    }

    public static TableTurn read(GameData tag) {
        if (!tag.contains("player")) return TableTurn.EMPTY;
        GameData motion = tag.compound("motion");
        return new TableTurn(tag.getInt("serial"), UUID.fromString(tag.getString("player")), tag.getString("name"),
                tag.getInt("seat"), tag.getInt("color"), tag.getBoolean("ready"), tag.getBoolean("transitioning"), tag.getBoolean("paused"),
                tag.contains("motion") ? new TurnTransition(motion.getInt("from"), motion.getInt("to"),
                        motion.getBoolean("reverse"), motion.getInt("remaining")) : null);
    }
}
