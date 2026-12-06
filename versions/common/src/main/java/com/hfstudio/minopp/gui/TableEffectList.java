package com.hfstudio.minopp.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.hfstudio.minopp.block.TableEntity;
import com.hfstudio.minopp.effect.EffectEvent;
import com.hfstudio.minopp.effect.EffectEvents;
import com.hfstudio.minopp.effect.EffectPacketBuffer;
import com.hfstudio.minopp.effect.SeatActionTakenEffectEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;

public record TableEffectList(GlobalPos origin, boolean participant, List<EffectEvent> events) {
    public TableEffectList {
        events = List.copyOf(events);
    }

    public static TableEffectList read(FriendlyByteBuf input) {
        GlobalPos origin = input.readGlobalPos();
        boolean participant = input.readBoolean();
        int count = input.readVarInt();
        if (count < 0 || count > input.readableBytes())
            throw new IllegalArgumentException("Invalid effect list length");
        List<EffectEvent> events = new ArrayList<>(count);
        EffectPacketBuffer buffer = new EffectPacketBuffer(input);
        for (int i = 0; i < count; i++) events.add(EffectEvents.read(buffer));
        return new TableEffectList(origin, participant, events);
    }

    public void write(FriendlyByteBuf output) {
        output.writeGlobalPos(origin);
        output.writeBoolean(participant);
        output.writeVarInt(events.size());
        EffectPacketBuffer buffer = new EffectPacketBuffer(output);
        for (EffectEvent event : events) EffectEvents.write(event, buffer);
    }

    public static void send(ServerLevel level, BlockPos origin, List<EffectEvent> events) {
        if (events.isEmpty()) return;
        TableEntity table = level.getBlockEntity(origin) instanceof TableEntity entity ? entity : null;
        BlockPos center = origin.offset(1, 0, 1);
        for (var player : level.players()) {
            if (player.distanceToSqr(center.getX() + .5, center.getY() + .5, center.getZ() + .5)
                    > EffectEvents.EFFECT_RADIUS * EffectEvents.EFFECT_RADIUS) continue;
            boolean participant = table != null && table.lobby().occupied().stream().anyMatch(seat -> seat.player().equals(player.getUUID()));
            SettingsNetwork.send(player, new TableEffectList(GlobalPos.of(level.dimension(), center), participant, events));
        }
    }

    public static void seatAction(ServerLevel level, BlockPos origin, List<UUID> players) {
        TableEffectList message = new TableEffectList(GlobalPos.of(level.dimension(), origin.offset(1, 0, 1)), true,
                List.of(new SeatActionTakenEffectEvent()));
        for (UUID id : players) {
            var player = level.getServer().getPlayerList().getPlayer(id);
            if (player != null) SettingsNetwork.send(player, message);
        }
    }
}
