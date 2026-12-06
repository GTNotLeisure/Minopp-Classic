package com.hfstudio.minopp.gui;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class TableSelection implements IMessage, IMessageHandler<TableSelection, IMessage> {
    private int window;
    private long view;
    private int[] cards;
    private boolean control;
    private boolean flex;

    public TableSelection() {
    }

    public TableSelection(int window, long view, int[] cards, boolean control, boolean flex) {
        this.window = window;
        this.view = view;
        this.cards = cards;
        this.control = control;
        this.flex = flex;
    }

    public void toBytes(ByteBuf output) {
        output.writeInt(window).writeLong(view).writeBoolean(control).writeBoolean(flex);
        ByteBufUtils.writeVarInt(output, cards.length, 5);
        for (int card : cards) output.writeInt(card);
    }

    public void fromBytes(ByteBuf input) {
        window = input.readInt();
        view = input.readLong();
        control = input.readBoolean();
        flex = input.readBoolean();
        int count = ByteBufUtils.readVarInt(input, 5);
        if (count < 0 || count > input.readableBytes() / Integer.BYTES)
            throw new IllegalArgumentException("Invalid card selection length");
        cards = new int[count];
        for (int i = 0; i < count; i++) cards[i] = input.readInt();
    }

    public IMessage onMessage(TableSelection message, MessageContext context) {
        EntityPlayerMP player = context.getServerHandler().player;
        player.getServerWorld().addScheduledTask(() -> {
            if (player.openContainer instanceof TableMenu menu && menu.windowId == message.window)
                menu.select(message.cards, message.view, message.control, message.flex, player);
        });
        return null;
    }
}
