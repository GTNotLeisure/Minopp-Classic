package com.hfstudio.minopp.gui;

import net.minecraft.client.Minecraft;

import java.util.UUID;

import com.hfstudio.minopp.effect.WinFireworks;
import com.hfstudio.minopp.render.TableScreen;
import net.minecraft.world.entity.Entity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

public class PlatformVisuals {
    private PlatformVisuals() {
    }

    private static Entity find(UUID id) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        for (Entity entity : mc.level.entitiesForRendering())
            if (entity.getUUID().equals(id)) return entity;
        return null;
    }

    public static void glow(UUID id) {
        var mc = Minecraft.getInstance();
        Entity entity = find(id);
        if (entity == null || entity == mc.player && mc.options.getCameraType().isFirstPerson()) return;
        for (int i = 0; i < 2; i++) {
            double x = entity.getX() + (mc.level.getRandom().nextDouble() - .5) * entity.getBbWidth() * 1.6;
            double y = entity.getBoundingBox().minY + mc.level.getRandom().nextDouble() * entity.getBbHeight() * 1.1;
            double z = entity.getZ() + (mc.level.getRandom().nextDouble() - .5) * entity.getBbWidth() * 1.6;
            mc.level.addParticle(ParticleTypes.HAPPY_VILLAGER, x, y, z, 0, 0, 0);
        }
    }

    public static void firework(long origin, UUID player) {
        var mc = Minecraft.getInstance();
        BlockPos pos = BlockPos.of(origin);
        Entity target = find(player);
        boolean near = target != null && target.distanceToSqr(pos.getX(), pos.getY(), pos.getZ()) < 256;
        double x = near ? target.getX() : pos.getX() + .5;
        double y = near ? target.getBoundingBox().minY + 3 : pos.getY() + 3;
        double z = near ? target.getZ() : pos.getZ() + .5;
        mc.level.createFireworks(x, y, z, 0, 0, 0, explosions());
    }

    public static void closeSeats() {
        var mc = Minecraft.getInstance();
        if (mc.screen instanceof TableScreen screen && screen.isSeatPanel())
            mc.player.closeContainer();
    }

    private static CompoundTag explosions() {
        CompoundTag result = new CompoundTag();
        ListTag list = new ListTag();
        for (var shape : WinFireworks.EXPLOSIONS) {
            CompoundTag explosion = new CompoundTag();
            explosion.putByte("Type", (byte) shape.shape());
            explosion.putIntArray("Colors", shape.colors().stream().mapToInt(Integer::intValue).toArray());
            explosion.putIntArray("FadeColors", shape.fadeColors().stream().mapToInt(Integer::intValue).toArray());
            explosion.putBoolean("Flicker", shape.flicker());
            explosion.putBoolean("Trail", shape.trail());
            list.add(explosion);
        }
        result.put("Explosions", list);
        return result;
    }
}
