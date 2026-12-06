package com.hfstudio.minopp.gui;

import java.util.UUID;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class TableWorldAction implements IMessage, IMessageHandler<TableWorldAction, IMessage> {
    private HandRequest request;

    public TableWorldAction() {
    }

    public TableWorldAction(HandRequest request) {
        this.request = request;
    }

    @Override
    public void toBytes(ByteBuf output) {
        output.writeLong(request.table()).writeLong(request.game()).writeLong(request.revision());
        output.writeByte(request.action().ordinal()).writeInt(request.card()).writeBoolean(request.target() != null);
        if (request.target() != null)
            output.writeLong(request.target().getMostSignificantBits()).writeLong(request.target().getLeastSignificantBits());
        output.writeBoolean(request.shout()).writeBoolean(request.flex());
    }

    @Override
    public void fromBytes(ByteBuf input) {
        long table = input.readLong(), game = input.readLong(), revision = input.readLong();
        int action = input.readUnsignedByte();
        if (action >= HandAction.values().length) throw new IllegalArgumentException("Invalid hand action");
        int card = input.readInt();
        UUID target = input.readBoolean() ? new UUID(input.readLong(), input.readLong()) : null;
        request = new HandRequest(table, game, revision, HandAction.values()[action], card, target, input.readBoolean(), input.readBoolean());
    }

    @Override
    public IMessage onMessage(TableWorldAction message, MessageContext context) {
        EntityPlayerMP player = context.getServerHandler().player;
        player.getServerWorld().addScheduledTask(() -> WorldHandActions.apply(player, message.request));
        return null;
    }
}
