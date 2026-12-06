package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.block.TableBlock;
import com.hfstudio.minopp.block.TableEntity;
import com.hfstudio.minopp.item.HandBinding;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public record TableObservation(TableEntity table, boolean holding, boolean showStatus, boolean pointed) {
    public static TableObservation capture() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return new TableObservation(null, false, false, false);
        TableEntity held = HandBinding.displayTable(mc.player);
        TableEntity looked = null;
        if (mc.hitResult instanceof BlockHitResult hit) {
            BlockState state = mc.level.getBlockState(hit.getBlockPos());
            if (state.getBlock() instanceof TableBlock) {
                BlockPos origin = state.getValue(TableBlock.PART).origin(hit.getBlockPos());
                if (mc.level.getBlockEntity(origin) instanceof TableEntity value && value.inReach(mc.player))
                    looked = value;
            }
        }
        return new TableObservation(held == null ? looked : held, held != null,
                held == null || looked == null || held == looked, looked != null && (held == null || held == looked));
    }
}
