package com.hfstudio.minopp.gui;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import com.hfstudio.minopp.gui.SettingsEdit.Kind;

public class ApplySettings implements IMessage, IMessageHandler<ApplySettings, IMessage> {
    private int window;
    private long session;
    private NBTTagCompound config;
    private SettingsEdit edit = SettingsEdit.APPLY;

    public ApplySettings() {
    }

    public ApplySettings(int window, long session, NBTTagCompound config) {
        this(window, session, SettingsEdit.APPLY, config);
    }

    public ApplySettings(int window, long session, SettingsEdit edit, NBTTagCompound config) {
        this.window = window;
        this.session = session;
        this.edit = edit;
        this.config = config;
    }

    @Override
    public void toBytes(ByteBuf out) {
        out.writeInt(window).writeLong(session);
        out.writeByte(edit.kind().ordinal());
        ByteBufUtils.writeUTF8String(out, edit.key());
        out.writeInt(edit.value());
        ByteBufUtils.writeTag(out, config);
    }

    @Override
    public void fromBytes(ByteBuf in) {
        window = in.readInt();
        session = in.readLong();
        Kind kind = Kind.values()[in.readUnsignedByte()];
        edit = new SettingsEdit(kind, ByteBufUtils.readUTF8String(in), in.readInt());
        config = ByteBufUtils.readTag(in);
    }

    @Override
    public IMessage onMessage(ApplySettings edit, MessageContext context) {
        EntityPlayerMP player = context.getServerHandler().player;
        player.getServerWorld().addScheduledTask(() -> {
            if (player.openContainer instanceof TableMenu menu && menu.windowId == edit.window)
                menu.applySettings(player, edit.session, edit.edit, edit.config);
        });
        return null;
    }
}
