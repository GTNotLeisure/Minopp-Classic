package com.hfstudio.minopp.platform;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;

public class PlatformEntityData {
    private PlatformEntityData() {
    }

    public static CompoundTag get(Entity entity) {
        return entity.getPersistentData();
    }
}
