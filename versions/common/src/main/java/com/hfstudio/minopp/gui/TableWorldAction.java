package com.hfstudio.minopp.gui;

import java.util.UUID;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public record TableWorldAction(HandRequest request) {
    public static TableWorldAction read(FriendlyByteBuf input) {
        long table = input.readLong(), game = input.readLong(), revision = input.readLong();
        HandAction action = input.readEnum(HandAction.class);
        int card = input.readVarInt();
        UUID target = input.readBoolean() ? input.readUUID() : null;
        return new TableWorldAction(new HandRequest(table, game, revision, action, card, target, input.readBoolean(), input.readBoolean()));
    }

    public void write(FriendlyByteBuf output) {
        output.writeLong(request.table());
        output.writeLong(request.game());
        output.writeLong(request.revision());
        output.writeEnum(request.action());
        output.writeVarInt(request.card());
        output.writeBoolean(request.target() != null);
        if (request.target() != null) output.writeUUID(request.target());
        output.writeBoolean(request.shout());
        output.writeBoolean(request.flex());
    }

    public void apply(ServerPlayer player) {
        WorldHandActions.apply(player, request);
    }
}
