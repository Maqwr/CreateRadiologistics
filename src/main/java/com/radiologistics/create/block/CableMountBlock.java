package com.radiologistics.create.block;

import com.radiologistics.create.link.ModuleLink;
import com.radiologistics.create.link.ModuleLinker;
import com.radiologistics.create.radio.RadioNetworkManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.SupportType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class CableMountBlock extends DirectionalBlock {
    public static final com.mojang.serialization.MapCodec<CableMountBlock> CODEC = simpleCodec(CableMountBlock::new);
    public static final double ANCHOR_HEIGHT = 6.0 / 16.0;
    private static final VoxelShape UP_SHAPE = Shapes.or(
        Block.box(5.0, 0.0, 5.0, 11.0, 1.0, 11.0),
        Block.box(7.0, 1.0, 7.0, 9.0, 5.0, 9.0),
        Block.box(6.0, 5.0, 6.0, 10.0, 7.0, 10.0)
    );

    public CableMountBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP));
    }

    @Override
    protected com.mojang.serialization.MapCodec<? extends DirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState().setValue(FACING, context.getClickedFace());
        return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        BlockPos support = pos.relative(facing.getOpposite());
        return level.getBlockState(support).isFaceSturdy(level, support, facing, SupportType.CENTER);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (direction == state.getValue(FACING).getOpposite() && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return BaseModuleBlock.rotateShape(UP_SHAPE, state.getValue(FACING));
    }

    public static Vec3 localAnchor(BlockPos pos, Direction facing) {
        double offset = ANCHOR_HEIGHT - 0.5;
        return Vec3.atCenterOf(pos).add(facing.getStepX() * offset, facing.getStepY() * offset, facing.getStepZ() * offset);
    }

    public static Vec3 worldAnchor(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        Direction facing = state.getBlock() instanceof CableMountBlock ? state.getValue(FACING) : Direction.UP;
        return com.radiologistics.create.compat.SableIntegrationHelper.projectOutOfSubLevel(level, localAnchor(pos, facing));
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide() && !movedByPiston && !com.radiologistics.create.Radiologistics.isServerStopping) {
            cutCablesThrough(level, pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    public static void cutCablesThrough(Level level, BlockPos mountPos) {
        for (MainComputerBlockEntity computer : new ArrayList<>(RadioNetworkManager.activeComputers)) {
            if (computer.getLevel() != level) {
                continue;
            }
            List<BlockPos> cut = new ArrayList<>();
            for (Map.Entry<BlockPos, ModuleLink> entry : computer.getPhysicalLinks().entrySet()) {
                if (entry.getValue().passesThrough(mountPos)) {
                    cut.add(entry.getKey());
                }
            }
            for (BlockPos modulePos : cut) {
                ModuleLink removed = ModuleLinker.disconnect(level, computer, modulePos, null);
                computer.dropCable(mountPos, removed);
            }
            if (!cut.isEmpty()) {
                level.playSound(null, mountPos, com.radiologistics.create.registry.ModSounds.CABLE_UNPLUG.get(), net.minecraft.sounds.SoundSource.BLOCKS, 0.8f, 1.0f);
            }
        }
    }
}
