package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.block.TableBlock;
import com.hfstudio.minopp.game.ActionMessage;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class TableNotice implements IMessage, IMessageHandler<TableNotice, IMessage> {
    private int dimension;
    private BlockPos pos;
    private ActionMessage.Type type;
    private String text;

    public TableNotice() {
    }

    public TableNotice(int dimension, BlockPos pos, ActionMessage.Type type, String text) {
        this.dimension = dimension;
        this.pos = pos;
        this.type = type;
        this.text = text;
    }

    @Override
    public void toBytes(ByteBuf output) {
        output.writeInt(dimension).writeLong(pos.toLong()).writeByte(type.ordinal());
        ByteBufUtils.writeUTF8String(output, text);
    }

    @Override
    public void fromBytes(ByteBuf input) {
        dimension = input.readInt();
        pos = BlockPos.fromLong(input.readLong());
        type = ActionMessage.Type.values()[input.readUnsignedByte()];
        text = ByteBufUtils.readUTF8String(input);
    }

    @Override
    public IMessage onMessage(TableNotice message, MessageContext context) {
        Client.receive(message);
        return null;
    }

    @SideOnly(Side.CLIENT)
    private static class Client {
        private static void receive(TableNotice message) {
            Minecraft mc = Minecraft.getMinecraft();
            mc.addScheduledTask(() -> {
                if (mc.world == null || mc.player == null || mc.player.dimension != message.dimension || !mc.world.isBlockLoaded(message.pos))
                    return;
                var table = TableBlock.get(mc.world, message.pos);
                if (table != null) table.notices().receive(message.type.name(), message.text);
            });
        }
    }
}
