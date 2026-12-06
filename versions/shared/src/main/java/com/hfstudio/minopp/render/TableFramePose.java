package com.hfstudio.minopp.render;

public class TableFramePose {
    private static final float[] X = new float[8];
    private static final float[] Y = new float[8];
    private static final float[] BEFORE_X = new float[8];
    private static final float[] BEFORE_Y = new float[8];

    static {
        for (int rotation = 0; rotation < 8; rotation++) {
            double angle = Math.toRadians(45 * rotation);
            X[rotation] = (float) (-.02 * Math.sin(angle));
            Y[rotation] = (float) (.0025 - .02 * Math.cos(angle));
            BEFORE_X[rotation] = (float) (-.0025 * Math.sin(angle));
            BEFORE_Y[rotation] = (float) (.0025 * Math.cos(angle) - .02);
        }
    }

    private TableFramePose() {
    }

    public static float x(int rotation) {
        return X[rotation & 7];
    }

    public static float y(int rotation) {
        return Y[rotation & 7];
    }

    public static float beforeX(int rotation) {
        return BEFORE_X[rotation & 7];
    }

    public static float beforeY(int rotation) {
        return BEFORE_Y[rotation & 7];
    }
}
