package com.hfstudio.minopp.entity;

import com.hfstudio.minopp.block.TableEntity;
import com.hfstudio.minopp.data.GameData;
import com.hfstudio.minopp.Mino;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class TableBot extends ArmorStand {

    public TableBot(EntityType<? extends ArmorStand> type, Level level) {
        super(type, level);
    }

    public static TableBot seat(ServerLevel level, BlockPos table, int seat, int capacity, String name) {
        double angle = seat * 2 * Math.PI / capacity;
        Vec3 center = Vec3.atBottomCenterOf(table).add(1, 0, 1);
        TableBot bot = new TableBot(Mino.BOT.get(), level);
        bot.setPos(center.add(2.15 * Math.sin(angle), 0, -2.15 * Math.cos(angle)));
        bot.setYRot((float) Math.toDegrees(angle));
        bot.setCustomName(Component.literal(name));
        bot.setCustomNameVisible(true);
        bot.setNoGravity(true);
        bot.getPersistentData().putLong("table", table.asLong());
        return level.addFreshEntity(bot) ? bot : null;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level) || tickCount % 20 != 0) return;
        GameData data = new GameData(getPersistentData());
        BlockPos pos = BlockPos.of(data.getLong("table"));
        if (!level.hasChunkAt(pos)) return;
        if (!(level.getBlockEntity(pos) instanceof TableEntity table) || !table.lobby().isBot(getUUID())) discard();
    }
}
