package com.hfstudio.minopp.preview;

public class PreviewTabs {
    private final boolean automatic;
    private long switched;

    public PreviewTabs(boolean automatic, long now) {
        this.automatic = automatic;
        switched = now;
    }

    public int advance(int current, int count, long now) {
        if (automatic && now - switched > 6000) {
            switched = now;
            return (current + 1) % count;
        }
        return current;
    }
}
