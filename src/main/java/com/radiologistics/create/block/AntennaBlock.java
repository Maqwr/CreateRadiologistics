package com.radiologistics.create.block;

import com.radiologistics.create.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;

public class AntennaBlock extends BaseModuleBlock {
    private static final VoxelShape BASE_SHAPE = Shapes.or(
        Block.box(1.0, 0.0, 1.0, 15.0, 4.0, 15.0),
        Block.box(1.0, 4.0, 7.0, 15.0, 16.0, 9.0)
    );
    private static final VoxelShape SEGMENT_SHAPE = Block.box(1.0, 0.0, 7.0, 15.0, 16.0, 9.0);
    private static final VoxelShape BRANCH_Z_SHAPE = Block.box(1.0, 7.0, 0.0, 15.0, 9.0, 16.0);
    private static final VoxelShape BRANCH_X_SHAPE = Block.box(0.0, 7.0, 1.0, 16.0, 9.0, 15.0);
    public static final EnumProperty<AntennaSegmentType> TYPE = EnumProperty.create("type", AntennaSegmentType.class);
    public static final DirectionProperty ORIENT = DirectionProperty.create("orient", d -> d != Direction.DOWN);
    public static final BooleanProperty STEM = BooleanProperty.create("stem");

    public AntennaBlock(Properties properties) {
        super(properties, "antenna");
        this.registerDefaultState(this.stateDefinition.any().setValue(com.radiologistics.create.link.PortSocket.TUBE, false).setValue(TYPE, AntennaSegmentType.BASE).setValue(ORIENT, Direction.UP).setValue(STEM, false));
    }

    public static boolean isAntenna(BlockState state) {
        return state.getBlock() instanceof AntennaBlock;
    }

    public static Direction orientOf(BlockState state) {
        return state.hasProperty(ORIENT) ? state.getValue(ORIENT) : Direction.UP;
    }

    public static BlockPos parentOf(BlockGetter level, BlockPos pos, BlockState state) {
        Direction orient = orientOf(state);
        BlockPos parent = orient == Direction.UP ? pos.below() : pos.relative(orient.getOpposite());
        return isAntenna(level.getBlockState(parent)) ? parent : null;
    }

    public static boolean isChildOf(BlockGetter level, BlockPos child, BlockPos parent) {
        BlockState state = level.getBlockState(child);
        if (!isAntenna(state)) {
            return false;
        }
        Direction orient = orientOf(state);
        BlockPos expected = orient == Direction.UP ? child.below() : child.relative(orient.getOpposite());
        return expected.equals(parent);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AntennaBlockEntity(pos, state);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction face = context.getClickedFace();
        Direction orient = Direction.UP;
        if (!context.replacingClickedOnBlock() && face.getAxis().isHorizontal()
            && isAntenna(level.getBlockState(pos.relative(face.getOpposite())))) {
            orient = face;
        }
        return updateSegmentType(level, pos, this.defaultBlockState().setValue(ORIENT, orient));
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide() && !oldState.is(this)) {
            level.scheduleTick(pos, this, 1);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        super.tick(state, level, pos, random);
        if (AntennaBlockEntity.isBranchOverloaded(level, pos)) {
            level.destroyBlock(pos, true);
        }
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
        if (!level.isClientSide()) {
            if (orientOf(state) != Direction.UP && parentOf(level, pos, state) == null) {
                level.destroyBlock(pos, true);
                return;
            }
            BlockState newState = updateSegmentType(level, pos, state);
            if (newState != state) {
                level.setBlock(pos, newState, 3);
            }
        }
    }

