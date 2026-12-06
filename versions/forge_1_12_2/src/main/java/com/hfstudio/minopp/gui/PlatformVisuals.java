package com.hfstudio.minopp.gui;

import net.minecraft.client.Minecraft;

import java.util.UUID;

import com.hfstudio.minopp.effect.WinFireworks;
import net.minecraft.entity.Entity;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.BlockPos;

public class PlatformVisuals {
    private PlatformVisuals() {
    }

    private static Entity find(UUID id) {
        var mc = Minecraft.getMinecraft();
        if (mc.world == null) return null;
        for (Entity entity : mc.world.loadedEntityList)
            if (entity.getUniqueID().equals(id)) return entity;
        return null;
    }

    public static void glow(UUID id) {
        var mc = Minecraft.getMinecraft();
        Entity entity = find(id);
        if (entity == null || entity == mc.player && mc.gameSettings.thirdPersonView == 0) return;
        for (int i = 0; i < 2; i++) {
            double x = entity.posX + (mc.world.rand.nextDouble() - .5) * entity.width * 1.6;
            double y = entity.getEntityBoundingBox().minY + mc.world.rand.nextDouble() * entity.height * 1.1;
            double z = entity.posZ + (mc.world.rand.nextDouble() - .5) * entity.width * 1.6;
            mc.world.spawnParticle(EnumParticleTypes.VILLAGER_HAPPY, x, y, z, 0, 0, 0);
        }
    }

    public static void firework(long origin, UUID player) {
        var mc = Minecraft.getMinecraft();
        BlockPos pos = BlockPos.fromLong(origin);
        Entity target = find(player);
        boolean near = target != null && target.getDistanceSq(pos.getX(), pos.getY(), pos.getZ()) < 256;
        double x = near ? target.posX : pos.getX() + .5;
        double y = near ? target.getEntityBoundingBox().minY + 3 : pos.getY() + 3;
        double z = near ? target.posZ : pos.getZ() + .5;
        mc.world.makeFireworks(x, y, z, 0, 0, 0, explosions());
    }

    public static void closeSeats() {
        var mc = Minecraft.getMinecraft();
        if (mc.currentScreen instanceof TableScreen screen && screen.isSeatPanel() || mc.currentScreen instanceof GameSettingsScreen)
            mc.player.closeScreen();
    }

    private static NBTTagCompound explosions() {
        NBTTagCompound result = new NBTTagCompound();
        NBTTagList list = new NBTTagList();
        for (var shape : WinFireworks.EXPLOSIONS) {
            NBTTagCompound explosion = new NBTTagCompound();
            explosion.setByte("Type", (byte) shape.shape());
            explosion.setIntArray("Colors", shape.colors().stream().mapToInt(Integer::intValue).toArray());
            explosion.setIntArray("FadeColors", shape.fadeColors().stream().mapToInt(Integer::intValue).toArray());
            explosion.setBoolean("Flicker", shape.flicker());
            explosion.setBoolean("Trail", shape.trail());
            list.appendTag(explosion);
        }
        result.setTag("Explosions", list);
        return result;
    }
}
