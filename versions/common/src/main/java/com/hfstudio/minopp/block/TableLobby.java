package com.hfstudio.minopp.block;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.hfstudio.minopp.game.GameRules;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.phys.Vec3;

public class TableLobby {

    public record Seat(int index, UUID player, String name, boolean bot, int team) {
        public static final Codec<Seat> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.intRange(0, GameRules.get(GameRules.MAX_PLAYERS).max() - 1).fieldOf("seat").forGetter(Seat::index),
                UUIDUtil.CODEC.fieldOf("uuid").forGetter(Seat::player),
                Codec.STRING.fieldOf("name").forGetter(Seat::name),
                Codec.BOOL.optionalFieldOf("bot", false).forGetter(Seat::bot),
                Codec.INT.optionalFieldOf("team", -1).forGetter(Seat::team)
        ).apply(instance, Seat::new));
    }

    private final Seat[] seats = new Seat[GameRules.get(GameRules.MAX_PLAYERS).max()];

    public List<Seat> occupied() {
        List<Seat> result = new ArrayList<>();
        for (Seat seat : seats) if (seat != null) result.add(seat);
        return result;
    }

    public void restore(List<Seat> saved) {
        for (int i = 0; i < seats.length; i++) seats[i] = null;
        for (Seat seat : saved) {
            if (seats[seat.index()] == null && indexOf(seat.player()) < 0) seats[seat.index()] = seat;
        }
    }

    public int join(UUID player, String name, Vec3 position, BlockPos origin, int capacity) {
        int existing = indexOf(player);
        int index = SeatPlacement.choose(position.x - origin.getX() - 1.5, position.z - origin.getZ() - 1.5,
                capacity, candidate -> seats[candidate] == null || candidate == existing);
        if (index < 0) return -1;
        int team = existing >= 0 ? seats[existing].team() : -1;
        if (existing >= 0) seats[existing] = null;
        seats[index] = new Seat(index, player, name, false, team);
        return index;
    }

    public int freeSeat(int capacity) {
        for (int i = 0; i < capacity; i++) if (seats[i] == null) return i;
        return -1;
    }

    public boolean isBot(UUID player) {
        int index = indexOf(player);
        return index >= 0 && seats[index].bot();
    }

    public void addBot(int index, UUID id, String name) {
        seats[index] = new Seat(index, id, name, true, -1);
    }

    public void nextTeam(Seat seat, int count) {
        setTeam(seat, Math.floorMod(seat.team() + 1, count));
    }

    public void setTeam(Seat seat, int team) {
        seats[seat.index()] = new Seat(seat.index(), seat.player(), seat.name(), seat.bot(), team);
    }

    public void setBot(UUID player, boolean bot) {
        int index = indexOf(player);
        if (index < 0) return;
        Seat previous = seats[index];
        seats[index] = new Seat(index, previous.player(), previous.name(), bot, previous.team());
    }

    public void rename(UUID player, String name) {
        int index = indexOf(player);
        if (index < 0) return;
        Seat previous = seats[index];
        seats[index] = new Seat(index, previous.player(), name, previous.bot(), previous.team());
    }

    public boolean leave(UUID player) {
        int index = indexOf(player);
        if (index < 0) return false;
        seats[index] = null;
        return true;
    }

    private int indexOf(UUID player) {
        for (int i = 0; i < seats.length; i++) {
            if (seats[i] != null && seats[i].player().equals(player)) return i;
        }
        return -1;
    }
}
