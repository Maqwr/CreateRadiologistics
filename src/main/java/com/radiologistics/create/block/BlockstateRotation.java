package com.radiologistics.create.block;

import net.minecraft.core.Direction;

public final class BlockstateRotation {
    private BlockstateRotation() {}

    public static int[] ofFacing(Direction facing) {
        return switch (facing) {
            case DOWN -> new int[]{180, 0};
            case NORTH -> new int[]{90, 0};
            case SOUTH -> new int[]{90, 180};
            case EAST -> new int[]{90, 90};
            case WEST -> new int[]{90, 270};
            default -> new int[]{0, 0};
        };
    }
}
