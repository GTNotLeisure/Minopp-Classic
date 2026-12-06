package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.block.TableBlock;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class TableSnapshot implements IMessage, IMessageHandler<TableSnapshot, IMessage> {
    private int dimension;
    private BlockPos pos;
    private NBTTagCompound data;

    public TableSnapshot() {
    }

    public TableSnapshot(int dimension, BlockPos pos, NBTTagCompound data) {
        this.dimension = dimension;
        this.pos = pos;
        this.data = data;
    }

    public void toBytes(ByteBuf output) {
        output.writeInt(dimension).writeLong(pos.toLong());
        ByteBufUtils.writeTag(output, data);
    }

    public void fromBytes(ByteBuf input) {
        dimension = input.readInt();
        pos = BlockPos.fromLong(input.readLong());
        data = ByteBufUtils.readTag(input);
    }

    public IMessage onMessage(TableSnapshot message, MessageContext context) {
        Client.receive(message);
        return null;
    }

    @SideOnly(Side.CLIENT)
    private static class Client {
        private static void receive(TableSnapshot message) {
            Minecraft mc = Minecraft.getMinecraft();
            mc.addScheduledTask(() -> {
                if (message.data == null || mc.world == null || mc.player == null || mc.player.dimension != message.dimension
                        || !mc.world.isBlockLoaded(message.pos)) return;
                var table = TableBlock.get(mc.world, message.pos);
                if (table != null) table.updateClientView(message.data);
            });
        }
    }
}
