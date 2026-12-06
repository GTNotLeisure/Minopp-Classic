package com.hfstudio.minopp.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.hfstudio.minopp.Mino;
import com.hfstudio.minopp.block.TableBlock;
import com.hfstudio.minopp.effect.EffectEvent;
import com.hfstudio.minopp.effect.EffectEvents;
import com.hfstudio.minopp.effect.EffectPacketBuffer;
import com.hfstudio.minopp.effect.SeatActionTakenEffectEvent;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class TableEffectList implements IMessage, IMessageHandler<TableEffectList, IMessage> {
    private int dimension;
    private BlockPos origin;
    private boolean participant;
    private List<EffectEvent> events;

    public TableEffectList() {
    }

    public TableEffectList(int dimension, BlockPos origin, boolean participant, List<EffectEvent> events) {
        this.dimension = dimension;
        this.origin = origin;
        this.participant = participant;
        this.events = List.copyOf(events);
    }

    public int dimension() {
        return dimension;
    }

    public BlockPos origin() {
        return origin;
    }

    public boolean participant() {
        return participant;
    }

    public List<EffectEvent> events() {
        return events;
    }

    @Override
    public void toBytes(ByteBuf output) {
        output.writeInt(dimension).writeLong(origin.toLong()).writeBoolean(participant).writeInt(events.size());
        EffectPacketBuffer buffer = new EffectPacketBuffer(output);
        for (EffectEvent event : events) EffectEvents.write(event, buffer);
    }

    @Override
    public void fromBytes(ByteBuf input) {
        dimension = input.readInt();
        origin = BlockPos.fromLong(input.readLong());
        participant = input.readBoolean();
        int count = input.readInt();
        if (count < 0 || count > input.readableBytes())
            throw new IllegalArgumentException("Invalid effect list length");
        List<EffectEvent> incoming = new ArrayList<>(count);
        EffectPacketBuffer buffer = new EffectPacketBuffer(input);
        for (int i = 0; i < count; i++) incoming.add(EffectEvents.read(buffer));
        events = List.copyOf(incoming);
    }

    @Override
    public IMessage onMessage(TableEffectList message, MessageContext context) {
        Client.receive(message);
        return null;
    }

    @SideOnly(Side.CLIENT)
    private static class Client {
        private static void receive(TableEffectList message) {
            Minecraft.getMinecraft().addScheduledTask(() -> TableEffectClient.accept(message));
        }
    }

    public static void send(WorldServer world, BlockPos origin, List<EffectEvent> events) {
        if (events.isEmpty()) return;
        var table = TableBlock.get(world, origin);
        BlockPos center = origin.add(1, 0, 1);
        for (var viewer : world.playerEntities) {
            if (!(viewer instanceof EntityPlayerMP player) || player.getDistanceSq(center.getX() + .5, center.getY() + .5, center.getZ() + .5)
                    > EffectEvents.EFFECT_RADIUS * EffectEvents.EFFECT_RADIUS) continue;
            boolean participant = table != null && table.occupied().stream().anyMatch(seat -> seat.uuid.equals(player.getUniqueID()));
            Mino.NETWORK.sendTo(new TableEffectList(player.dimension, center, participant, events), player);
        }
    }

    public static void seatAction(WorldServer world, BlockPos origin, List<UUID> players) {
        TableEffectList message = new TableEffectList(world.provider.getDimension(), origin.add(1, 0, 1), true,
                List.of(new SeatActionTakenEffectEvent()));
        for (UUID id : players) {
            var player = world.getMinecraftServer().getPlayerList().getPlayerByUUID(id);
            if (player != null) Mino.NETWORK.sendTo(message, player);
        }
    }
}
