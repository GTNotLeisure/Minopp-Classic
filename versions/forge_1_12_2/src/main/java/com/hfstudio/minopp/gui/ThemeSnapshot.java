package com.hfstudio.minopp.gui;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class ThemeSnapshot implements IMessage, IMessageHandler<ThemeSnapshot, IMessage> {
    private boolean replace;
    private Map<UUID, String> themes;

    public ThemeSnapshot() {
    }

    public ThemeSnapshot(boolean replace, Map<UUID, String> themes) {
        this.replace = replace;
        this.themes = Map.copyOf(themes);
    }

    public boolean replace() {
        return replace;
    }

    public Map<UUID, String> themes() {
        return themes;
    }

    public void toBytes(ByteBuf output) {
        output.writeBoolean(replace).writeInt(themes.size());
        themes.forEach((owner, theme) -> {
            output.writeLong(owner.getMostSignificantBits()).writeLong(owner.getLeastSignificantBits());
            ByteBufUtils.writeUTF8String(output, theme);
        });
    }

    public void fromBytes(ByteBuf input) {
        replace = input.readBoolean();
        int size = input.readInt();
        if (size < 0 || size > input.readableBytes() / 17)
            throw new IllegalArgumentException("Invalid theme snapshot size");
        Map<UUID, String> received = new HashMap<>();
        for (int i = 0; i < size; i++) {
            UUID owner = new UUID(input.readLong(), input.readLong());
            String theme = ByteBufUtils.readUTF8String(input);
            if (ThemeSession.valid(theme)) received.put(owner, theme);
        }
        themes = Map.copyOf(received);
    }

    public IMessage onMessage(ThemeSnapshot message, MessageContext context) {
        Client.receive(message);
        return null;
    }

    @SideOnly(Side.CLIENT)
    private static class Client {
        private static void receive(ThemeSnapshot message) {
            Minecraft.getMinecraft().addScheduledTask(() -> CardThemes.INSTANCE.apply(message));
        }
    }
}