    private BlockState updateSegmentType(Level level, BlockPos pos, BlockState state) {
        Direction orient = orientOf(state);
        BlockPos parent = parentOf(level, pos, state);
        boolean stem = false;
        if (parent != null) {
            Direction parentOrient = orientOf(level.getBlockState(parent));
            stem = orient == Direction.UP ? parentOrient != Direction.UP : parentOrient != orient;
        }
        state = state.setValue(STEM, stem);
        if (orient != Direction.UP) {
            boolean extended = isChildOf(level, pos.relative(orient), pos);
            return state.setValue(TYPE, extended ? AntennaSegmentType.MIDDLE : AntennaSegmentType.TOP);
        }
        boolean hasBelow = isAntenna(level.getBlockState(pos.below()));
        boolean hasAbove = isChildOf(level, pos.above(), pos);

        AntennaSegmentType type;
        if (!hasBelow) {
            type = AntennaSegmentType.BASE;
        } else if (hasAbove) {
            type = AntennaSegmentType.MIDDLE;
        } else {
            type = AntennaSegmentType.TOP;
        }
        return state.setValue(TYPE, type);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @org.jetbrains.annotations.Nullable net.minecraft.world.entity.LivingEntity placer, net.minecraft.world.item.ItemStack stack) {
        if (!level.isClientSide()) {
            BlockPos parentPos = parentOf(level, pos, state);
            if (parentPos != null) {
                if (placer instanceof net.minecraft.world.entity.player.Player player && AntennaBlockEntity.isBranchOverloaded(level, pos)) {
                    player.displayClientMessage(Component.translatable("message.radiologistics.antenna_branch_overloaded", AntennaBlockEntity.MAX_BRANCH_BLOCKS).withStyle(ChatFormatting.RED), true);
                }
                BlockPos targetPos = null;
                BlockEntity parentBE = level.getBlockEntity(parentPos);
                if (parentBE instanceof AntennaBlockEntity parentAntenna) {
                    targetPos = parentAntenna.getComputerPos();
                }
                BlockEntity be = level.getBlockEntity(pos);
                if (be instanceof AntennaBlockEntity thisAntenna) {
                    thisAntenna.setComputerPos(targetPos);
                    thisAntenna.setChanged();
                }
                return;
            }

            if (placer instanceof net.minecraft.server.level.ServerPlayer player) {
                BlockPos targetPos = com.radiologistics.create.network.PlayerLinkManager.getPendingLink(player.getUUID());
                BlockEntity targetBE = targetPos != null ? resolveBlockEntity(level, targetPos) : null;
                if (!(targetBE instanceof RadioTransmitterBlockEntity transmitter)) {
                    player.displayClientMessage(Component.translatable("message.radiologistics.link.placed_unlinked").withStyle(ChatFormatting.GRAY), true);
                    return;
                }
                double distance = MainComputerBlockEntity.getWorldPos(level, pos).distanceTo(MainComputerBlockEntity.getWorldPos(level, targetPos));
                if (distance > com.radiologistics.create.link.ModuleLink.MAX_RADIO_LENGTH) {
                    player.displayClientMessage(Component.translatable("message.radiologistics.link.too_long",
                        String.format(java.util.Locale.ROOT, "%.1f", distance), (int) com.radiologistics.create.link.ModuleLink.MAX_RADIO_LENGTH).withStyle(ChatFormatting.RED), true);
                    return;
                }
                transmitter.setLinkedAntennaPos(pos);
                if (level.getBlockEntity(pos) instanceof AntennaBlockEntity thisAntenna) {
                    thisAntenna.setComputerPos(targetPos);
                    thisAntenna.setChanged();
                }
                player.displayClientMessage(Component.literal("success").withStyle(ChatFormatting.GREEN), true);
                com.radiologistics.create.network.PlayerLinkManager.setPendingLink(player, null);
            }
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof AntennaBlockEntity antenna) {
                BlockPos targetPos = antenna.getComputerPos();
                if (targetPos != null && !isMoving && !level.isClientSide()) {
                    BlockEntity targetBE = level.getBlockEntity(targetPos);
                    if (targetBE instanceof RadioTransmitterBlockEntity transmitter) {
                        if (pos.equals(transmitter.getLinkedAntennaPos())) {
                            transmitter.setLinkedAntennaPos(null);
                        }
                    }
                }
            }
            super.onRemove(state, level, pos, newState, isMoving);
        }
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(TYPE, ORIENT, STEM, com.radiologistics.create.link.PortSocket.TUBE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction orient = orientOf(state);
        if (orient != Direction.UP) {
            return orient.getAxis() == Direction.Axis.Z ? BRANCH_Z_SHAPE : BRANCH_X_SHAPE;
        }
        if (state.getValue(TYPE) == AntennaSegmentType.BASE) {
            return BASE_SHAPE;
        }
        return SEGMENT_SHAPE;
    }

    public enum AntennaSegmentType implements StringRepresentable {
        BASE("base"),
        MIDDLE("middle"),
        TOP("top");

        private final String name;

        AntennaSegmentType(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }
    }
}
