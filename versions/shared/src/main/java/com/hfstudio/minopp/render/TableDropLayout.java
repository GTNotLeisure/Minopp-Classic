package com.hfstudio.minopp.render;

import java.util.Random;

public class TableDropLayout {
    private static final Offset[] OFFSETS = new Offset[5];

    static {
        OFFSETS[0] = new Offset(0, 0, 0);
        Random random = new Random(187);
        for (int copy = 1; copy < OFFSETS.length; copy++)
            OFFSETS[copy] = new Offset((random.nextFloat() * 2 - 1) * .2f,
                    (random.nextFloat() * 2 - 1) * .2f, (random.nextFloat() * 2 - 1) * .2f);
    }

    private TableDropLayout() {
    }

    public static int copies(int count) {
        if (count > 40) return 5;
        if (count > 20) return 4;
        if (count > 5) return 3;
        return count > 1 ? 2 : 1;
    }

    public static Offset offset(int copy) {
        return OFFSETS[copy];
    }

    public record Offset(float x, float y, float z) {
    }
}
