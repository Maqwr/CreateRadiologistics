package com.radiologistics.create.block;

import com.radiologistics.create.registry.ModBlockEntities;
import com.radiologistics.create.registry.ModBlocks;
import dev.simulated_team.simulated.content.blocks.swivel_bearing.link_block.SwivelBearingPlateBlock;
import dev.simulated_team.simulated.content.blocks.swivel_bearing.link_block.SwivelBearingPlateBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class ServoBearingPlateBlock extends SwivelBearingPlateBlock {
    public ServoBearingPlateBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Class<SwivelBearingPlateBlockEntity> getBlockEntityClass() {
        return SwivelBearingPlateBlockEntity.class;
    }

    @Override
    @SuppressWarnings("unchecked")
    public BlockEntityType<? extends SwivelBearingPlateBlockEntity> getBlockEntityType() {
        return (BlockEntityType<? extends SwivelBearingPlateBlockEntity>) (BlockEntityType<?>) ModBlockEntities.SERVO_BEARING_PLATE.get();
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(ModBlocks.SERVO_BEARING.get());
    }
}
