package com.radiologistics.create.block;

import net.minecraft.core.BlockPos;

public interface IServoBearing extends IComputerLinkable {
    BlockPos getComputerPos();
    void setComputerPos(BlockPos pos);
    void setTargetAngleFromComputer(double angle);
    double getTargetAngleFromComputer();
    double getActualCurrentAngle();
    boolean isAssembled();
    boolean isRemoved();
}
