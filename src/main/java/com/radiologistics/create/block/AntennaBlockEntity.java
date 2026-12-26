package com.radiologistics.create.block;

import com.radiologistics.create.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

public class AntennaBlockEntity extends BaseModuleBlockEntity {
    public static final int MAX_TREE_SIZE = 64;
    public static final int MAX_BRANCH_BLOCKS = 4;
    private static final int CACHE_TICKS = 20;
    private static final Direction[] GROWTH = {Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};

    private int cachedHeight = -1;
    private long cachedAt;

    public AntennaBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ANTENNA.get(), pos, state);
    }

    public int getAntennaHeight() {
        if (level == null) return 1;
        long now = level.getGameTime();
        if (cachedHeight < 0 || now - cachedAt >= CACHE_TICKS || now < cachedAt) {
            cachedHeight = computeAntennaHeight();
            cachedAt = now;
        }
        return cachedHeight;
    }

    private int computeAntennaHeight() {
        List<BlockPos> path = pathToRoot(worldPosition, p -> AntennaBlock.parentOf(level, p, level.getBlockState(p)), MAX_TREE_SIZE);
        int[] tree = measureTree(path.get(path.size() - 1), p -> childrenOf(level, p), MAX_TREE_SIZE);
        return effectiveHeight(tree[0], tree[1]);
    }

    public static List<BlockPos> childrenOf(BlockGetter level, BlockPos pos) {
        List<BlockPos> children = new ArrayList<>(GROWTH.length);
        for (Direction d : GROWTH) {
            BlockPos next = pos.relative(d);
            if (AntennaBlock.isChildOf(level, next, pos)) {
                children.add(next);
            }
        }
        return children;
    }

    public static boolean isBranchOverloaded(BlockGetter level, BlockPos pos) {
        List<BlockPos> path = pathToRoot(pos, p -> AntennaBlock.parentOf(level, p, level.getBlockState(p)), MAX_TREE_SIZE);
        BlockPos branch = branchRoot(path, p -> AntennaBlock.orientOf(level.getBlockState(p)) == Direction.UP);
        if (branch == null) {
            return false;
        }
        return measureTree(branch, p -> childrenOf(level, p), MAX_BRANCH_BLOCKS + 1)[0] > MAX_BRANCH_BLOCKS;
    }

    public static List<BlockPos> pathToRoot(BlockPos start, Function<BlockPos, BlockPos> parent, int cap) {
        List<BlockPos> path = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        BlockPos cursor = start;
        while (cursor != null && path.size() < cap && seen.add(cursor)) {
            path.add(cursor);
            cursor = parent.apply(cursor);
        }
        return path;
    }

    public static BlockPos branchRoot(List<BlockPos> pathToRoot, Predicate<BlockPos> vertical) {
        for (int i = pathToRoot.size() - 2; i >= 0; i--) {
            BlockPos pos = pathToRoot.get(i);
            if (!vertical.test(pos)) {
                return pos;
            }
        }
        return null;
    }

    public static int[] measureTree(BlockPos root, Function<BlockPos, List<BlockPos>> children, int cap) {
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        seen.add(root);
        queue.add(root);
        int minY = root.getY();
        int maxY = root.getY();
        while (!queue.isEmpty() && seen.size() < cap) {
            for (BlockPos child : children.apply(queue.poll())) {
                if (seen.size() >= cap) break;
                if (seen.add(child)) {
                    queue.add(child);
                    minY = Math.min(minY, child.getY());
                    maxY = Math.max(maxY, child.getY());
                }
            }
        }
        return new int[] {seen.size(), maxY - minY + 1};
    }

    public static int effectiveHeight(int blocks, int verticalSpan) {
        if (blocks <= 0) return 0;
        int span = Math.max(1, Math.min(verticalSpan, blocks));
        return span + (blocks - span) * 3 / 4;
    }
}
