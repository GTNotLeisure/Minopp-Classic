package com.hfstudio.minopp.block;

import java.util.function.IntPredicate;

public class SeatPlacement {
    private SeatPlacement() {
    }

    public static int choose(double dx, double dz, int capacity, IntPredicate available) {
        double angle = Math.atan2(dx, -dz);
        if (angle < 0) angle += Math.PI * 2;
        int preferred = (int) Math.round(angle / (Math.PI * 2 / capacity)) % capacity;
        for (int step = 0; step < capacity; step++) {
            int distance = (step + 1) / 2;
            int offset = step % 2 == 1 ? distance : -distance;
            int index = Math.floorMod(preferred + offset, capacity);
            if (available.test(index)) return index;
        }
        return -1;
    }
}
