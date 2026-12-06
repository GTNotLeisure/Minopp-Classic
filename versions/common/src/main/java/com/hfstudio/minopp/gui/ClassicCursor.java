package com.hfstudio.minopp.gui;

public interface ClassicCursor {
    void minopp$useClassicCursor();

    void minopp$tickClassicCursor();

    public class Clock {
        private int ticks;

        public void tick() {
            ticks++;
        }

        public void reset() {
            ticks = 0;
        }

        public boolean visible() {
            return ticks / 6 % 2 == 0;
        }
    }

    public record Selection(int left, int top, int right, int bottom, boolean invertText) {
    }
}
