package com.radiologistics.create.block;

import com.radiologistics.create.registry.ModBlockEntities;
import dev.simulated_team.simulated.content.blocks.swivel_bearing.SwivelBearingBlock;
import dev.simulated_team.simulated.content.blocks.swivel_bearing.SwivelBearingBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

public class ServoBearingBlock extends SwivelBearingBlock {
    public ServoBearingBlock(Properties properties) {
        super(properties);
    }

    @SuppressWarnings("unchecked")
    @Override
    public Class<SwivelBearingBlockEntity> getBlockEntityClass() {
        return (Class<SwivelBearingBlockEntity>) (Class<?>) ServoBearingBlockEntity.class;
    }

    @Override
    @SuppressWarnings("unchecked")
    public BlockEntityType<? extends SwivelBearingBlockEntity> getBlockEntityType() {
        return (BlockEntityType<? extends SwivelBearingBlockEntity>) (BlockEntityType<?>) ModBlockEntities.SERVO_BEARING.get();
    }

    @Override
    public boolean hasShaftTowards(net.minecraft.world.level.LevelReader world, net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state, net.minecraft.core.Direction face) {
        return face.getAxis() == state.getValue(FACING).getAxis();
    }

    @Override
    public void onRemove(net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            if (!isMoving) {
                net.minecraft.world.level.block.entity.BlockEntity be = level.getBlockEntity(pos);
                if (be instanceof ServoBearingBlockEntity servo) {
                    net.minecraft.core.BlockPos compPos = servo.getComputerPos();
                    if (compPos != null && level.isLoaded(compPos)) {
                        net.minecraft.world.level.block.entity.BlockEntity compBe = level.getBlockEntity(compPos);
                        if (compBe instanceof MainComputerBlockEntity computer) {
                            computer.unlinkModule("servo_bearing", pos);
                        }
                    }
                }
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }
}
