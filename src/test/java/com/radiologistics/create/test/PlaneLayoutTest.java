package com.radiologistics.create.test;

import com.radiologistics.create.ponder.PlaneLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class PlaneLayoutTest {
    @BeforeAll
    public static void bootstrap() {
        GraphLogicTest.initBootstrap();
    }

    private final Map<BlockState, String> names = new HashMap<>();
    private final Map<String, BlockState> states = new HashMap<>();
    private final PlaneLayout layout = new PlaneLayout((id, fallback) -> states.computeIfAbsent(id, name -> {
        BlockState state = mock(BlockState.class);
        if (name.equals("radiologistics:servo_bearing")) {
            when(state.hasProperty(BlockStateProperties.FACING)).thenReturn(true);
            when(state.setValue(eq(BlockStateProperties.FACING), any(Direction.class))).thenReturn(state);
        }
        names.put(state, name);
        return state;
    })).build();

    private static BlockPos mirror(BlockPos pos) {
        return new BlockPos(-pos.getX(), pos.getY(), pos.getZ());
    }

    private String name(Map<BlockPos, BlockState> blocks, BlockPos pos) {
        return names.get(blocks.get(pos));
    }

    @Test
    void bothSidesOfThePlaneAreTheSame() {
        Map<BlockPos, BlockState> all = layout.all();
        for (BlockPos pos : all.keySet()) {
            assertEquals(name(all, pos), name(all, mirror(pos)), "mirror of " + pos.toShortString());
        }
        assertEquals(mirrored(layout.leftAileron), layout.rightAileron.keySet());
        assertEquals(mirrored(layout.leftElevator), layout.rightElevator.keySet());
        assertEquals(mirror(PlaneLayout.LEFT_ELEVATOR), PlaneLayout.RIGHT_ELEVATOR);
        assertEquals(mirror(PlaneLayout.LEFT_AILERON), PlaneLayout.RIGHT_AILERON);
    }

    @Test
    void wingsLiftAndControlSurfacesAreSymmetricSails() {
        for (Map<BlockPos, BlockState> surface : layout.surfaces()) {
            assertFalse(surface.isEmpty());
            for (BlockPos pos : surface.keySet()) {
                assertTrue(name(surface, pos).endsWith("_symmetric_sail"), "control surface block at " + pos.toShortString());
            }
        }
        for (BlockPos pos : layout.frame.keySet()) {
            assertFalse(name(layout.frame, pos).contains("symmetric_sail"), "symmetric sails give no lift: " + pos.toShortString());
        }
    }

    @Test
    void everySurfaceHasItsOwnBearingAndGlueBox() {
        List<BlockPos> bearings = List.of(PlaneLayout.LEFT_AILERON, PlaneLayout.RIGHT_AILERON, PlaneLayout.LEFT_ELEVATOR, PlaneLayout.RIGHT_ELEVATOR, PlaneLayout.RUDDER);
        Set<BlockPos> used = new HashSet<>();
        for (int i = 0; i < bearings.size(); i++) {
            Map<BlockPos, BlockState> surface = layout.surfaces().get(i);
            assertEquals("radiologistics:servo_bearing", name(layout.frame, bearings.get(i)));
            assertTrue(surface.keySet().stream().anyMatch(bearings.get(i).relative(facing(bearings.get(i)))::equals), "a surface starts right in front of its bearing");
            PlaneLayout.Box box = PlaneLayout.box(surface);
            for (BlockPos pos : layout.all().keySet()) {
                boolean inside = pos.getX() >= box.from().getX() && pos.getX() <= box.to().getX()
                    && pos.getY() >= box.from().getY() && pos.getY() <= box.to().getY()
                    && pos.getZ() >= box.from().getZ() && pos.getZ() <= box.to().getZ();
                assertEquals(surface.containsKey(pos), inside, "the glue box of surface " + i + " holds only that surface: " + pos.toShortString());
            }
            for (BlockPos pos : surface.keySet()) {
                assertTrue(used.add(pos), "surfaces overlap at " + pos.toShortString());
                assertFalse(layout.frame.containsKey(pos), "surface inside the frame at " + pos.toShortString());
            }
        }
    }

    @Test
    void everyBearingHasATurningCogwheelBeside() {
        for (BlockPos bearing : List.of(PlaneLayout.LEFT_AILERON, PlaneLayout.RIGHT_AILERON, PlaneLayout.LEFT_ELEVATOR, PlaneLayout.RIGHT_ELEVATOR, PlaneLayout.RUDDER)) {
            boolean driven = false;
            for (BlockPos pos : BlockPos.betweenClosed(bearing.offset(-1, -1, -1), bearing.offset(1, 1, 1))) {
                if (pos.distManhattan(bearing) == 1 && layout.frame.containsKey(pos) && "create:cogwheel".equals(name(layout.frame, pos.immutable()))) {
                    assertEquals(-layout.rotation.get(bearing), layout.rotation.get(pos.immutable()), "meshed cogwheels turn opposite ways");
                    driven = true;
                }
            }
            assertTrue(driven, "nothing turns the bearing at " + bearing.toShortString());
        }
    }

    private static Direction facing(BlockPos bearing) {
        return bearing.getX() < 0 ? Direction.WEST : bearing.getX() > 0 ? Direction.EAST : Direction.UP;
    }

    private static Set<BlockPos> mirrored(Map<BlockPos, BlockState> blocks) {
        Set<BlockPos> result = new HashSet<>();
        blocks.keySet().forEach(pos -> result.add(mirror(pos)));
        return result;
    }
}
