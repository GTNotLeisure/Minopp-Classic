package com.hfstudio.minopp.util;

import java.util.UUID;

import net.minecraft.entity.Entity;

public class PlayerIdentity {
    private PlayerIdentity() {
    }

    public static UUID of(Entity entity) {
        return entity.getUniqueID();
    }
}
