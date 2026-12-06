package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.gui.SettingsEdit.Kind;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public record TableSettings(BlockPos pos, long session, SettingsEdit edit, CompoundTag config) {

    public TableSettings(BlockPos pos, long session, CompoundTag config) {
        this(pos, session, SettingsEdit.APPLY, config);
    }

    public static TableSettings read(FriendlyByteBuf input) {
        return new TableSettings(input.readBlockPos(), input.readLong(),
                new SettingsEdit(input.readEnum(Kind.class), input.readUtf(), input.readVarInt()), input.readNbt());
    }

    public void write(FriendlyByteBuf output) {
        output.writeBlockPos(pos);
        output.writeLong(session);
        output.writeEnum(edit.kind());
        output.writeUtf(edit.key());
        output.writeVarInt(edit.value());
        output.writeNbt(config);
    }

    public void apply(ServerPlayer player) {
        if (player.containerMenu instanceof TableMenu menu)
            menu.applySettings(player, pos, session, edit, config);
    }
}
