package com.hfstudio.minopp.gui;

import java.util.UUID;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class TableDoubt implements IMessage, IMessageHandler<TableDoubt, IMessage> {
    private int container;
    private long view;
    private UUID target;

    public TableDoubt() {
    }

    public TableDoubt(int container, long view, UUID target) {
        this.container = container;
        this.view = view;
        this.target = target;
    }

    public void toBytes(ByteBuf output) {
        output.writeInt(container).writeLong(view).writeLong(target.getMostSignificantBits()).writeLong(target.getLeastSignificantBits());
    }

    public void fromBytes(ByteBuf input) {
        container = input.readInt();
        view = input.readLong();
        target = new UUID(input.readLong(), input.readLong());
    }

    public IMessage onMessage(TableDoubt message, MessageContext context) {
        EntityPlayerMP player = context.getServerHandler().player;
        player.getServerWorld().addScheduledTask(() -> {
            if (player.openContainer instanceof TableMenu menu && menu.windowId == message.container)
                menu.doubt(message.target, message.view, player);
        });
        return null;
    }
}
