package com.radiologistics.create.link;

import com.radiologistics.create.block.BaseModuleBlock;
import com.radiologistics.create.block.MainComputerBlockEntity;
import com.radiologistics.create.block.ScreenBlock;
import com.radiologistics.create.block.ScreenBlockEntity;
import com.radiologistics.create.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ScreenGroups {
    private static final int MAX_CELLS = 4096;
    private static final int UPDATE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static boolean updating;

    private record Owner(BlockPos pos, MainComputerBlockEntity computer, int index) {
    }

    private ScreenGroups() {
    }

    public static boolean isScreen(BlockState state) {
        return state.getBlock() instanceof ScreenBlock;
    }

    public static boolean isMain(BlockState state) {
        return !state.getValue(ScreenBlock.DOWN) && !state.getValue(ScreenBlock.RIGHT);
    }

    public static Direction right(BlockState state) {
        return state.getValue(ScreenBlock.FACING).getClockWise();
    }

    public static BlockPos targetOf(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!isScreen(state) || isMain(state)) {
            return pos;
        }
        BlockPos bottom = walk(level, pos, Direction.DOWN, ScreenBlock.DOWN);
        return walk(level, bottom, right(state), ScreenBlock.RIGHT);
    }

    public static int width(BlockGetter level, BlockPos main) {
        BlockState state = level.getBlockState(main);
        return isScreen(state) ? walk(level, main, right(state).getOpposite(), ScreenBlock.LEFT).distManhattan(main) + 1 : 1;
    }

    public static int height(BlockGetter level, BlockPos main) {
        return isScreen(level.getBlockState(main)) ? walk(level, main, Direction.UP, ScreenBlock.UP).distManhattan(main) + 1 : 1;
    }

    public static AABB bounds(BlockGetter level, BlockPos main) {
        BlockState state = level.getBlockState(main);
        if (!isScreen(state)) {
            return new AABB(main);
        }
        BlockPos far = main.relative(right(state).getOpposite(), width(level, main) - 1).above(height(level, main) - 1);
        return new AABB(main).minmax(new AABB(far));
    }

    private static BlockPos walk(BlockGetter level, BlockPos from, Direction direction, BooleanProperty joined) {
        Direction facing = level.getBlockState(from).getValue(ScreenBlock.FACING);
        BlockPos pos = from;
        for (int i = 0; i < MAX_CELLS; i++) {
            if (!level.getBlockState(pos).getValue(joined)) {
                return pos;
            }
            BlockPos next = pos.relative(direction);
            if (!matches(level.getBlockState(next), facing)) {
                return pos;
            }
            pos = next;
        }
        return pos;
    }

    private static boolean matches(BlockState state, Direction facing) {
        return isScreen(state) && state.getValue(ScreenBlock.FACING) == facing;
    }

    public static boolean fits(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!isScreen(state)) {
            return true;
        }
        Direction right = right(state);
        return fits(level, pos, state, Direction.UP, ScreenBlock.UP, ScreenBlock.DOWN)
            && fits(level, pos, state, Direction.DOWN, ScreenBlock.DOWN, ScreenBlock.UP)
            && fits(level, pos, state, right, ScreenBlock.RIGHT, ScreenBlock.LEFT)
            && fits(level, pos, state, right.getOpposite(), ScreenBlock.LEFT, ScreenBlock.RIGHT);
    }

    private static boolean fits(Level level, BlockPos pos, BlockState state, Direction side, BooleanProperty own, BooleanProperty other) {
        BlockPos next = pos.relative(side);
        if (!level.isLoaded(next)) {
            return true;
        }
        BlockState neighbour = level.getBlockState(next);
        boolean joined = matches(neighbour, state.getValue(ScreenBlock.FACING)) && neighbour.getValue(other);
        return joined == state.getValue(own);
    }

    public static boolean refresh(Level level, BlockPos seed) {
        if (updating || level.isClientSide()) {
            return true;
        }
        BlockState state = level.getBlockState(seed);
        if (!isScreen(state)) {
            return true;
        }
        Direction facing = state.getValue(ScreenBlock.FACING);
        Map<ScreenLayout.Cell, BlockPos> region = region(level, seed, facing);
        if (region == null) {
            return false;
        }
        updating = true;
        try {
            for (ScreenLayout.Panel panel : ScreenLayout.split(region.keySet())) {
                join(level, region, panel);
            }
        } finally {
            updating = false;
        }
        return true;
    }

    public static void refreshAround(Level level, BlockPos pos, Direction facing) {
        for (Direction side : List.of(Direction.UP, Direction.DOWN, facing.getClockWise(), facing.getCounterClockWise())) {
            BlockPos next = pos.relative(side);
            if (level.isLoaded(next) && matches(level.getBlockState(next), facing)) {
                refresh(level, next);
            }
        }
    }

    @Nullable
    private static Map<ScreenLayout.Cell, BlockPos> region(Level level, BlockPos seed, Direction facing) {
        Direction right = facing.getClockWise();
        Map<ScreenLayout.Cell, BlockPos> region = new HashMap<>();
        Deque<ScreenLayout.Cell> queue = new ArrayDeque<>();
        ScreenLayout.Cell start = new ScreenLayout.Cell(0, 0);
        region.put(start, seed.immutable());
        queue.add(start);
        while (!queue.isEmpty()) {
            ScreenLayout.Cell cell = queue.poll();
            BlockPos pos = region.get(cell);
            if (level.getBlockEntity(pos) instanceof ScreenBlockEntity screen && screen.getComputerPos() != null
                && !level.isLoaded(screen.getComputerPos()) && BaseModuleBlock.resolveBlockEntity(level, screen.getComputerPos()) == null) {
                return null;
            }
            for (int side = 0; side < 4; side++) {
                int stepRight = side == 0 ? 1 : side == 1 ? -1 : 0;
                int stepUp = side == 2 ? 1 : side == 3 ? -1 : 0;
                ScreenLayout.Cell next = new ScreenLayout.Cell(cell.right() + stepRight, cell.up() + stepUp);
                if (region.containsKey(next)) {
                    continue;
                }
                BlockPos nextPos = pos.relative(right, stepRight).above(stepUp);
                if (!level.isLoaded(nextPos)) {
                    return null;
                }
                if (matches(level.getBlockState(nextPos), facing)) {
                    if (region.size() >= MAX_CELLS) {
                        return null;
                    }
                    region.put(next, nextPos.immutable());
                    queue.add(next);
                }
            }
        }
        return region;
    }

    private static void join(Level level, Map<ScreenLayout.Cell, BlockPos> region, ScreenLayout.Panel panel) {
        BlockPos main = region.get(panel.main());
        Owner owner = null;
        List<Owner> others = new ArrayList<>();
        int tubes = 0;
        for (ScreenLayout.Cell cell : panel.cells()) {
            BlockPos pos = region.get(cell);
            if (PortSocket.hasTube(level.getBlockState(pos))) {
                tubes++;
            }
            Owner candidate = owner(level, pos);
            if (candidate == null) {
                continue;
            }
            if (owner == null || !owner.pos().equals(main) && candidate.index() < owner.index()) {
                if (owner != null) {
                    others.add(owner);
                }
                owner = candidate;
            } else {
                others.add(candidate);
            }
        }
        for (Owner other : others) {
            other.computer().dropCable(main, ModuleLinker.disconnect(level, other.computer(), other.pos(), null));
        }
        ModuleLink link = owner == null ? null : owner.computer().getPhysicalLink(owner.pos());
        boolean tube = tubes > 0 && (link == null || !link.isCable());
        for (ScreenLayout.Cell cell : panel.cells()) {
            BlockPos pos = region.get(cell);
            BlockState state = level.getBlockState(pos);
            BlockState joined = state
                .setValue(ScreenBlock.UP, panel.joins(cell, 0, 1))
                .setValue(ScreenBlock.DOWN, panel.joins(cell, 0, -1))
                .setValue(ScreenBlock.RIGHT, panel.joins(cell, 1, 0))
                .setValue(ScreenBlock.LEFT, panel.joins(cell, -1, 0))
                .setValue(PortSocket.TUBE, tube && pos.equals(main));
            if (joined != state) {
                level.setBlock(pos, joined, UPDATE_FLAGS);
            }
        }
        if (owner != null && !owner.pos().equals(main)) {
            moveLink(level, owner, main);
        }
        int spare = tubes - (tube ? 1 : 0);
        if (spare > 0) {
            Block.popResource(level, main, new ItemStack(ModItems.VACUUM_TUBE.get(), spare));
        }
    }

    @Nullable
    private static Owner owner(Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof ScreenBlockEntity screen) || screen.getComputerPos() == null
            || !(BaseModuleBlock.resolveBlockEntity(level, screen.getComputerPos()) instanceof MainComputerBlockEntity computer)) {
            return null;
        }
        for (Map.Entry<String, BlockPos> entry : computer.getLinkedModules().entrySet()) {
            if (entry.getKey().startsWith("screen_") && pos.equals(entry.getValue())) {
                return new Owner(pos, computer, Integer.parseInt(entry.getKey().substring("screen_".length())));
            }
        }
        return null;
    }

    private static void moveLink(Level level, Owner owner, BlockPos main) {
        MainComputerBlockEntity computer = owner.computer();
        String picture = "[]";
        if (level.getBlockEntity(owner.pos()) instanceof ScreenBlockEntity old) {
            picture = old.getGizmosJson();
            old.setComputerPos(null);
            old.setGizmosJson("[]");
            old.setChanged();
            level.sendBlockUpdated(owner.pos(), old.getBlockState(), old.getBlockState(), Block.UPDATE_CLIENTS);
        }
        if (level.getBlockEntity(main) instanceof ScreenBlockEntity screen) {
            screen.setComputerPos(computer.getBlockPos());
            screen.setGizmosJson(picture);
            screen.setChanged();
            level.sendBlockUpdated(main, screen.getBlockState(), screen.getBlockState(), Block.UPDATE_CLIENTS);
        }
        computer.relocateLinks(computer.getBlockPos(), Map.of(owner.pos(), main.immutable()));
    }

    public static void turn(Level level, BlockPos pos) {
        if (level.isClientSide()) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        BlockPos main = targetOf(level, pos);
        int width = width(level, main);
        int height = height(level, main);
        Direction facing = state.getValue(ScreenBlock.FACING);
        Direction left = right(state).getOpposite();
        Direction next = width * height > 1 ? facing.getOpposite() : facing.getClockWise();
        List<BlockPos> members = new ArrayList<>();
        for (int up = 0; up < height; up++) {
            for (int i = 0; i < width; i++) {
                members.add(main.relative(left, i).above(up).immutable());
            }
        }
        updating = true;
        try {
            for (BlockPos member : members) {
                BlockState old = level.getBlockState(member);
                level.setBlock(member, old.setValue(ScreenBlock.FACING, next)
                    .setValue(ScreenBlock.LEFT, old.getValue(ScreenBlock.RIGHT))
                    .setValue(ScreenBlock.RIGHT, old.getValue(ScreenBlock.LEFT)), UPDATE_FLAGS);
            }
        } finally {
            updating = false;
        }
        for (BlockPos member : members) {
            refreshAround(level, member, facing);
        }
        refresh(level, main);
        level.updateNeighborsAt(main, state.getBlock());
        level.playSound(null, pos, SoundEvents.ITEM_FRAME_ROTATE_ITEM, SoundSource.BLOCKS, 1.0f, 1.0f);
    }
}
