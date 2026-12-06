package com.hfstudio.minopp.gui;

import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class BotEditorOpen implements IMessage, IMessageHandler<BotEditorOpen, IMessage> {
    private int entity;
    private NBTTagCompound config;

    public BotEditorOpen() {
    }

    public BotEditorOpen(int entity, NBTTagCompound config) {
        this.entity = entity;
        this.config = config;
    }

    @Override
    public void toBytes(ByteBuf output) {
        output.writeInt(entity);
        ByteBufUtils.writeTag(output, config);
    }

    @Override
    public void fromBytes(ByteBuf input) {
        entity = input.readInt();
        config = ByteBufUtils.readTag(input);
    }

    @Override
    public IMessage onMessage(BotEditorOpen message, MessageContext context) {
        Client.receive(message);
        return null;
    }

    @SideOnly(Side.CLIENT)
    private static class Client {
        private static void receive(BotEditorOpen message) {
            Minecraft.getMinecraft().addScheduledTask(() -> {
                if (message.config != null) BotEditorScreen.open(message.entity, message.config);
            });
        }
    }
}
