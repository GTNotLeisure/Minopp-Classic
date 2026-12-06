package com.hfstudio.minopp.gui;

public record ClipBounds(int left, int top, int right, int bottom) {

    public static ClipBounds transform(int left, int top, int right, int bottom,
                                       float xx, float xy, float yx, float yy, float tx, float ty) {
        return transform((float) left, top, right, bottom, xx, xy, yx, yy, tx, ty);
    }

    public static ClipBounds transform(float left, float top, float right, float bottom,
                                       float xx, float xy, float yx, float yy, float tx, float ty) {
        float x1 = xx * left + xy * top + tx;
        float x2 = xx * right + xy * top + tx;
        float x3 = xx * left + xy * bottom + tx;
        float x4 = xx * right + xy * bottom + tx;
        float y1 = yx * left + yy * top + ty;
        float y2 = yx * right + yy * top + ty;
        float y3 = yx * left + yy * bottom + ty;
        float y4 = yx * right + yy * bottom + ty;
        return new ClipBounds(
                (int) Math.floor(Math.min(Math.min(x1, x2), Math.min(x3, x4))),
                (int) Math.floor(Math.min(Math.min(y1, y2), Math.min(y3, y4))),
                (int) Math.ceil(Math.max(Math.max(x1, x2), Math.max(x3, x4))),
                (int) Math.ceil(Math.max(Math.max(y1, y2), Math.max(y3, y4))));
    }
}
