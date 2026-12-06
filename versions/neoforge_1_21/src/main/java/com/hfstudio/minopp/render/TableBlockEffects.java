package com.hfstudio.minopp.render;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.extensions.common.IClientBlockExtensions;

public class TableBlockEffects implements IClientBlockExtensions {

    @Override
    public boolean addHitEffects(BlockState state, Level level, HitResult target, ParticleEngine manager) {
        if (level instanceof ClientLevel client && target instanceof BlockHitResult hit)
            TableParticles.hit(client, hit.getBlockPos(), manager);
        return true;
    }

    @Override
    public boolean addDestroyEffects(BlockState state, Level level, BlockPos pos, ParticleEngine manager) {
        if (level instanceof ClientLevel client) TableParticles.destroy(client, pos, manager);
        return true;
    }
}
