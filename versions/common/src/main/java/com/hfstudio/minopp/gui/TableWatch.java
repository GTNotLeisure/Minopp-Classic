package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.block.TableEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public record TableWatch(BlockPos pos) {
    public static TableWatch read(FriendlyByteBuf input) {
        return new TableWatch(input.readBlockPos());
    }

    public void write(FriendlyByteBuf output) {
        output.writeBlockPos(pos);
    }

    public void apply(ServerPlayer player) {
        if (player.level().hasChunkAt(pos) && player.level().getBlockEntity(pos) instanceof TableEntity table)
            table.watch(player);
    }
}
