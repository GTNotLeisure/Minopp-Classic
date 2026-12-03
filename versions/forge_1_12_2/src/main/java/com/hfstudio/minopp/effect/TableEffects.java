package com.hfstudio.minopp.effect;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.server.SPacketSoundEffect;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;

public class TableEffects {
    private final TreeMap<Long, List<EffectEvent>> queue = new TreeMap<>();

    public void accept(WorldServer world, BlockPos pos, List<EffectEvent> events, ItemStack award) {
        for (EffectEvent event : events) {
            int delay = event instanceof SoundEffectEvent s ? s.delay() : event instanceof PlayerFireworkEffectEvent f ? f.delay() : 0;
            if (delay > 0)
                queue.computeIfAbsent(world.getTotalWorldTime() + (delay + 49) / 50, tick -> new ArrayList<>()).add(event);
            else apply(world, pos, event, award);
        }
    }

    public void tick(WorldServer world, BlockPos pos, long now) {
        while (!queue.isEmpty() && queue.firstKey() <= now)
            for (EffectEvent event : queue.pollFirstEntry().getValue()) apply(world, pos, event, ItemStack.EMPTY);
    }

    private void apply(WorldServer world, BlockPos pos, EffectEvent event, ItemStack award) {
        if (event instanceof SoundEffectEvent s) {
            SoundEvent sound = SoundEvent.REGISTRY.getObject(s.sound());
            if (sound == null) return;
            if (!s.player().isPresent()) world.playSound(null, pos, sound, SoundCategory.BLOCKS, s.volume(), s.pitch());
            else if (world.getEntityFromUuid(s.player().get()) instanceof EntityPlayerMP p)
                p.connection.sendPacket(new SPacketSoundEffect(sound, SoundCategory.PLAYERS, p.posX, p.posY, p.posZ, s.volume(), s.pitch()));
        } else if (event instanceof PlayerFireworkEffectEvent) {
            world.spawnParticle(EnumParticleTypes.FIREWORKS_SPARK, pos.getX() + 1.5, pos.getY() + 3, pos.getZ() + 1.5, 48, .3, .3, .3, .12);
        } else if (event instanceof PlayerGlowEffectEvent g && world.getEntityFromUuid(g.player()) instanceof EntityLivingBase target) {
            target.addPotionEffect(new PotionEffect(MobEffects.GLOWING, g.ticks()));
        } else if (event instanceof CombatDamageEffectEvent d && world.getEntityFromUuid(d.source()) instanceof EntityLivingBase source
                && world.getEntityFromUuid(d.target()) instanceof EntityLivingBase target && target != source) {
            target.attackEntityFrom(DamageSource.causeMobDamage(source), d.amount());
        } else if (event instanceof GrantRewardEffectEvent grant && !award.isEmpty()
                && world.getEntityFromUuid(grant.player()) instanceof EntityPlayerMP player) {
            ItemStack reward = award.copy();
            if (!player.inventory.addItemStackToInventory(reward)) player.dropItem(reward, false);
        }
    }
}
