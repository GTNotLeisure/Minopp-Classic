package com.hfstudio.minopp.game;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class TableAttendance {

    private static final long IDLE_TICKS = 5 * 60 * 20;
    private final Set<UUID> covered = new HashSet<>();
    private UUID waitingFor;
    private long due;

    public static long idleDeadline(long previous, long now, boolean unattended) {
        if (!unattended) return 0;
        return previous == 0 ? now + IDLE_TICKS : previous;
    }

    public void present(UUID player) {
        covered.remove(player);
        if (player.equals(waitingFor)) waitingFor = null;
    }

    public boolean ready(UUID player, long tick) {
        if (!player.equals(waitingFor)) {
            waitingFor = player;
            due = tick + (covered.contains(player) ? 2 : 15) * 20;
        }
        if (tick < due) return false;
        waitingFor = null;
        return true;
    }

    public boolean startCovering(UUID player) {
        return covered.add(player);
    }

    public void endRound() {
        waitingFor = null;
        covered.clear();
    }
}
