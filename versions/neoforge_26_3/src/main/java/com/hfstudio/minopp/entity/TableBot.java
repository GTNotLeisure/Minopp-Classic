package com.hfstudio.minopp.entity;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import com.hfstudio.minopp.Mino;
import com.hfstudio.minopp.platform.PlatformEntityData;
import com.hfstudio.minopp.data.GameData;

import java.util.UUID;

public class TableBot extends TableBotBase {
    public TableBot(EntityType<? extends TableBot> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SKIN, "");
        builder.define(NO_PUSH, false);
        builder.define(ACTIVE, false);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return source.is(DamageTypes.FELL_OUT_OF_WORLD) && super.hurtServer(level, source, amount);
    }

    public static TableBot seat(ServerLevel level, BlockPos table, int seat, int capacity, String name) {
        TableBot bot = new TableBot(Mino.BOT.get(), level);
        bot.seatAt(table, seat, capacity, name);
        return level.addFreshEntity(bot) ? bot : null;
    }

    public static TableBot restore(ServerLevel level, BlockPos table, int seat, int capacity, String name, UUID id, GameData config) {
        TableBot bot = new TableBot(Mino.BOT.get(), level);
        bot.setUUID(id);
        bot.seatAt(table, seat, capacity, name);
        if (config != null) {
            new GameData(PlatformEntityData.get(bot)).put("minoppBot", config.copy());
            bot.applySettings();
        }
        return level.addFreshEntity(bot) ? bot : null;
    }
}
