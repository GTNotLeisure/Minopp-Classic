package com.hfstudio.minopp.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class TableCommands {

    private TableCommands() {
    }

    public static int award(ServerPlayer player) {
        BlockPos pos = player.blockPosition().below();
        if (player.pick(6, 0, false) instanceof BlockHitResult hit && player.level().getBlockState(hit.getBlockPos()).getBlock() instanceof TableBlock) {
            pos = hit.getBlockPos();
        }
        BlockState state = player.level().getBlockState(pos);
        if (!(state.getBlock() instanceof TableBlock)) return 0;
        BlockPos origin = state.getValue(TableBlock.PART).origin(pos);
        if (!player.level().hasChunkAt(origin) || !(player.level().getBlockEntity(origin) instanceof TableEntity table))
            return 0;
        table.setAward(player.getMainHandItem());
        return 1;
    }
}
