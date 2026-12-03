package com.hfstudio.minopp.platform;

import com.hfstudio.minopp.data.GameData;
import com.hfstudio.minopp.game.TurnTransition;

public class TurnTransitionNbt {

    private TurnTransitionNbt() {
    }

    public static GameData write(TurnTransition transition) {
        GameData tag = new GameData();
        tag.putInt("fromSeat", transition.fromSeat());
        tag.putInt("toSeat", transition.toSeat());
        tag.putBoolean("antiClockwise", transition.antiClockwise());
        tag.putInt("remainingTicks", transition.remainingTicks());
        return tag;
    }

    public static TurnTransition read(GameData tag) {
        return new TurnTransition(
                tag.getInt("fromSeat"),
                tag.getInt("toSeat"),
                tag.getBoolean("antiClockwise"),
                tag.getInt("remainingTicks"));
    }
}
