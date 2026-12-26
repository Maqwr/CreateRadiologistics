package com.radiologistics.create.test;

import com.radiologistics.create.block.GyroscopeSensorBlockEntity;
import com.radiologistics.create.block.IServoBearing;
import com.radiologistics.create.block.MainComputerBlockEntity;
import com.radiologistics.create.node.AlgoNode;
import com.radiologistics.create.node.EvaluationContext;
import com.radiologistics.create.node.NodeGraph;
import com.radiologistics.create.node.nodes.NumberNode;
import dev.ryanhcode.sable.companion.DummyPose;
import dev.ryanhcode.sable.companion.DummyQuaternion;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.*;

public class AutopilotSimulationTest {
    private static final Path SCHEME = Path.of("src", "main", "resources", "assets", "radiologistics", "schemes", "waypoint_autopilot.snbt");
    private static final BlockPos GYRO_POS = new BlockPos(0, 64, 0);
    private static final Vector3d GYRO_CENTER = new Vector3d(0.5, 64.5, 0.5);
    private static final double SPEED = 1.0;
    private static final double SURFACE_RATE = 0.1;
    private static final double ARRIVAL = 3.0;

    private record Flight(double minDistance, int ticks, double maxRudder, double maxElevator, double maxAileron) {}

    @AfterEach
    public void resetSable() {
        SableCompanion.mockSubLevelAccess = null;
    }

    private static NodeGraph loadScheme() throws Exception {
        NodeGraph graph = new NodeGraph();
        graph.loadNBT(TagParser.parseTag(Files.readString(SCHEME)));
        return graph;
    }

    private static Quaterniond attitude(double heading, double pitch, double roll) {
        return new Quaterniond()
                .rotationAxis(Math.toRadians(-heading), 0, 1, 0)
                .mul(new Quaterniond().rotationAxis(Math.toRadians(pitch), 1, 0, 0))
                .mul(new Quaterniond().rotationAxis(Math.toRadians(roll), 0, 0, -1));
    }

    private static double num(Object o) {
        assertTrue(o instanceof Number, "expected a number, got " + o);
        return ((Number) o).doubleValue();
    }

    private static Flight fly(double heading, double pitch, double roll, Vector3d start, Vector3d waypoint, long seed, int maxTicks) throws Exception {
        NodeGraph graph = loadScheme();
        NumberNode wx = (NumberNode) graph.getNodes().get("number_wp_x");
        NumberNode wy = (NumberNode) graph.getNodes().get("number_wp_y");
        NumberNode wz = (NumberNode) graph.getNodes().get("number_wp_z");

        Level level = mock(Level.class);
        long[] tick = {0};
        when(level.getGameTime()).thenAnswer(inv -> tick[0]);

        GyroscopeSensorBlockEntity gyro = (GyroscopeSensorBlockEntity) sun.reflect.ReflectionFactory.getReflectionFactory()
                .newConstructorForSerialization(GyroscopeSensorBlockEntity.class, Object.class.getDeclaredConstructor()).newInstance();
        java.lang.reflect.Field levelField = BlockEntity.class.getDeclaredField("level");
        levelField.setAccessible(true);
        levelField.set(gyro, level);
        java.lang.reflect.Field posField = BlockEntity.class.getDeclaredField("worldPosition");
        posField.setAccessible(true);
        posField.set(gyro, GYRO_POS);
        when(level.getBlockEntity(GYRO_POS)).thenReturn(gyro);

        MainComputerBlockEntity computer = mock(MainComputerBlockEntity.class);
        when(computer.getGyroscopePos(0)).thenReturn(GYRO_POS);
        double[] surfaces = new double[5];
        for (int i = 0; i < 5; i++) {
            BlockPos p = new BlockPos(5 + i, 64, 0);
            BlockEntity bearing = mock(BlockEntity.class, withSettings().extraInterfaces(IServoBearing.class));
            int index = i;
            doAnswer(inv -> {
                surfaces[index] = inv.getArgument(0);
                return null;
            }).when((IServoBearing) bearing).setTargetAngleFromComputer(anyDouble());
            when(level.getBlockEntity(p)).thenReturn(bearing);
            when(computer.getServoBearingPos(i)).thenReturn(p);
        }
        EvaluationContext ctx = new EvaluationContext(level, BlockPos.ZERO, computer, null);

        Quaterniond q = attitude(heading, pitch, roll);
        SubLevelAccess access = mock(SubLevelAccess.class);
        when(access.getLogicalPose()).thenAnswer(inv -> new DummyPose(new DummyQuaternion(q.x, q.y, q.z, q.w)));
        SableCompanion.mockSubLevelAccess = access;

        AlgoNode attitudeNode = graph.getNodes().get("gyroscope_att");
        assertEquals(pitch, num(attitudeNode.evaluate("Pitch", Map.of(), ctx)), 1e-6, "simulated pitch matches gyroscope");
        assertEquals(roll, num(attitudeNode.evaluate("Roll", Map.of(), ctx)), 1e-6, "simulated roll matches gyroscope");
        assertEquals(heading, num(attitudeNode.evaluate("Yaw", Map.of(), ctx)), 1e-6, "simulated heading matches gyroscope");

        Random gusts = new Random(seed);
        Vector3d pos = new Vector3d(start);
        double min = pos.distance(waypoint);
        double maxRudder = 0, maxElevator = 0, maxAileron = 0;
        for (int t = 1; t <= maxTicks; t++) {
            tick[0] = t;
            wx.setValue(waypoint.x - pos.x + GYRO_CENTER.x);
            wy.setValue(waypoint.y - pos.y + GYRO_CENTER.y);
            wz.setValue(waypoint.z - pos.z + GYRO_CENTER.z);
            graph.evaluate(ctx);

            maxRudder = Math.max(maxRudder, Math.abs(surfaces[0]));
            maxElevator = Math.max(maxElevator, Math.abs(surfaces[1]));
            maxAileron = Math.max(maxAileron, Math.abs(surfaces[3]));
            assertEquals(surfaces[1], -surfaces[2], 1e-9, "the elevator bearings face each other, so they take opposite angles");
            assertEquals(surfaces[3], surfaces[4], 1e-9, "both mirrored aileron bearings take the same angle");

            double yawRate = SURFACE_RATE * surfaces[0];
            double pitchRate = SURFACE_RATE * surfaces[1] - 0.2;
            double rollRate = -SURFACE_RATE * surfaces[3] + 0.3 + (gusts.nextDouble() - 0.5);
            q.mul(new Quaterniond().rotationAxis(Math.toRadians(pitchRate), 1, 0, 0))
                    .mul(new Quaterniond().rotationAxis(Math.toRadians(rollRate), 0, 0, -1))
                    .mul(new Quaterniond().rotationAxis(Math.toRadians(-yawRate), 0, 1, 0))
                    .normalize();
            pos.fma(SPEED, q.transform(new Vector3d(0, 0, -1)));
            min = Math.min(min, pos.distance(waypoint));
            if (min < ARRIVAL) {
                return new Flight(min, t, maxRudder, maxElevator, maxAileron);
            }
        }
        return new Flight(min, maxTicks, maxRudder, maxElevator, maxAileron);
    }

