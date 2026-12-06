package com.hfstudio.minopp.fabric.mixin;

import com.hfstudio.minopp.fabric.EntityDataAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

@Mixin(Entity.class)
public abstract class EntityDataMixin implements EntityDataAccess {
    @Unique
    private CompoundTag minopp$data;

    @Override
    public CompoundTag minoppData() {
        if (minopp$data == null) minopp$data = new CompoundTag();
        return minopp$data;
    }

    @Inject(method = "saveWithoutId", at = @At("TAIL"))
    private void minopp$save(ValueOutput output, CallbackInfo callback) {
        if (minopp$data != null && !minopp$data.isEmpty()) output.store("minoppData", CompoundTag.CODEC, minopp$data);
    }

    @Inject(method = "load", at = @At("HEAD"))
    private void minopp$load(ValueInput input, CallbackInfo callback) {
        minopp$data = input.read("minoppData", CompoundTag.CODEC).orElse(null);
    }
}
