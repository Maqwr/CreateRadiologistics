package com.radiologistics.create.compat;

import com.radiologistics.create.block.ServoBearingBlock;
import com.radiologistics.create.block.ServoBearingBlockEntity;
import com.radiologistics.create.block.ServoBearingPlateBlock;
import com.radiologistics.create.registry.ModBlockEntities;
import com.radiologistics.create.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;

public class SimulatedCompat {
    private static Boolean isSimulatedLoaded = null;

    public static boolean isLoaded() {
        if (isSimulatedLoaded == null) {
            try {
                if (ModList.get() != null) {
                    isSimulatedLoaded = ModList.get().isLoaded("simulated");
                } else {
                    isSimulatedLoaded = checkClassExists();
                }
            } catch (Throwable t) {
                isSimulatedLoaded = checkClassExists();
            }
        }
        return isSimulatedLoaded;
    }

    private static boolean checkClassExists() {
        try {
            Class.forName("dev.simulated_team.simulated.content.blocks.swivel_bearing.SwivelBearingBlock", false, SimulatedCompat.class.getClassLoader());
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static Block createServoBearingBlock() {
        if (!isLoaded()) {
            return new Block(BlockBehaviour.Properties.of()
                .strength(3.0f)
                .requiresCorrectToolForDrops()
                .noOcclusion());
        }
        return Impl.createServoBearingBlock();
    }

    public static Block createServoBearingPlateBlock() {
        if (!isLoaded()) {
            return new Block(BlockBehaviour.Properties.of()
                .strength(3.0f)
                .requiresCorrectToolForDrops()
                .noOcclusion());
        }
        return Impl.createServoBearingPlateBlock();
    }

    public static BlockEntityType<?> createServoBearingBEType() {
        if (!isLoaded()) {
            return BlockEntityType.Builder.of(DummyBE::new, ModBlocks.SERVO_BEARING.get()).build(null);
        }
        return Impl.createServoBearingBEType();
    }

    public static BlockEntityType<?> createServoBearingPlateBEType() {
        if (!isLoaded()) {
            return BlockEntityType.Builder.of(DummyBE::new, ModBlocks.SERVO_BEARING_PLATE.get()).build(null);
        }
        return Impl.createServoBearingPlateBEType();
    }

    public static class DummyBE extends BlockEntity {
        public DummyBE(BlockPos pos, BlockState state) {
            super(ModBlockEntities.SERVO_BEARING.get(), pos, state);
        }
    }

    private static class Impl {
        static Block createServoBearingBlock() {
            return new ServoBearingBlock(BlockBehaviour.Properties.of()
                .strength(3.0f)
                .requiresCorrectToolForDrops()
                .noOcclusion());
        }

        static Block createServoBearingPlateBlock() {
            return new ServoBearingPlateBlock(BlockBehaviour.Properties.of()
                .strength(3.0f)
                .requiresCorrectToolForDrops()
                .noOcclusion());
        }

        static BlockEntityType<?> createServoBearingBEType() {
            return BlockEntityType.Builder.of(ServoBearingBlockEntity::new, ModBlocks.SERVO_BEARING.get()).build(null);
        }

        static BlockEntityType<?> createServoBearingPlateBEType() {
            return BlockEntityType.Builder.of(
                (pos, state) -> new dev.simulated_team.simulated.content.blocks.swivel_bearing.link_block.SwivelBearingPlateBlockEntity(
                    (BlockEntityType<? extends dev.simulated_team.simulated.content.blocks.swivel_bearing.link_block.SwivelBearingPlateBlockEntity>) (BlockEntityType<?>) ModBlockEntities.SERVO_BEARING_PLATE.get(),
                    pos,
                    state
                ),
                ModBlocks.SERVO_BEARING_PLATE.get()
            ).build(null);
        }
    }
}
