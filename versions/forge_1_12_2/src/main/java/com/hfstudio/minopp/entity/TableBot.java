package com.hfstudio.minopp.entity;

import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.world.World;
import net.minecraft.util.math.BlockPos;
import com.hfstudio.minopp.block.TableBlock;

public class TableBot extends EntityArmorStand {
    public TableBot(World world) {
        super(world);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (world.isRemote || ticksExisted % 20 != 0) return;
        BlockPos pos = BlockPos.fromLong(getEntityData().getLong("table"));
        if (!world.isBlockLoaded(pos)) return;
        var table = TableBlock.get(world, pos);
        if (table == null || !table.hasBot(getUniqueID())) setDead();
    }
}
