package com.hfstudio.minopp.preview;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public class PlatformPreview {
    private PlatformPreview() {
    }

    public static void noon(ServerLevel level) {
        level.setDayTime(6000);
    }

    public static void selectFirst(ServerPlayer player) {
        player.getInventory().selected = 0;
    }
}
