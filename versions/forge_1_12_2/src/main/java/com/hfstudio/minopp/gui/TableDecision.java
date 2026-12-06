package com.hfstudio.minopp.gui;

import java.util.UUID;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class TableDecision implements IMessage, IMessageHandler<TableDecision, IMessage> {
    private int container;
    private long view;
    private DecisionReply reply;

    public TableDecision() {
    }

    public TableDecision(int container, long view, DecisionReply reply) {
        this.container = container;
        this.view = view;
        this.reply = reply;
    }

    public void toBytes(ByteBuf output) {
        output.writeInt(container).writeLong(view);
        output.writeLong(reply.decision().getMostSignificantBits()).writeLong(reply.decision().getLeastSignificantBits());
        int[] answers = reply.answers();
        output.writeInt(answers.length);
        for (int answer : answers) output.writeInt(answer);
        output.writeBoolean(reply.target() != null);
        if (reply.target() != null)
            output.writeLong(reply.target().getMostSignificantBits()).writeLong(reply.target().getLeastSignificantBits());
    }

    public void fromBytes(ByteBuf input) {
        container = input.readInt();
        view = input.readLong();
        UUID decision = new UUID(input.readLong(), input.readLong());
        int size = input.readInt();
        if (size < 0 || size > (input.readableBytes() - 1) / 4)
            throw new IllegalArgumentException("Invalid decision answer size");
        int[] answers = new int[size];
        for (int i = 0; i < size; i++) answers[i] = input.readInt();
        UUID target = input.readBoolean() ? new UUID(input.readLong(), input.readLong()) : null;
        reply = new DecisionReply(decision, answers, target);
    }

    public IMessage onMessage(TableDecision message, MessageContext context) {
        EntityPlayerMP player = context.getServerHandler().player;
        player.getServerWorld().addScheduledTask(() -> {
            if (player.openContainer instanceof TableMenu menu && menu.windowId == message.container)
                menu.answer(message.reply, message.view, player);
        });
        return null;
    }
}
