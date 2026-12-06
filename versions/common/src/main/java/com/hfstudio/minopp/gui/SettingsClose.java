package com.hfstudio.minopp.gui;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public record SettingsClose(int container, long session) {
    public static SettingsClose read(FriendlyByteBuf input) {
        return new SettingsClose(input.readVarInt(), input.readLong());
    }

    public void write(FriendlyByteBuf output) {
        output.writeVarInt(container);
        output.writeLong(session);
    }

    public void apply(ServerPlayer player) {
        if (player.containerMenu instanceof TableMenu menu && menu.containerId == container)
            menu.closeSettings(player, session);
    }
}
