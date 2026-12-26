package com.radiologistics.create.test;

import com.radiologistics.create.block.BaseModuleBlock;
import com.radiologistics.create.block.GyroscopeSensorBlockEntity;
import com.radiologistics.create.block.MainComputerBlockEntity;
import com.radiologistics.create.link.LinkActivityTracker;
import com.radiologistics.create.link.LinkGeometry;
import com.radiologistics.create.link.LinkPorts;
import com.radiologistics.create.link.LinkRelocation;
import net.minecraft.core.Direction;
import com.radiologistics.create.link.ModuleLink;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class ModuleLinkTest {
    @BeforeAll
    public static void bootstrap() {
        GraphLogicTest.initBootstrap();
    }

    private static final BlockPos COMPUTER = new BlockPos(100, 64, -40);

    @Test
    public void linksFollowModulesCarriedIntoAnotherSubLevel() {
        BlockPos rollBearing = new BlockPos(106, 67, -36);
        BlockPos gyro = new BlockPos(104, 70, -36);
        BlockPos screen = new BlockPos(107, 67, -45);
        BlockPos plot = new BlockPos(20_000_000, 100, 20_000_000);
        Map<BlockPos, BlockPos> moved = LinkRelocation.moves(List.of(rollBearing, gyro), pos -> pos.offset(plot));
        assertEquals(rollBearing.offset(plot), LinkRelocation.relocate(rollBearing, COMPUTER, COMPUTER, moved), "a module carried by a bearing keeps its link");
        assertEquals(gyro.offset(plot), LinkRelocation.relocate(gyro, COMPUTER, COMPUTER, moved));
        assertEquals(screen, LinkRelocation.relocate(screen, COMPUTER, COMPUTER, moved), "modules left behind keep their place");

        BlockPos newComputer = COMPUTER.offset(plot);
        Map<BlockPos, BlockPos> computerMoved = LinkRelocation.moves(List.of(COMPUTER, gyro), pos -> pos.offset(plot));
        BlockPos loadedScreen = newComputer.offset(screen.subtract(COMPUTER));
        BlockPos loadedGyro = newComputer.offset(gyro.subtract(COMPUTER));
        assertEquals(screen, LinkRelocation.relocate(loadedScreen, COMPUTER, newComputer, computerMoved), "a carried computer still finds the modules it left behind");
        assertEquals(gyro.offset(plot), LinkRelocation.relocate(loadedGyro, COMPUTER, newComputer, computerMoved), "and the modules that travel with it");
        assertTrue(LinkRelocation.moves(List.of(screen), pos -> pos).isEmpty(), "blocks that stay put are not moves");
    }

    @Test
    public void pairedHelmetsFollowTheirComputer() {
        BlockPos moved = COMPUTER.offset(20_000_000, 100, 20_000_000);
        CompoundTag helmet = new CompoundTag();
        helmet.putLong("LinkedComputer", COMPUTER.asLong());
        assertFalse(LinkRelocation.relocateItem(helmet, Map.of(COMPUTER.above(), moved.above())), "another block moved");
        assertTrue(LinkRelocation.relocateItem(helmet, Map.of(COMPUTER, moved)));
        assertEquals(moved, BlockPos.of(helmet.getLong("LinkedComputer")));
        assertFalse(LinkRelocation.relocateItem(new CompoundTag(), Map.of(COMPUTER, moved)), "an unpaired helmet stays unpaired");
    }

    @Test
    public void carriedModulesAreNotBroken() throws Exception {
        for (boolean carried : new boolean[]{true, false}) {
            BlockPos pos = COMPUTER.above(2);
            Level level = mock(Level.class);
            GyroscopeSensorBlockEntity gyro = mock(GyroscopeSensorBlockEntity.class);
            MainComputerBlockEntity computer = mock(MainComputerBlockEntity.class);
            when(gyro.getComputerPos()).thenReturn(COMPUTER);
            when(level.hasChunkAt(any(BlockPos.class))).thenReturn(true);
            when(level.getBlockEntity(pos)).thenReturn(gyro);
            when(level.getBlockEntity(COMPUTER)).thenReturn(computer);
            BaseModuleBlock block = mock(BaseModuleBlock.class, CALLS_REAL_METHODS);
            java.lang.reflect.Field type = BaseModuleBlock.class.getDeclaredField("moduleType");
            type.setAccessible(true);
            type.set(block, "gyroscope");
            block.onRemove(mock(BlockState.class), level, pos, mock(BlockState.class), carried);
            verify(gyro).setBroken(!carried);
            verify(computer, carried ? never() : times(1)).unlinkModule("gyroscope", pos);
        }
    }

    @Test
    public void cableMountsFollowTheirBlocks() {
        BlockPos mount = new BlockPos(103, 66, -40);
        BlockPos still = new BlockPos(108, 66, -35);
        ModuleLink link = ModuleLink.cable(0xAA3311, List.of(mount, still), 7);
        ModuleLink moved = link.relocated(pos -> pos.equals(mount) ? pos.above(3) : pos);
        assertEquals(List.of(mount.above(3), still), moved.mounts());
        assertEquals(0xAA3311, moved.color());
        assertEquals(7, moved.cableItems());
        assertSame(link, link.relocated(pos -> pos), "an unchanged route keeps the same link");
        assertSame(ModuleLink.radio(), ModuleLink.radio().relocated(pos -> pos.above()), "radio links have no route");
    }

    @Test
    public void cableRoundTripKeepsColorMountsAndItems() {
        List<BlockPos> mounts = List.of(new BlockPos(103, 66, -40), new BlockPos(108, 66, -35));
        ModuleLink link = ModuleLink.cable(0xAA3311, mounts, 7);
        CompoundTag tag = link.save(COMPUTER);
        assertEquals("cable", tag.getString("kind"));
        ModuleLink loaded = ModuleLink.load(tag, COMPUTER);
        assertEquals(link, loaded);
        assertTrue(loaded.isCable());
        assertEquals(0xAA3311, loaded.color());
        assertEquals(7, loaded.cableItems());
        assertEquals(mounts, loaded.mounts());
        assertTrue(loaded.passesThrough(new BlockPos(108, 66, -35)));
        assertFalse(loaded.passesThrough(new BlockPos(108, 66, -34)));
    }

    @Test
    public void mountsAreStoredRelativeToTheComputer() {
        ModuleLink link = ModuleLink.cable(ModuleLink.DEFAULT_CABLE_COLOR, List.of(new BlockPos(103, 66, -40)), 2);
        CompoundTag tag = link.save(COMPUTER);
        BlockPos moved = COMPUTER.offset(500, -10, 1000);
        ModuleLink loaded = ModuleLink.load(tag, moved);
        assertEquals(List.of(new BlockPos(603, 56, 960)), loaded.mounts());
    }

    @Test
    public void radioAndLegacyRoundTrip() {
        assertSame(ModuleLink.radio(), ModuleLink.load(ModuleLink.radio().save(COMPUTER), COMPUTER));
        assertSame(ModuleLink.legacy(), ModuleLink.load(ModuleLink.legacy().save(COMPUTER), COMPUTER));
        assertSame(ModuleLink.radio(), ModuleLink.load(new CompoundTag(), COMPUTER));
        assertFalse(ModuleLink.radio().isCable());
        assertTrue(ModuleLink.legacy().isLegacy());
    }

    @Test
    public void lengthLimitsAndBreaking() {
        ModuleLink cable = ModuleLink.cable(0, List.of(), 1);
        assertEquals(24.0, cable.maxLength());
        assertEquals(16.0, ModuleLink.radio().maxLength());
        assertEquals(Double.POSITIVE_INFINITY, ModuleLink.legacy().maxLength());
        assertFalse(cable.isOverstretched(25.0));
        assertTrue(cable.isOverstretched(25.6));
        assertFalse(ModuleLink.radio().isOverstretched(17.0));
        assertTrue(ModuleLink.radio().isOverstretched(17.6));
        assertFalse(ModuleLink.legacy().isOverstretched(10000.0));
    }

    @Test
    public void cableCostIsOnePerTwoBlocks() {
        assertEquals(1, ModuleLink.cableCost(0.0));
        assertEquals(1, ModuleLink.cableCost(0.5));
        assertEquals(1, ModuleLink.cableCost(2.0));
        assertEquals(2, ModuleLink.cableCost(2.01));
        assertEquals(5, ModuleLink.cableCost(9.3));
        assertEquals(12, ModuleLink.cableCost(24.0));
    }

    @Test
    public void pathLengthSumsSegments() {
        List<Vec3> path = List.of(new Vec3(0, 0, 0), new Vec3(3, 0, 0), new Vec3(3, 4, 0), new Vec3(3, 4, 12));
        assertEquals(19.0, ModuleLink.pathLength(path), 1.0E-9);
        assertEquals(0.0, ModuleLink.pathLength(List.of(new Vec3(1, 2, 3))), 1.0E-9);
    }

    @Test
    public void oldWorldsMigrateToLegacyLinks() {
        BlockPos gyro = new BlockPos(102, 64, -40);
        BlockPos servo = new BlockPos(98, 65, -41);
        Map<BlockPos, ModuleLink> links = ModuleLink.loadAll(new CompoundTag(), COMPUTER, List.of(gyro, servo));
        assertEquals(2, links.size());
        assertSame(ModuleLink.legacy(), links.get(gyro));
        assertSame(ModuleLink.legacy(), links.get(servo));
    }

    @Test
    public void savedWorldsKeepLinksAndDefaultNewOnesToRadio() {
        BlockPos gyro = new BlockPos(102, 64, -40);
        BlockPos servo = new BlockPos(98, 65, -41);
        BlockPos screen = new BlockPos(100, 66, -38);
        ModuleLink cable = ModuleLink.cable(0x123456, List.of(new BlockPos(99, 66, -41)), 3);
        ListTag list = ModuleLink.saveAll(List.of(gyro, servo, gyro), pos -> pos.equals(servo) ? cable : ModuleLink.radio(), COMPUTER);
        assertEquals(2, list.size());
        CompoundTag tag = new CompoundTag();
        tag.put(ModuleLink.LIST_KEY, list);
        Map<BlockPos, ModuleLink> links = ModuleLink.loadAll(tag, COMPUTER, List.of(gyro, servo, screen));
        assertEquals(cable, links.get(servo));
        assertSame(ModuleLink.radio(), links.get(gyro));
        assertSame(ModuleLink.radio(), links.get(screen));
    }

    @Test
    public void catenaryHangsBetweenEndpoints() {
        Vec3 a = new Vec3(0, 70, 0);
        Vec3 b = new Vec3(10, 70, 0);
        double sag = LinkGeometry.sag(a, b);
        assertTrue(sag > 0.2 && sag < 0.6);
        List<Vec3> points = LinkGeometry.catenary(a, b, sag, 10);
        assertEquals(11, points.size());
        assertEquals(a, points.get(0));
        assertEquals(b, points.get(10));
        assertEquals(70.0 - sag, points.get(5).y, 1.0E-9);
        assertEquals(0.0, LinkGeometry.sag(new Vec3(0, 60, 0), new Vec3(0, 70, 0)), 1.0E-9);
        assertTrue(LinkGeometry.sag(new Vec3(0, 0, 0), new Vec3(500, 0, 0)) <= LinkGeometry.MAX_SAG);
    }

    @Test
    public void exitPointLeavesTheBlockShape() {
        AABB full = new AABB(0, 0, 0, 1, 1, 1);
        Vec3 center = new Vec3(0.5, 0.5, 0.5);
        Vec3 exit = LinkGeometry.exitPoint(center, full, new Vec3(10.5, 0.5, 0.5));
        assertEquals(1.0, exit.x, 1.0E-9);
        assertEquals(0.5, exit.y, 1.0E-9);
        AABB small = new AABB(0.25, 0.25, 0.25, 0.75, 0.6875, 0.75);
        Vec3 up = LinkGeometry.exitPoint(center, small, new Vec3(0.5, 5.0, 0.5));
        assertEquals(0.5 + 0.21875, up.y, 1.0E-9);
        Vec3 near = LinkGeometry.exitPoint(center, full, new Vec3(0.6, 0.5, 0.5));
        assertEquals(0.6, near.x, 1.0E-9);
    }

    @Test
    public void pulsesWrapAroundSpacing() {
        assertEquals(0.0, LinkGeometry.pulseOffset(0.0, 5.0, 3.0), 1.0E-9);
        assertEquals(2.0, LinkGeometry.pulseOffset(1.0, 5.0, 3.0), 1.0E-9);
        double negative = LinkGeometry.pulseOffset(-1.0, 5.0, 3.0);
        assertTrue(negative >= 0.0 && negative < 3.0);
    }

    @Test
    public void activityMarksModulesOnlyWhenTheirDataChanges() {
        LinkActivityTracker tracker = new LinkActivityTracker();
        BlockPos gyro = new BlockPos(1, 2, 3);
        BlockPos servo = new BlockPos(4, 5, 6);
        runNode(tracker, "gyro:yaw", gyro, Map.of(), 10.0);
        runNode(tracker, "servo:", servo, Map.of("angle", 10.0), "");
        assertTrue(tracker.drainChanged().isEmpty());
        runNode(tracker, "gyro:yaw", gyro, Map.of(), 10.0);
        runNode(tracker, "servo:", servo, Map.of("angle", 10.0), "");
        assertTrue(tracker.drainChanged().isEmpty());
        runNode(tracker, "gyro:yaw", gyro, Map.of(), 12.5);
        runNode(tracker, "servo:", servo, Map.of("angle", 12.5), "");
        assertEquals(Set.of(gyro, servo), tracker.drainChanged());
        assertTrue(tracker.drainChanged().isEmpty());
        runNode(tracker, "math:", null, Map.of("a", 1.0), 99.0);
        runNode(tracker, "math:", null, Map.of("a", 2.0), 98.0);
        assertTrue(tracker.drainChanged().isEmpty());
    }

    @Test
    public void activityTouchesReachEnclosingNodes() {
        LinkActivityTracker tracker = new LinkActivityTracker();
        BlockPos gyro = new BlockPos(1, 2, 3);
        assertFalse(tracker.isTracking());
        tracker.touch(gyro);
        for (double value : new double[] {1.0, 2.0}) {
            tracker.enter();
            tracker.enter();
            tracker.touch(gyro);
            tracker.exit("inner:", Map.of(), 5.0);
            tracker.exit("outer:", Map.of(), value);
        }
        assertEquals(Set.of(gyro), tracker.drainChanged());
    }

    private static void runNode(LinkActivityTracker tracker, String key, BlockPos module, Map<String, Object> inputs, Object result) {
        tracker.enter();
        assertTrue(tracker.isTracking());
        tracker.touch(module);
        tracker.exit(key, inputs, result);
    }

    @Test
    public void portRotationsFollowBlockstateConventions() {
        Vec3 north = new Vec3(0, 0, -0.5);
        assertVec(new Vec3(0, -0.5, 0), LinkPorts.rotate(north, 90, 0));
        assertVec(new Vec3(0.5, 0, 0), LinkPorts.rotate(north, 0, 90));
        assertVec(new Vec3(-0.5, 0, 0), LinkPorts.rotate(north, 0, 270));
        assertVec(new Vec3(0, 0, -0.5), LinkPorts.rotate(new Vec3(0, 0.5, 0), 90, 0));
        assertVec(new Vec3(0, 0.5, 0), LinkPorts.rotate(north, 270, 0));
        LinkPorts.Port slab = LinkPorts.portOf("memory_module");
        assertVec(new Vec3(13.5 / 16, 4.5 / 16, 13.5 / 16), LinkPorts.place(slab, Direction.UP));
        assertVec(new Vec3(13.5 / 16, 11.5 / 16, 2.5 / 16), LinkPorts.place(slab, Direction.DOWN));
        assertVec(new Vec3(13.5 / 16, 13.5 / 16, 11.5 / 16), LinkPorts.place(slab, Direction.NORTH));
        LinkPorts.Port sensor = LinkPorts.portOf("smart_optical_sensor");
        assertVec(new Vec3(12.5 / 16, 16.5 / 16, 12.5 / 16), LinkPorts.place(sensor, Direction.NORTH));
        assertVec(new Vec3(12.5 / 16, 12.5 / 16, 1.0 - 16.5 / 16), LinkPorts.place(sensor, Direction.DOWN));
    }

    @Test
    public void radioLinksStartAtTheTubeGlow() {
        LinkPorts.Port slab = LinkPorts.portOf("memory_module");
        assertVec(new Vec3(13.5 / 16, 7.0 / 16, 13.5 / 16), LinkPorts.place(slab, Direction.UP, true));
        assertVec(new Vec3(13.5 / 16, 13.5 / 16, 9.0 / 16), LinkPorts.place(slab, Direction.NORTH, true));
        LinkPorts.Port servo = LinkPorts.portOf("servo_motor");
        assertVec(new Vec3(12.5 / 16, 3.5 / 16, 18.0 / 16), LinkPorts.place(servo, Direction.UP, true));
        assertVec(LinkPorts.place(slab, Direction.EAST), LinkPorts.place(slab, Direction.EAST, false));
    }

    @Test
    public void oldResonanceLinksLoadAsRadioLinks() {
        CompoundTag tag = new CompoundTag();
        tag.putString("kind", "resonance");
        assertSame(ModuleLink.radio(), ModuleLink.load(tag, COMPUTER));
        tag.putBoolean("legacy", true);
        assertSame(ModuleLink.legacy(), ModuleLink.load(tag, COMPUTER));
        assertEquals("radio", ModuleLink.radio().save(COMPUTER).getString("kind"));
    }

    @Test
    public void slabPortsStayInsideTheBlock() {
        for (String block : List.of("main_computer", "memory_module", "jammer", "audio_module", "redstone_link_module", "servo_bearing", "servo_motor")) {
            LinkPorts.Port port = LinkPorts.portOf(block);
            for (Direction facing : Direction.values()) {
                Vec3 p = LinkPorts.place(port, facing);
                for (double c : new double[] {p.x, p.y, p.z}) {
                    assertTrue(c >= -1.0E-9 && c <= 1.0 + 1.0E-9, block + " " + facing + " " + p);
                }
            }
        }
    }

    private static void assertVec(Vec3 expected, Vec3 actual) {
        assertEquals(expected.x, actual.x, 1.0E-9, "x of " + actual);
        assertEquals(expected.y, actual.y, 1.0E-9, "y of " + actual);
        assertEquals(expected.z, actual.z, 1.0E-9, "z of " + actual);
    }
}
