package com.radiologistics.create.block;

import com.radiologistics.create.link.PortSocket;
import com.radiologistics.create.link.ScreenGroups;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class ScreenBlock extends BaseModuleBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty UP = BlockStateProperties.UP;
    public static final BooleanProperty DOWN = BlockStateProperties.DOWN;
    public static final BooleanProperty LEFT = BooleanProperty.create("left");
    public static final BooleanProperty RIGHT = BooleanProperty.create("right");
    private static final VoxelShape GLASS_X = Block.box(0.0, 0.0, 7.0, 16.0, 16.0, 9.0);
    private static final VoxelShape GLASS_Z = Block.box(7.0, 0.0, 0.0, 9.0, 16.0, 16.0);
    private static final VoxelShape STAND_X = Shapes.or(GLASS_X, Block.box(0.0, 0.0, 6.0, 16.0, 2.0, 10.0));
    private static final VoxelShape STAND_Z = Shapes.or(GLASS_Z, Block.box(6.0, 0.0, 0.0, 10.0, 2.0, 16.0));

    public ScreenBlock(Properties properties) {
        super(properties, "screen");
        this.registerDefaultState(this.stateDefinition.any()
            .setValue(PortSocket.TUBE, false)
            .setValue(FACING, Direction.NORTH)
            .setValue(UP, false)
            .setValue(DOWN, false)
            .setValue(LEFT, false)
            .setValue(RIGHT, false));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockState against = context.getLevel().getBlockState(context.getClickedPos().relative(context.getClickedFace().getOpposite()));
        if (!context.isSecondaryUseActive() && against.is(this) && context.getClickedFace().getAxis() != against.getValue(FACING).getAxis()) {
            facing = against.getValue(FACING);
        }
        return this.defaultBlockState().setValue(FACING, facing);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PortSocket.TUBE, UP, DOWN, LEFT, RIGHT);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        if (mirror == Mirror.NONE) {
            return state;
        }
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)))
            .setValue(LEFT, state.getValue(RIGHT))
            .setValue(RIGHT, state.getValue(LEFT));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ScreenBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        return (lvl, pos, st, be) -> {
            if (be instanceof ScreenBlockEntity screen) {
                screen.tick();
            }
        };
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide() && !movedByPiston && (!oldState.is(this) || oldState.getValue(FACING) != state.getValue(FACING))) {
            ScreenGroups.refresh(level, pos);
        }
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide() && placer instanceof ServerPlayer player && level.getBlockEntity(pos) instanceof ScreenBlockEntity screen) {
            screen.announceTo(player);
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        super.onRemove(state, level, pos, newState, isMoving);
        if (!level.isClientSide() && !isMoving && !com.radiologistics.create.Radiologistics.isServerStopping
            && (!newState.is(this) || newState.getValue(FACING) != state.getValue(FACING))) {
            ScreenGroups.refreshAround(level, pos, state.getValue(FACING));
        }
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        boolean alongX = state.getValue(FACING).getAxis() == Direction.Axis.Z;
        if (state.getValue(DOWN)) {
            return alongX ? GLASS_X : GLASS_Z;
        }
        return alongX ? STAND_X : STAND_Z;
    }
}
