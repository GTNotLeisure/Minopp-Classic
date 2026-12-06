package com.hfstudio.minopp.platform;

import com.hfstudio.minopp.fabric.EntityDataAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;

public class PlatformEntityData {
    private PlatformEntityData() {
    }

    public static CompoundTag get(Entity entity) {
        return ((EntityDataAccess) entity).minoppData();
    }
}
