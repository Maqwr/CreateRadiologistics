package com.radiologistics.create.registry;

import com.radiologistics.create.Radiologistics;
import com.radiologistics.create.block.MainComputerBlock;
import com.radiologistics.create.block.RadioTransmitterBlock;
import com.radiologistics.create.block.RedstoneLinkModuleBlock;
import com.radiologistics.create.block.MemoryModuleBlock;
import com.radiologistics.create.block.GyroscopeSensorBlock;
import com.radiologistics.create.block.AntennaBlock;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Radiologistics.MODID);

    public static final DeferredBlock<Block> MAIN_COMPUTER = BLOCKS.register("main_computer",
        () -> new MainComputerBlock(BlockBehaviour.Properties.of()
            .strength(3.0f)
            .requiresCorrectToolForDrops()
            .noOcclusion()));

    public static final DeferredBlock<Block> RADIO_TRANSMITTER = BLOCKS.register("radio_transmitter",
        () -> new RadioTransmitterBlock(BlockBehaviour.Properties.of()
            .strength(3.0f)
            .requiresCorrectToolForDrops()
            .noOcclusion()));

    public static final DeferredBlock<Block> REDSTONE_LINK_MODULE = BLOCKS.register("redstone_link_module",
        () -> new RedstoneLinkModuleBlock(BlockBehaviour.Properties.of()
            .strength(3.0f)
            .requiresCorrectToolForDrops()
            .noOcclusion()));

    public static final DeferredBlock<Block> MEMORY_MODULE = BLOCKS.register("memory_module",
        () -> new MemoryModuleBlock(BlockBehaviour.Properties.of()
            .strength(3.0f)
            .requiresCorrectToolForDrops()
            .noOcclusion()));

    public static final DeferredBlock<Block> GYROSCOPE_SENSOR = BLOCKS.register("gyroscope_sensor",
        () -> new GyroscopeSensorBlock(BlockBehaviour.Properties.of()
            .strength(3.0f)
            .requiresCorrectToolForDrops()
            .noOcclusion()));

    public static final DeferredBlock<Block> ANTENNA = BLOCKS.register("antenna",
        () -> new AntennaBlock(BlockBehaviour.Properties.of()
            .strength(3.0f)
            .requiresCorrectToolForDrops()
            .noOcclusion()));

    public static final DeferredBlock<Block> JAMMER = BLOCKS.register("jammer",
        () -> new com.radiologistics.create.block.JammerBlock(BlockBehaviour.Properties.of()
            .strength(3.0f)
            .requiresCorrectToolForDrops()
            .noOcclusion()));

    public static final DeferredBlock<Block> AUDIO_MODULE = BLOCKS.register("audio_module",
        () -> new com.radiologistics.create.block.AudioModuleBlock(BlockBehaviour.Properties.of()
            .strength(3.0f)
            .requiresCorrectToolForDrops()
            .noOcclusion()));

    public static final DeferredBlock<Block> TRANSPARENT_SCREEN = BLOCKS.register("transparent_screen",
        () -> new com.radiologistics.create.block.ScreenBlock(BlockBehaviour.Properties.of()
            .strength(3.0f)
            .requiresCorrectToolForDrops()
            .noOcclusion()));

    public static final DeferredBlock<Block> SERVO_MOTOR = BLOCKS.register("servo_motor",
        () -> new com.radiologistics.create.block.ServoMotorBlock(BlockBehaviour.Properties.of()
            .strength(3.0f)
            .requiresCorrectToolForDrops()
            .noOcclusion()));

    public static final DeferredBlock<Block> SERVO_MOTOR_COG = BLOCKS.register("servo_motor_cog",
        () -> new com.radiologistics.create.block.ServoMotorCogBlock(BlockBehaviour.Properties.of()
            .strength(3.0f)
            .requiresCorrectToolForDrops()
            .noOcclusion()));

    public static final DeferredBlock<Block> SMART_OPTICAL_SENSOR = BLOCKS.register("smart_optical_sensor",
        () -> new com.radiologistics.create.block.SmartOpticalSensorBlock(BlockBehaviour.Properties.of()
            .strength(3.0f)
            .requiresCorrectToolForDrops()
            .noOcclusion()));

    public static final DeferredBlock<Block> CABLE_MOUNT = BLOCKS.register("cable_mount",
        () -> new com.radiologistics.create.block.CableMountBlock(BlockBehaviour.Properties.of()
            .strength(1.0f)
            .sound(net.minecraft.world.level.block.SoundType.COPPER)
            .noOcclusion()
            .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));

    public static final DeferredBlock<Block> SERVO_BEARING = BLOCKS.register("servo_bearing",
        com.radiologistics.create.compat.SimulatedCompat::createServoBearingBlock);

    public static final DeferredBlock<Block> SERVO_BEARING_PLATE = BLOCKS.register("servo_bearing_plate",
        com.radiologistics.create.compat.SimulatedCompat::createServoBearingPlateBlock);
}
