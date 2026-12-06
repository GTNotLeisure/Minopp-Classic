package com.hfstudio.minopp.effect;

import java.util.List;
import java.util.UUID;

import com.hfstudio.minopp.gui.TableEffectList;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;

public class TableEffects {
    public void accept(WorldServer world, BlockPos pos, List<EffectEvent> events, ItemStack award) {
        Context context = new Context(world, pos.add(1, 0, 1), award);
        for (EffectEvent event : events) event.summonServer(context);
        TableEffectList.send(world, pos, events);
    }


    public record Context(WorldServer level, BlockPos origin, ItemStack award) implements EffectEvent.ServerContext {
        @Override
        public void reward(UUID player) {
            if (!award.isEmpty() && level.getEntityFromUuid(player) instanceof EntityPlayerMP winner)
                give(winner, award.copy());
        }

        @Override
        public void damage(UUID source, UUID target, int amount) {
            if (amount <= 0 || source.equals(target)) return;
            Entity attacker = level.getEntityFromUuid(source), victim = level.getEntityFromUuid(target);
            if (attacker == null || victim == null || !attacker.isEntityAlive() || !victim.isEntityAlive()
                    || victim instanceof EntityPlayer player && player.capabilities.isCreativeMode) return;
            victim.attackEntityFrom(new CombatDamageSource(attacker), amount);
        }
    }

    public static void give(EntityPlayerMP player, ItemStack stack) {
        boolean added = player.inventory.addItemStackToInventory(stack);
        if (!added || !stack.isEmpty()) {
            EntityItem drop = player.dropItem(stack, false);
            if (drop != null) {
                drop.setNoPickupDelay();
                drop.setOwner(player.getName());
            }
        }
        player.inventoryContainer.detectAndSendChanges();
    }
}
