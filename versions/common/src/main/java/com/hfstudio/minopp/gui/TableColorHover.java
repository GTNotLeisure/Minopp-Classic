package com.hfstudio.minopp.gui;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public record TableColorHover(int container, long view, boolean active, int hovered) {
    public static TableColorHover read(FriendlyByteBuf input) {
        return new TableColorHover(input.readVarInt(), input.readLong(), input.readBoolean(), input.readVarInt());
    }

    public void write(FriendlyByteBuf output) {
        output.writeVarInt(container);
        output.writeLong(view);
        output.writeBoolean(active);
        output.writeVarInt(hovered);
    }

    public void apply(ServerPlayer player) {
        if (player.containerMenu instanceof TableMenu menu && menu.containerId == container)
            menu.hoverColor(active, hovered, view, player);
    }
}
