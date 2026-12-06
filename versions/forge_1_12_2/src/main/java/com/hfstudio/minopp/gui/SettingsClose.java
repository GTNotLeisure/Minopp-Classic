package com.hfstudio.minopp.gui;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class SettingsClose implements IMessage, IMessageHandler<SettingsClose, IMessage> {
    private int container;
    private long session;

    public SettingsClose() {
    }

    public SettingsClose(int container, long session) {
        this.container = container;
        this.session = session;
    }

    @Override
    public void toBytes(ByteBuf output) {
        output.writeInt(container).writeLong(session);
    }

    @Override
    public void fromBytes(ByteBuf input) {
        container = input.readInt();
        session = input.readLong();
    }

    @Override
    public IMessage onMessage(SettingsClose request, MessageContext context) {
        EntityPlayerMP player = context.getServerHandler().player;
        player.getServerWorld().addScheduledTask(() -> {
            if (player.openContainer instanceof TableMenu menu && menu.windowId == request.container)
                menu.closeSettings(player, request.session);
        });
        return null;
    }
}
