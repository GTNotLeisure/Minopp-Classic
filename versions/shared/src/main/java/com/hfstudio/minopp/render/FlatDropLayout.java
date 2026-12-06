package com.hfstudio.minopp.render;

import java.util.Random;

public class FlatDropLayout {
    private static final float LAYER_STEP = .0421875f;
    private static final Offset[][] OFFSETS = new Offset[4][];
    private static final Offset[] FAST = new Offset[5];

    static {
        float[] x = new float[4], y = new float[4];
        Random random = new Random(187);
        for (int copy = 1; copy < x.length; copy++) {
            x[copy] = x[copy - 1] + (random.nextFloat() * 2 - 1) * .3f;
            y[copy] = y[copy - 1] + (random.nextFloat() * 2 - 1) * .3f;
            // Consume the unused Z sample to preserve the next copy's X/Y sequence.
            random.nextFloat();
        }
        for (int copies = 1; copies <= OFFSETS.length; copies++) {
            Offset[] offsets = new Offset[copies];
            for (int copy = 0; copy < copies; copy++)
                offsets[copy] = new Offset(x[copy], y[copy], LAYER_STEP * (copy - (copies - 1) * .5f));
            OFFSETS[copies - 1] = offsets;
        }
        FAST[0] = new Offset(0, 0, 0);
        random.setSeed(187);
        for (int copy = 1; copy < FAST.length; copy++)
            FAST[copy] = new Offset((random.nextFloat() * 2 - 1) * .3f * .5f,
                    (random.nextFloat() * 2 - 1) * .3f * .5f, (random.nextFloat() * 2 - 1) * .3f * .5f);
    }

    private FlatDropLayout() {
    }

    public static int copies(int count) {
        if (count < 2) return 1;
        if (count < 16) return 2;
        return count < 32 ? 3 : 4;
    }

    public static Offset offset(int copies, int copy) {
        return OFFSETS[copies - 1][copy];
    }

    public static int fastCopies(int count) {
        if (count > 40) return 5;
        if (count > 20) return 4;
        if (count > 5) return 3;
        return count > 1 ? 2 : 1;
    }

    public static Offset fastOffset(int copy) {
        return FAST[copy];
    }

    public record Offset(float x, float y, float z) {
    }
}
