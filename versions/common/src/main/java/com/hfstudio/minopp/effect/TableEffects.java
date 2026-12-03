package com.hfstudio.minopp.effect;

import java.util.ArrayDeque;
import java.util.List;
import java.util.NavigableMap;
import java.util.TreeMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public class TableEffects {

    private final NavigableMap<Long, ArrayDeque<EffectEvent>> pending = new TreeMap<>();

    public void accept(ServerLevel level, BlockPos origin, List<EffectEvent> events, ItemStack award) {
        for (EffectEvent event : events) {
            int delay = event instanceof SoundEffectEvent sound ? sound.delay()
                    : event instanceof PlayerFireworkEffectEvent firework ? firework.delay() : 0;
            if (delay > 0) {
                long tick = level.getGameTime() + (delay + 49L) / 50;
                pending.computeIfAbsent(tick, key -> new ArrayDeque<>()).add(event);
            } else execute(level, origin, event, award);
        }
    }

    public void tick(ServerLevel level, BlockPos origin) {
        while (!pending.isEmpty() && pending.firstKey() <= level.getGameTime()) {
            for (EffectEvent event : pending.pollFirstEntry().getValue())
                execute(level, origin, event, ItemStack.EMPTY);
        }
    }

    private void execute(ServerLevel level, BlockPos origin, EffectEvent event, ItemStack award) {
        if (event instanceof SoundEffectEvent sound) {
            SoundEvent entry = PlatformEffects.sound(sound.sound());
            Vec3 center = Vec3.atCenterOf(origin).add(1, 0, 1);
            if (sound.player().isEmpty()) {
                level.playSound(null, center.x, center.y, center.z, entry, SoundSource.BLOCKS, sound.volume(), sound.pitch());
            } else if (level.getEntity(sound.player().get()) instanceof ServerPlayer player) {
                player.connection.send(new ClientboundSoundPacket(Holder.direct(entry), SoundSource.PLAYERS,
                        player.getX(), player.getY(), player.getZ(), sound.volume(), sound.pitch(), level.getRandom().nextLong()));
            }
        } else if (event instanceof CombatDamageEffectEvent damage && damage.amount() > 0
                && !damage.target().equals(damage.source()) && level.getEntity(damage.source()) instanceof LivingEntity source
                && level.getEntity(damage.target()) instanceof LivingEntity target && source.isAlive() && target.isAlive()) {
            PlatformEffects.damage(level, target, source, damage.amount());
        } else if (event instanceof PlayerGlowEffectEvent glow && level.getEntity(glow.player()) instanceof LivingEntity target) {
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, glow.ticks(), 0, false, false));
        } else if (event instanceof PlayerFireworkEffectEvent firework) {
            Entity target = level.getEntity(firework.player());
            Vec3 center = Vec3.atCenterOf(origin).add(1, 0, 1);
            Vec3 pos = target == null || target.position().distanceToSqr(center) > 256 ? center : target.position();
            level.sendParticles(ParticleTypes.FIREWORK, pos.x, pos.y + 3, pos.z, 48, 0.35, 0.35, 0.35, 0.13);
        } else if (event instanceof GrantRewardEffectEvent grant && !award.isEmpty()
                && level.getEntity(grant.player()) instanceof ServerPlayer winner) {
            PlatformEffects.give(winner, award.copy());
        }
    }
}