    @Test
    public void schemeLoadsWithKnownNodesAndValidPorts() throws Exception {
        CompoundTag tag = TagParser.parseTag(Files.readString(SCHEME));
        NodeGraph graph = loadScheme();
        assertEquals(tag.getList("nodes", 10).size(), graph.getNodes().size(), "every node type is known");
        assertEquals(tag.getList("links", 10).size(), graph.getLinks().size());
        for (NodeGraph.NodeLink link : graph.getLinks()) {
            AlgoNode from = graph.getNodes().get(link.fromNode());
            AlgoNode to = graph.getNodes().get(link.toNode());
            assertNotNull(from, link.fromNode());
            assertNotNull(to, link.toNode());
            assertTrue(from.getOutputPorts().contains(link.fromPort()), link.fromNode() + "." + link.fromPort());
            assertTrue(to.getInputPorts().contains(link.toPort()), link.toNode() + "." + link.toPort());
        }
        NodeGraph copy = new NodeGraph();
        copy.loadNBT(graph.toNBT());
        assertEquals(graph.getNodes().keySet(), copy.getNodes().keySet());
        assertEquals(graph.getLinks().size(), copy.getLinks().size());
    }

    @Test
    public void autopilotReachesWaypointFromAnyStartHeading() throws Exception {
        Vector3d waypoint = new Vector3d(120, 110, -260);
        double[] headings = {0, 90, 180, -90, 37, -150};
        for (int i = 0; i < headings.length; i++) {
            Flight f = fly(headings[i], 0, 0, new Vector3d(GYRO_CENTER), waypoint, 1000 + i, 2000);
            assertTrue(f.minDistance() < ARRIVAL, "heading " + headings[i] + " missed by " + f.minDistance());
            assertTrue(f.maxRudder() <= 20.0 + 1e-9 && f.maxElevator() <= 25.0 + 1e-9 && f.maxAileron() <= 25.0 + 1e-9,
                    "servo limits respected for heading " + headings[i]);
        }
    }

    @Test
    public void autopilotRecoversFromBankedClimbAndDescendsToWaypoint() throws Exception {
        Flight f = fly(60, 25, 40, new Vector3d(0, 160, 0), new Vector3d(-300, 70, 220), 7, 2500);
        assertTrue(f.minDistance() < ARRIVAL, "missed by " + f.minDistance());

        Flight g = fly(-120, -30, -50, new Vector3d(50, 90, 50), new Vector3d(400, 140, 380), 8, 2500);
        assertTrue(g.minDistance() < ARRIVAL, "missed by " + g.minDistance());
    }
}
