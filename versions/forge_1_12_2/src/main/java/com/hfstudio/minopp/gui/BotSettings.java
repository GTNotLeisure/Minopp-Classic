package com.hfstudio.minopp.gui;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class BotSettings implements IMessage, IMessageHandler<BotSettings, IMessage> {
    private int container;
    private long view;
    private NBTTagCompound config;
    private boolean remove;

    public BotSettings() {
    }

    public BotSettings(int container, long view, NBTTagCompound config, boolean remove) {
        this.container = container;
        this.view = view;
        this.config = config;
        this.remove = remove;
    }

    @Override
    public void toBytes(ByteBuf out) {
        out.writeInt(container).writeLong(view);
        ByteBufUtils.writeTag(out, config);
        out.writeBoolean(remove);
    }

    @Override
    public void fromBytes(ByteBuf in) {
        container = in.readInt();
        view = in.readLong();
        config = ByteBufUtils.readTag(in);
        remove = in.readBoolean();
    }

    @Override
    public IMessage onMessage(BotSettings settings, MessageContext context) {
        EntityPlayerMP player = context.getServerHandler().player;
        player.getServerWorld().addScheduledTask(() -> {
            if (settings.config == null || player.openContainer.windowId != settings.container) return;
            if (player.openContainer instanceof BotMenu menu)
                menu.configure(player, settings.view, settings.config, settings.remove);
            else if (player.openContainer instanceof TableMenu menu)
                menu.configureBot(player, settings.view, settings.config, settings.remove);
        });
        return null;
    }
}
