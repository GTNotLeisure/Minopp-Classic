package com.hfstudio.minopp.gui.ui;

public class RoundedRect {
    private static final int[][] INSETS = new int[65][];

    private RoundedRect() {
    }

    @FunctionalInterface
    public interface Vertex {
        void emit(int x, int y, int color);
    }

    public static void draw(Vertex out, int x, int y, int right, int bottom, int radius, int topColor, int bottomColor) {
        if (right <= x || bottom <= y) return;
        int r = Math.max(0, Math.min(radius, Math.min(right - x, bottom - y) / 2));
        if (r == 0) {
            quad(out, x, y, right, bottom, topColor, bottomColor);
            return;
        }
        int[] insets = insets(r);
        int height = bottom - y;
        for (int i = 0; i < r; i++) {
            int inset = insets == null ? inset(r, i) : insets[i];
            quad(out, x + inset, y + i, right - inset, y + i + 1,
                    TableStyle.mix(topColor, bottomColor, i / (float) height),
                    TableStyle.mix(topColor, bottomColor, (i + 1f) / height));
            quad(out, x + inset, bottom - i - 1, right - inset, bottom - i,
                    TableStyle.mix(topColor, bottomColor, (height - i - 1f) / height),
                    TableStyle.mix(topColor, bottomColor, (height - i) / (float) height));
        }
        quad(out, x, y + r, right, bottom - r,
                TableStyle.mix(topColor, bottomColor, r / (float) height),
                TableStyle.mix(topColor, bottomColor, (height - r) / (float) height));
    }

    private static int[] insets(int radius) {
        if (radius >= INSETS.length) return null;
        int[] cached = INSETS[radius];
        if (cached != null) return cached;
        cached = new int[radius];
        for (int i = 0; i < radius; i++) cached[i] = inset(radius, i);
        INSETS[radius] = cached;
        return cached;
    }

    private static int inset(int radius, int row) {
        double dy = radius - row - .5;
        return (int) Math.round(radius - Math.sqrt(radius * radius - dy * dy));
    }

    private static void quad(Vertex out, int x, int y, int right, int bottom, int topColor, int bottomColor) {
        if (right <= x || bottom <= y) return;
        out.emit(right, y, topColor);
        out.emit(x, y, topColor);
        out.emit(x, bottom, bottomColor);
        out.emit(right, bottom, bottomColor);
    }
}
