package com.hfstudio.minopp.gui;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public record TableSelection(int container, long view, int[] cards, boolean control, boolean flex) {
    public static TableSelection read(FriendlyByteBuf input) {
        return new TableSelection(input.readVarInt(), input.readLong(), input.readVarIntArray(), input.readBoolean(), input.readBoolean());
    }

    public void write(FriendlyByteBuf output) {
        output.writeVarInt(container);
        output.writeLong(view);
        output.writeVarIntArray(cards);
        output.writeBoolean(control);
        output.writeBoolean(flex);
    }

    public void apply(ServerPlayer player) {
        if (player.containerMenu instanceof TableMenu menu && menu.containerId == container)
            menu.select(cards, view, control, flex, player);
    }
}
