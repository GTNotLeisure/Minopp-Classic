package com.hfstudio.minopp.game;

public record TurnTransition(int fromSeat, int toSeat, boolean antiClockwise, int remainingTicks) {

    public static final int DURATION_TICKS = 18;

    public TurnTransition {
        remainingTicks = Math.max(0, Math.min(DURATION_TICKS, remainingTicks));
    }

    public TurnTransition advance() {
        return new TurnTransition(fromSeat, toSeat, antiClockwise, remainingTicks - 1);
    }

    public float progress(float elapsedTicks) {
        return Math.max(0, Math.min(1, (DURATION_TICKS - remainingTicks + elapsedTicks) / DURATION_TICKS));
    }
}
