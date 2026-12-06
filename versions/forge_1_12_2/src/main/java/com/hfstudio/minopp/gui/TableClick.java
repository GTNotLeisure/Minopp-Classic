package com.hfstudio.minopp.gui;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class TableClick implements IMessage, IMessageHandler<TableClick, IMessage> {
    private int window;
    private int slot;
    private long view;
    private boolean control;
    private int button;

    public TableClick() {
    }

    public TableClick(int window, int slot, long view, boolean control) {
        this(window, slot, view, control, 0);
    }

    public TableClick(int window, int slot, long view, boolean control, int button) {
        this.window = window;
        this.slot = slot;
        this.view = view;
        this.control = control;
        this.button = button;
    }

    public void toBytes(ByteBuf buf) {
        buf.writeInt(window).writeByte(slot).writeLong(view).writeBoolean(control).writeByte(button);
    }

    public void fromBytes(ByteBuf buf) {
        window = buf.readInt();
        slot = buf.readUnsignedByte();
        view = buf.readLong();
        control = buf.readBoolean();
        button = buf.readUnsignedByte();
    }

    public IMessage onMessage(TableClick msg, MessageContext ctx) {
        EntityPlayerMP player = ctx.getServerHandler().player;
        player.getServerWorld().addScheduledTask(() -> {
            if (player.openContainer instanceof TableMenu menu && menu.windowId == msg.window)
                menu.press(msg.slot, msg.view, msg.control, player, msg.button);
        });
        return null;
    }
}
