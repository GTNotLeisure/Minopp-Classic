package com.hfstudio.minopp.render;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;

public class TableParticles {

    private TableParticles() {
    }

    public static void hit(ClientLevel level, BlockPos pos, ParticleEngine manager) {
        double x = pos.getX() + level.getRandom().nextDouble();
        double z = pos.getZ() + level.getRandom().nextDouble();
        manager.add(new TerrainParticle(level, x, pos.getY() + 0.9, z, 0, 0, 0,
                Blocks.SPRUCE_PLANKS.defaultBlockState(), pos).setPower(0.2F).scale(0.6F));
    }

    public static void destroy(ClientLevel level, BlockPos pos, ParticleEngine manager) {
        for (int i = 0; i < 4; i++)
            for (int j = 0; j < 4; j++)
                for (int k = 0; k < 4; k++) {
                    double x = (i + 0.5) / 4;
                    double y = (j + 0.5) / 4;
                    double z = (k + 0.5) / 4;
                    manager.add(new TerrainParticle(level, pos.getX() + x, pos.getY() + y, pos.getZ() + z,
                            x - 0.5, y - 0.5, z - 0.5, Blocks.SPRUCE_PLANKS.defaultBlockState(), pos));
                }
    }
}
