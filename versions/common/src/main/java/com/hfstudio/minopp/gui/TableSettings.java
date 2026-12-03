package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.block.TableEntity;
import com.hfstudio.minopp.data.GameData;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public record TableSettings(BlockPos pos, long revision, CompoundTag config) {

    public static TableSettings read(FriendlyByteBuf input) {
        return new TableSettings(input.readBlockPos(), input.readLong(), input.readNbt());
    }

    public void write(FriendlyByteBuf output) {
        output.writeBlockPos(pos);
        output.writeLong(revision);
        output.writeNbt(config);
    }

    public void apply(ServerPlayer player) {
        if (config == null || !player.level().hasChunkAt(pos)) return;
        if (player.level().getBlockEntity(pos) instanceof TableEntity table && table.inReach(player)
                && table.isHost(player) && table.game() == null && table.revision() == revision) {
            table.configure(new GameData(config));
        }
    }
}
