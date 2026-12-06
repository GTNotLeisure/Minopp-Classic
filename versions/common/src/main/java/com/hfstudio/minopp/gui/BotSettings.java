package com.hfstudio.minopp.gui;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public record BotSettings(int container, long view, CompoundTag config, boolean remove) {
    public static BotSettings read(FriendlyByteBuf input) {
        return new BotSettings(input.readVarInt(), input.readLong(), input.readNbt(), input.readBoolean());
    }

    public void write(FriendlyByteBuf output) {
        output.writeVarInt(container);
        output.writeLong(view);
        output.writeNbt(config);
        output.writeBoolean(remove);
    }

    public void apply(ServerPlayer player) {
        if (config == null || player.containerMenu.containerId != container) return;
        if (player.containerMenu instanceof BotMenu menu) menu.configure(player, view, config, remove);
        else if (player.containerMenu instanceof TableMenu menu) menu.configureBot(player, view, config, remove);
    }
}
