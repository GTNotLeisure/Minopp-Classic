package com.hfstudio.minopp.render;

public abstract class TableAnimation {
    protected final long start;
    protected final int duration;

    protected TableAnimation(long start, int duration) {
        this.start = start;
        this.duration = duration;
    }

    public boolean expired(long now) {
        return now - start >= duration;
    }

    public boolean started(long now) {
        return now >= start;
    }

    protected float progress(long now) {
        return Math.min(1, (now - start) / (float) duration);
    }

    public boolean obscuresBalloon() {
        return true;
    }

    public abstract void draw(EffectFrame frame, EffectScene.Builder scene);
}
