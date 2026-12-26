package com.radiologistics.create.test;

import com.radiologistics.create.block.AntennaBlockEntity;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class AntennaTreeTest {
    private static Function<BlockPos, List<BlockPos>> fromMap(Map<BlockPos, List<BlockPos>> tree) {
        return pos -> tree.getOrDefault(pos, List.of());
    }

    @Test
    public void verticalTowersKeepTheirHeight() {
        for (int h = 1; h <= 20; h++) {
            assertEquals(h, AntennaBlockEntity.effectiveHeight(h, h));
        }
        assertEquals(0, AntennaBlockEntity.effectiveHeight(0, 0));
    }

    @Test
    public void branchBlocksCountThreeQuarters() {
        assertEquals(3 + 4, AntennaBlockEntity.effectiveHeight(9, 3));
        assertEquals(1 + 3, AntennaBlockEntity.effectiveHeight(5, 1));
        assertTrue(AntennaBlockEntity.effectiveHeight(9, 3) < AntennaBlockEntity.effectiveHeight(9, 9));
        assertTrue(AntennaBlockEntity.effectiveHeight(9, 3) > AntennaBlockEntity.effectiveHeight(3, 3));
    }

    @Test
    public void treeWithBranchesIsMeasured() {
        Map<BlockPos, List<BlockPos>> tree = new HashMap<>();
        BlockPos base = new BlockPos(0, 64, 0);
        tree.put(base, List.of(base.above()));
        tree.put(base.above(), List.of(base.above(2)));
        tree.put(base.above(2), List.of(base.above(2).north(), base.above(2).east()));
        tree.put(base.above(2).north(), List.of(base.above(2).north(2)));
        tree.put(base.above(2).east(), List.of(base.above(3).east()));
        int[] measured = AntennaBlockEntity.measureTree(base, fromMap(tree), 64);
        assertArrayEquals(new int[] {7, 4}, measured);
        assertEquals(4 + 2, AntennaBlockEntity.effectiveHeight(measured[0], measured[1]));
    }

    @Test
    public void measuringStopsAtTheCapAndSurvivesLoops() {
        int[] endless = AntennaBlockEntity.measureTree(BlockPos.ZERO, pos -> List.of(pos.north()), 64);
        assertEquals(64, endless[0]);
        int[] loop = AntennaBlockEntity.measureTree(BlockPos.ZERO, pos -> List.of(pos.north(), pos.south()), 64);
        assertEquals(64, loop[0]);
        Map<BlockPos, List<BlockPos>> ring = new HashMap<>();
        ring.put(BlockPos.ZERO, List.of(BlockPos.ZERO.east()));
        ring.put(BlockPos.ZERO.east(), List.of(BlockPos.ZERO));
        assertArrayEquals(new int[] {2, 1}, AntennaBlockEntity.measureTree(BlockPos.ZERO, fromMap(ring), 64));
    }

    @Test
    public void branchRootIsTheFirstBlockOffTheTrunk() {
        BlockPos base = new BlockPos(0, 64, 0);
        Map<BlockPos, BlockPos> parent = new HashMap<>();
        Set<BlockPos> vertical = new HashSet<>();
        vertical.add(base);
        BlockPos mast = base.above();
        parent.put(mast, base);
        vertical.add(mast);
        BlockPos arm = mast.north();
        parent.put(arm, mast);
        BlockPos armTip = arm.north();
        parent.put(armTip, arm);
        BlockPos onArm = armTip.above();
        parent.put(onArm, armTip);
        vertical.add(onArm);
        Function<BlockPos, BlockPos> up = parent::get;
        assertEquals(List.of(mast, base), AntennaBlockEntity.pathToRoot(mast, up, 64));
        assertNull(AntennaBlockEntity.branchRoot(AntennaBlockEntity.pathToRoot(mast, up, 64), vertical::contains));
        assertNull(AntennaBlockEntity.branchRoot(AntennaBlockEntity.pathToRoot(base, up, 64), vertical::contains));
        assertEquals(arm, AntennaBlockEntity.branchRoot(AntennaBlockEntity.pathToRoot(armTip, up, 64), vertical::contains));
        assertEquals(arm, AntennaBlockEntity.branchRoot(AntennaBlockEntity.pathToRoot(onArm, up, 64), vertical::contains));
    }

    @Test
    public void branchesAreLimited() {
        BlockPos start = new BlockPos(1, 64, 0);
        int cap = AntennaBlockEntity.MAX_BRANCH_BLOCKS + 1;
        for (int length = 1; length <= 8; length++) {
            final int n = length;
            int[] measured = AntennaBlockEntity.measureTree(start, pos -> pos.getX() < n ? List.of(pos.east()) : List.of(), cap);
            assertEquals(Math.min(length, cap), measured[0]);
            assertEquals(length > AntennaBlockEntity.MAX_BRANCH_BLOCKS, measured[0] > AntennaBlockEntity.MAX_BRANCH_BLOCKS);
        }
    }

    @Test
    public void parentWalkSurvivesLoops() {
        Map<BlockPos, BlockPos> parent = new HashMap<>();
        parent.put(BlockPos.ZERO, BlockPos.ZERO.east());
        parent.put(BlockPos.ZERO.east(), BlockPos.ZERO);
        assertEquals(2, AntennaBlockEntity.pathToRoot(BlockPos.ZERO, parent::get, 64).size());
        assertEquals(64, AntennaBlockEntity.pathToRoot(BlockPos.ZERO, pos -> pos.north(), 64).size());
    }
}
