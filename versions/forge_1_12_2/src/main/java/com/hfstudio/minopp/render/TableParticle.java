package com.hfstudio.minopp.render;

import net.minecraft.client.particle.ParticleDigging;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;

public class TableParticle extends ParticleDigging {

    public TableParticle(World world, double x, double y, double z, double vx, double vy, double vz) {
        super(world, x, y, z, vx, vy, vz, Blocks.PLANKS.getStateFromMeta(1));
        init();
    }
}
