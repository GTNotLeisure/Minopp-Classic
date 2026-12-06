package com.hfstudio.minopp.gui;

import java.util.UUID;

import com.hfstudio.minopp.entity.TableBot;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class BotEditorSave implements IMessage, IMessageHandler<BotEditorSave, IMessage> {
    private UUID bot;
    private NBTTagCompound config;
    private boolean remove;

    public BotEditorSave() {
    }

    public BotEditorSave(UUID bot, NBTTagCompound config, boolean remove) {
        this.bot = bot;
        this.config = config;
        this.remove = remove;
    }

    @Override
    public void toBytes(ByteBuf output) {
        output.writeLong(bot.getMostSignificantBits()).writeLong(bot.getLeastSignificantBits());
        output.writeBoolean(remove);
        if (!remove) ByteBufUtils.writeTag(output, config);
    }

    @Override
    public void fromBytes(ByteBuf input) {
        bot = new UUID(input.readLong(), input.readLong());
        remove = input.readBoolean();
        config = remove ? null : ByteBufUtils.readTag(input);
    }

    @Override
    public IMessage onMessage(BotEditorSave message, MessageContext context) {
        EntityPlayerMP player = context.getServerHandler().player;
        player.getServerWorld().addScheduledTask(() -> {
            if (!message.remove && message.config == null) return;
            var target = player.getServerWorld().getEntityFromUuid(message.bot);
            if (target instanceof TableBot entity) entity.configure(player, message.config, message.remove);
        });
        return null;
    }
}
