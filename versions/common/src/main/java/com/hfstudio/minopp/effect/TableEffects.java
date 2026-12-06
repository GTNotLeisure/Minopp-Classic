package com.hfstudio.minopp.effect;

import java.util.List;
import java.util.UUID;

import com.hfstudio.minopp.gui.TableEffectList;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class TableEffects {
    public void accept(ServerLevel level, BlockPos origin, List<EffectEvent> events, ItemStack award) {
        Context context = new Context(level, origin.offset(1, 0, 1), award);
        for (EffectEvent event : events) event.summonServer(context);
        TableEffectList.send(level, origin, events);
    }

    public record Context(ServerLevel level, BlockPos origin, ItemStack award) implements EffectEvent.ServerContext {
        @Override
        public void reward(UUID player) {
            if (!award.isEmpty() && level.getEntity(player) instanceof ServerPlayer winner)
                PlatformEffects.give(winner, award.copy());
        }

        @Override
        public void damage(UUID source, UUID target, int amount) {
            if (amount <= 0 || source.equals(target)) return;
            Entity attacker = level.getEntity(source), victim = level.getEntity(target);
            if (attacker == null || victim == null || !attacker.isAlive() || !victim.isAlive()
                    || victim instanceof Player player && player.isCreative()) return;
            PlatformEffects.damage(level, victim, attacker, amount);
        }
    }

}
