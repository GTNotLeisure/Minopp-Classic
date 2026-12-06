package com.hfstudio.minopp.preview;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public class PlatformPreview {
    private PlatformPreview() {
    }

    public static void noon(ServerLevel level) {
        level.dimensionType().defaultClock().ifPresent(clock -> level.clockManager().setTotalTicks(clock, 6000));
    }

    public static void selectFirst(ServerPlayer player) {
        player.getInventory().setSelectedSlot(0);
    }
}
