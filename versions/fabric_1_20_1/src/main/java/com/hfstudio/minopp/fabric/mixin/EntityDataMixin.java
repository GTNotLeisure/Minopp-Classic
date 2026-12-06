package com.hfstudio.minopp.fabric.mixin;

import com.hfstudio.minopp.fabric.EntityDataAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityDataMixin implements EntityDataAccess {
    @Unique
    private CompoundTag minopp$data;

    @Override
    public CompoundTag minoppData() {
        if (minopp$data == null) minopp$data = new CompoundTag();
        return minopp$data;
    }

    @Inject(method = "saveWithoutId", at = @At("RETURN"))
    private void minopp$save(CompoundTag output, CallbackInfoReturnable<CompoundTag> callback) {
        if (minopp$data != null && !minopp$data.isEmpty()) output.put("minoppData", minopp$data.copy());
    }

    @Inject(method = "load", at = @At("HEAD"))
    private void minopp$load(CompoundTag input, CallbackInfo callback) {
        minopp$data = input.contains("minoppData") ? input.getCompound("minoppData").copy() : null;
    }
}
