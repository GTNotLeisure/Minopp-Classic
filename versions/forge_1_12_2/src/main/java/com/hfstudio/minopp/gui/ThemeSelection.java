package com.hfstudio.minopp.gui;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.hfstudio.minopp.Mino;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class ThemeSelection implements IMessage, IMessageHandler<ThemeSelection, IMessage> {
    private String theme;

    public ThemeSelection() {
    }

    public ThemeSelection(String theme) {
        this.theme = theme;
    }

    public void toBytes(ByteBuf output) {
        ByteBufUtils.writeUTF8String(output, theme);
    }

    public void fromBytes(ByteBuf input) {
        theme = ByteBufUtils.readUTF8String(input);
    }

    public IMessage onMessage(ThemeSelection message, MessageContext context) {
        EntityPlayerMP player = context.getServerHandler().player;
        player.getServerWorld().addScheduledTask(() -> message.apply(player));
        return null;
    }

    public void apply(EntityPlayerMP player) {
        if (!ThemeSession.valid(theme)) return;
        var stored = player.getEntityData();
        long now = System.currentTimeMillis();
        if (now - stored.getLong("minoppThemeChanged") < 1000) return;
        stored.setString("minoppTheme", theme);
        stored.setLong("minoppThemeChanged", now);
        var online = player.getServer().getPlayerList().getPlayers();
        Map<UUID, String> current = new HashMap<>();
        for (EntityPlayerMP other : online) {
            String id = other.getEntityData().getString("minoppTheme");
            if (ThemeSession.valid(id)) current.put(other.getUniqueID(), id);
        }
        Mino.NETWORK.sendTo(new ThemeSnapshot(true, current), player);
        ThemeSnapshot change = new ThemeSnapshot(false, Map.of(player.getUniqueID(), theme));
        for (EntityPlayerMP other : online) if (other != player) Mino.NETWORK.sendTo(change, other);
    }
}
