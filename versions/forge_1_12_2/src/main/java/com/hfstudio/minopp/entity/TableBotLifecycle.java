package com.hfstudio.minopp.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.hfstudio.minopp.block.BlockEntityMinoTable;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import com.hfstudio.minopp.entity.BotRoster.Chunk;
import com.hfstudio.minopp.entity.BotRoster.Host;
import com.hfstudio.minopp.entity.BotRoster.Member;
import com.hfstudio.minopp.entity.BotRoster.Saved;
import com.hfstudio.minopp.game.GameRules;
import net.minecraft.world.WorldServer;
import net.minecraft.util.math.BlockPos;

public class TableBotLifecycle implements Host<TableBot, NBTTagCompound> {
    private final BlockEntityMinoTable table;
    private final BotRoster<TableBot, NBTTagCompound> roster = new BotRoster<>(this);

    public TableBotLifecycle(BlockEntityMinoTable table) {
        this.table = table;
    }

    public void tick(long now) {
        roster.tick(now);
    }

    public boolean isPresent(UUID id) {
        TableBot bot = find(id);
        return bot != null && alive(bot);
    }

    public void dispose() {
        roster.dispose();
        for (Member member : members()) {
            TableBot bot = find(member.id());
            if (bot != null) remove(bot);
        }
    }

    @Override
    public List<Member> members() {
        return table.occupied().stream().filter(seat -> seat.bot)
                .map(seat -> new Member(seat.uuid, seat.seat, seat.name)).toList();
    }

    @Override
    public TableBot find(UUID id) {
        var entity = ((WorldServer) table.getWorld()).getEntityFromUuid(id);
        return entity instanceof TableBot bot && bot.getEntityData().hasKey("table")
                && bot.getEntityData().getLong("table") == table.getPos().toLong() ? bot : null;
    }

    @Override
    public boolean alive(TableBot bot) {
        return bot.isEntityAlive();
    }

    @Override
    public NBTTagCompound config(TableBot bot) {
        return bot.settings();
    }

    @Override
    public Chunk chunk(TableBot bot) {
        return new Chunk((int) Math.floor(bot.posX) >> 4, (int) Math.floor(bot.posZ) >> 4);
    }

    @Override
    public Chunk home(Member member) {
        var spot = BotPose.seat(member.seat(), table.config.getInt(GameRules.MAX_PLAYERS));
        return new Chunk((int) Math.floor(table.getPos().getX() + spot.x()) >> 4,
                (int) Math.floor(table.getPos().getZ() + spot.z()) >> 4);
    }

    @Override
    public boolean loaded(Chunk chunk) {
        return table.getWorld().isBlockLoaded(new BlockPos(chunk.x() << 4, table.getPos().getY(), chunk.z() << 4))
                && ((WorldServer) table.getWorld()).getChunkProvider().getLoadedChunk(chunk.x(), chunk.z()).isLoaded();
    }

    @Override
    public TableBot spawn(Member member, NBTTagCompound config) {
        TableBot bot = new TableBot(table.getWorld());
        bot.setUniqueId(member.id());
        bot.seatAt(table.getPos(), member.seat(), table.config.getInt(GameRules.MAX_PLAYERS));
        bot.setCustomNameTag(member.name());
        if (config != null) {
            bot.getEntityData().setTag("minoppBot", config.copy());
            bot.applySettings();
        }
        return table.getWorld().spawnEntity(bot) ? bot : null;
    }

    @Override
    public void remove(TableBot bot) {
        bot.setDead();
    }

    @Override
    public void changed() {
        table.markDirty();
    }

    public NBTTagList write() {
        NBTTagList list = new NBTTagList();
        for (Saved<NBTTagCompound> state : roster.snapshot()) {
            NBTTagCompound row = new NBTTagCompound();
            row.setString("id", state.id().toString());
            if (state.config() != null) row.setTag("config", state.config().copy());
            row.setInteger("x", state.chunk().x());
            row.setInteger("z", state.chunk().z());
            list.appendTag(row);
        }
        return list;
    }

    public void read(NBTTagList list) {
        List<Saved<NBTTagCompound>> saved = new ArrayList<>();
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound row = list.getCompoundTagAt(i);
            saved.add(new Saved<>(UUID.fromString(row.getString("id")), row.hasKey("config") ? row.getCompoundTag("config").copy() : null,
                    new Chunk(row.getInteger("x"), row.getInteger("z"))));
        }
        roster.restore(saved);
    }
}
