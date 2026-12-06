package com.hfstudio.minopp.gui.ui;

public class Ring {
    @FunctionalInterface
    public interface Vertex {
        void emit(float x, float y, int color);
    }

    private static final float[] COS = new float[41], SIN = new float[41];

    static {
        for (int i = 0; i <= 40; i++) {
            double angle = i * Math.PI * 2 / 40;
            COS[i] = (float) Math.cos(angle);
            SIN[i] = (float) Math.sin(angle);
        }
    }

    private Ring() {
    }

    public static void draw(Vertex out, float x, float y, float inner, float outer, int color) {
        if ((color >>> 24) == 0) return;
        for (int i = 0; i < 40; i++) {
            out.emit(x + COS[i] * inner, y + SIN[i] * inner, color);
            out.emit(x + COS[i + 1] * inner, y + SIN[i + 1] * inner, color);
            out.emit(x + COS[i + 1] * outer, y + SIN[i + 1] * outer, color);
            out.emit(x + COS[i] * outer, y + SIN[i] * outer, color);
        }
    }
}
