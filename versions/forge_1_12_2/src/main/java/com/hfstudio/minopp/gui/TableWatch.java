package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.block.TableBlock;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class TableWatch implements IMessage, IMessageHandler<TableWatch, IMessage> {
    private BlockPos pos;

    public TableWatch() {
    }

    public TableWatch(BlockPos pos) {
        this.pos = pos;
    }

    public void toBytes(ByteBuf output) {
        output.writeLong(pos.toLong());
    }

    public void fromBytes(ByteBuf input) {
        pos = BlockPos.fromLong(input.readLong());
    }

    public IMessage onMessage(TableWatch message, MessageContext context) {
        EntityPlayerMP player = context.getServerHandler().player;
        player.getServerWorld().addScheduledTask(() -> {
            if (!player.world.isBlockLoaded(message.pos)) return;
            var table = TableBlock.get(player.world, message.pos);
            if (table != null) table.watch(player);
        });
        return null;
    }
}
