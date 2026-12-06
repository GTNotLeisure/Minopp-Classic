package com.hfstudio.minopp.entity;

import com.hfstudio.minopp.platform.PlatformEntityData;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.hfstudio.minopp.block.TableEntity;
import com.hfstudio.minopp.data.GameData;
import com.hfstudio.minopp.data.GameList;
import com.hfstudio.minopp.entity.BotRoster.Chunk;
import com.hfstudio.minopp.entity.BotRoster.Host;
import com.hfstudio.minopp.entity.BotRoster.Member;
import com.hfstudio.minopp.entity.BotRoster.Saved;
import com.hfstudio.minopp.game.GameRules;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;

public class TableBotLifecycle implements Host<TableBot, GameData> {
    private final TableEntity table;
    private final BotRoster<TableBot, GameData> roster = new BotRoster<>(this);

    public TableBotLifecycle(TableEntity table) {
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
        return table.lobby().occupied().stream().filter(seat -> seat.bot())
                .map(seat -> new Member(seat.player(), seat.index(), seat.name())).toList();
    }

    @Override
    public TableBot find(UUID id) {
        var entity = ((ServerLevel) table.getLevel()).getEntity(id);
        if (!(entity instanceof TableBot bot)) return null;
        GameData data = new GameData(PlatformEntityData.get(bot));
        return data.contains("table") && data.getLong("table") == table.getBlockPos().asLong() ? bot : null;
    }

    @Override
    public boolean alive(TableBot bot) {
        return bot.isAlive();
    }

    @Override
    public GameData config(TableBot bot) {
        return bot.settings();
    }

    @Override
    public Chunk chunk(TableBot bot) {
        return new Chunk((int) Math.floor(bot.getX()) >> 4, (int) Math.floor(bot.getZ()) >> 4);
    }

    @Override
    public Chunk home(Member member) {
        var spot = BotPose.seat(member.seat(), table.config.getInt(GameRules.MAX_PLAYERS));
        return new Chunk((int) Math.floor(table.getBlockPos().getX() + spot.x()) >> 4,
                (int) Math.floor(table.getBlockPos().getZ() + spot.z()) >> 4);
    }

    @Override
    public boolean loaded(Chunk chunk) {
        return table.getLevel().hasChunkAt(new BlockPos(chunk.x() << 4, table.getBlockPos().getY(), chunk.z() << 4))
                && ((ServerLevel) table.getLevel()).areEntitiesLoaded((long) chunk.z() << 32 | chunk.x() & 0xFFFFFFFFL);
    }

    @Override
    public TableBot spawn(Member member, GameData config) {
        return TableBot.restore((ServerLevel) table.getLevel(), table.getBlockPos(), member.seat(),
                table.config.getInt(GameRules.MAX_PLAYERS), member.name(), member.id(), config);
    }

    @Override
    public void remove(TableBot bot) {
        bot.discard();
    }

    @Override
    public void changed() {
        table.setChanged();
    }

    public GameList write() {
        GameList list = new GameList();
        for (Saved<GameData> state : roster.snapshot()) {
            GameData row = new GameData();
            row.putString("id", state.id().toString());
            if (state.config() != null) row.put("config", state.config().copy());
            row.putInt("x", state.chunk().x());
            row.putInt("z", state.chunk().z());
            list.add(row);
        }
        return list;
    }

    public void read(GameList list) {
        List<Saved<GameData>> saved = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            GameData row = list.compound(i);
            saved.add(new Saved<>(UUID.fromString(row.getString("id")), row.contains("config") ? row.compound("config").copy() : null,
                    new Chunk(row.getInt("x"), row.getInt("z"))));
        }
        roster.restore(saved);
    }
}
