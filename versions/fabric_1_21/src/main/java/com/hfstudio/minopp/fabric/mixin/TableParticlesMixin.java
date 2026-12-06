package com.hfstudio.minopp.fabric.mixin;

import com.hfstudio.minopp.Mino;
import com.hfstudio.minopp.render.TableParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ParticleEngine.class)
public abstract class TableParticlesMixin {
    @Shadow
    protected ClientLevel level;

    @Inject(method = "crack", at = @At("HEAD"), cancellable = true)
    private void minopp$hit(BlockPos pos, Direction side, CallbackInfo callback) {
        if (!level.getBlockState(pos).is(Mino.TABLE.get())) return;
        TableParticles.hit(level, pos, (ParticleEngine) (Object) this);
        callback.cancel();
    }

    @Inject(method = "destroy", at = @At("HEAD"), cancellable = true)
    private void minopp$destroy(BlockPos pos, BlockState state, CallbackInfo callback) {
        if (!state.is(Mino.TABLE.get())) return;
        TableParticles.destroy(level, pos, (ParticleEngine) (Object) this);
        callback.cancel();
    }
}
