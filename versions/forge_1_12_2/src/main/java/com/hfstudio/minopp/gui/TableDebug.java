package com.hfstudio.minopp.gui;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class TableDebug implements IMessage, IMessageHandler<TableDebug, IMessage> {
    private int container;
    private long view;
    private String action;

    public TableDebug() {
    }

    public TableDebug(int container, long view, String action) {
        this.container = container;
        this.view = view;
        this.action = action;
    }

    public void toBytes(ByteBuf output) {
        output.writeInt(container).writeLong(view);
        ByteBufUtils.writeUTF8String(output, action);
    }

    public void fromBytes(ByteBuf input) {
        container = input.readInt();
        view = input.readLong();
        action = ByteBufUtils.readUTF8String(input);
    }

    public IMessage onMessage(TableDebug message, MessageContext context) {
        EntityPlayerMP player = context.getServerHandler().player;
        player.getServerWorld().addScheduledTask(() -> {
            if (player.openContainer instanceof TableMenu menu && menu.windowId == message.container)
                menu.debug(message.action, message.view, player);
        });
        return null;
    }
}
