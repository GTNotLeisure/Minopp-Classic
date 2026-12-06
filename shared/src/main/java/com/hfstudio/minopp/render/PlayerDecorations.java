package com.hfstudio.minopp.render;

public class PlayerDecorations {
    public static final double BALLOON_HEAD_GAP = 1.2;
    public static final double BALLOON_TURN_HEAD_GAP = 2.2 - 5.0 / 16;

    private PlayerDecorations() {
    }

    public static double balloonHeadGap(boolean currentTurn) {
        return currentTurn ? BALLOON_TURN_HEAD_GAP : BALLOON_HEAD_GAP;
    }
}
