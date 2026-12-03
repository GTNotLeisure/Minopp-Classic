package com.hfstudio.minopp.block;

import java.util.Locale;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;

public enum TablePart implements StringRepresentable {
    X_LESS_Z_LESS(0, 0), X_LESS_Z_MID(0, 1), X_LESS_Z_MORE(0, 2),
    X_MID_Z_LESS(1, 0), X_MID_Z_MID(1, 1), X_MID_Z_MORE(1, 2),
    X_MORE_Z_LESS(2, 0), X_MORE_Z_MID(2, 1), X_MORE_Z_MORE(2, 2);

    private final int x;
    private final int z;
    private final String serializedName;

    TablePart(int x, int z) {
        this.x = x;
        this.z = z;
        serializedName = name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String getSerializedName() {
        return serializedName;
    }

    public BlockPos origin(BlockPos pos) {
        return pos.offset(-x, 0, -z);
    }

    public BlockPos position(BlockPos origin) {
        return origin.offset(x, 0, z);
    }

    public static TablePart facingPlayer(Direction placement) {
        return switch (placement) {
            case NORTH -> X_MID_Z_MORE;
            case EAST -> X_LESS_Z_MID;
            case SOUTH -> X_MID_Z_LESS;
            case WEST -> X_MORE_Z_MID;
            default -> throw new IllegalArgumentException("Expected a horizontal placement direction");
        };
    }
}
