package com.hfstudio.minopp.gui;

import java.util.UUID;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public record TableDoubt(int container, long view, UUID target) {
    public static TableDoubt read(FriendlyByteBuf input) {
        return new TableDoubt(input.readVarInt(), input.readLong(), input.readUUID());
    }

    public void write(FriendlyByteBuf output) {
        output.writeVarInt(container);
        output.writeLong(view);
        output.writeUUID(target);
    }

    public void apply(ServerPlayer player) {
        if (player.containerMenu instanceof TableMenu menu && menu.containerId == container)
            menu.doubt(target, view, player);
    }
}
