package com.hfstudio.minopp.gui;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public record TableDecision(int container, long view, DecisionReply reply) {
    public static TableDecision read(FriendlyByteBuf input) {
        int container = input.readVarInt();
        long view = input.readLong();
        var decision = input.readUUID();
        int[] answers = input.readVarIntArray();
        var target = input.readBoolean() ? input.readUUID() : null;
        return new TableDecision(container, view, new DecisionReply(decision, answers, target));
    }

    public void write(FriendlyByteBuf output) {
        output.writeVarInt(container);
        output.writeLong(view);
        output.writeUUID(reply.decision());
        output.writeVarIntArray(reply.answers());
        output.writeBoolean(reply.target() != null);
        if (reply.target() != null) output.writeUUID(reply.target());
    }

    public void apply(ServerPlayer player) {
        if (player.containerMenu instanceof TableMenu menu && menu.containerId == container)
            menu.answer(reply, view, player);
    }
}
