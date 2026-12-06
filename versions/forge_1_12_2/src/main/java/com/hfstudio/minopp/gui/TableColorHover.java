package com.hfstudio.minopp.gui;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class TableColorHover implements IMessage, IMessageHandler<TableColorHover, IMessage> {
    private int container;
    private long view;
    private boolean active;
    private int hovered;

    public TableColorHover() {
    }

    public TableColorHover(int container, long view, boolean active, int hovered) {
        this.container = container;
        this.view = view;
        this.active = active;
        this.hovered = hovered;
    }

    public void toBytes(ByteBuf output) {
        output.writeInt(container).writeLong(view).writeBoolean(active).writeInt(hovered);
    }

    public void fromBytes(ByteBuf input) {
        container = input.readInt();
        view = input.readLong();
        active = input.readBoolean();
        hovered = input.readInt();
    }

    public IMessage onMessage(TableColorHover message, MessageContext context) {
        EntityPlayerMP player = context.getServerHandler().player;
        player.getServerWorld().addScheduledTask(() -> {
            if (player.openContainer instanceof TableMenu menu && menu.windowId == message.container)
                menu.hoverColor(message.active, message.hovered, message.view, player);
        });
        return null;
    }
}
