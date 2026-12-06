package com.hfstudio.minopp.gui;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public record TableDebug(int container, long view, String action) {
    public static TableDebug read(FriendlyByteBuf input) {
        return new TableDebug(input.readVarInt(), input.readLong(), input.readUtf(128));
    }

    public void write(FriendlyByteBuf output) {
        output.writeVarInt(container);
        output.writeLong(view);
        output.writeUtf(action, 128);
    }

    public void apply(ServerPlayer player) {
        if (player.containerMenu instanceof TableMenu menu && menu.containerId == container)
            menu.debug(action, view, player);
    }
}
