package com.radiologistics.create.test;

import com.radiologistics.create.block.GyroscopeSensorBlockEntity;
import com.radiologistics.create.block.MainComputerBlockEntity;
import com.radiologistics.create.compat.CBCIntegrationHelper;
import com.radiologistics.create.node.AngleMath;
import com.radiologistics.create.node.AttitudeTracker;
import com.radiologistics.create.node.EvaluationContext;
import com.radiologistics.create.node.nodes.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

public class AngleStandardTest {

    private static final Direction[] HORIZONTALS = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    @AfterEach
    public void resetSable() {
        dev.ryanhcode.sable.companion.SableCompanion.mockSubLevelAccess = null;
    }

    private static double num(Object o) {
        assertNotNull(o);
        assertTrue(o instanceof Number, "Expected a number but got " + o.getClass().getSimpleName() + ": " + o);
        return ((Number) o).doubleValue();
    }

    private static void assertAngle(double expected, double actual, double tol, String msg) {
        double diff = AngleMath.wrap180(actual - expected);
        assertEquals(0.0, diff, tol, msg + " expected=" + expected + " actual=" + actual);
    }

    private static Quaterniond shipQuat(Direction forward, double yaw, double pitch, double roll) {
        double fx = forward.getStepX();
        double fz = forward.getStepZ();
        double turn = yaw - AngleMath.heading(fx, fz);
        Quaterniond qYaw = new Quaterniond().rotationAxis(Math.toRadians(-turn), 0, 1, 0);
        Quaterniond qPitch = new Quaterniond().rotationAxis(Math.toRadians(pitch), -fz, 0, fx);
        Quaterniond qRoll = new Quaterniond().rotationAxis(Math.toRadians(roll), fx, 0, fz);
        return qYaw.mul(qPitch).mul(qRoll);
    }

    private static double[] orient(Quaterniond q, Direction forward) {
        return GyroscopeSensorBlockEntity.computeOrientation(q.x, q.y, q.z, q.w, forward);
    }

    private static Map<String, Object> p2r(double x, double y, double z, double xe, double ye, double ze) {
        return Map.of("x", x, "y", y, "z", z, "x_end", xe, "y_end", ye, "z_end", ze);
    }

    @Test
    public void wrap180CoversEdges() {
        assertEquals(180.0, AngleMath.wrap180(180.0));
        assertEquals(180.0, AngleMath.wrap180(-180.0));
        assertEquals(180.0, AngleMath.wrap180(540.0));
        assertEquals(170.0, AngleMath.wrap180(-190.0));
        assertEquals(-90.0, AngleMath.wrap180(270.0));
        assertEquals(0.0, AngleMath.wrap180(360.0));
        assertEquals(0.0, AngleMath.wrap180(-0.0));
        assertEquals(0.0, AngleMath.wrap180(359.99999999));
        assertEquals(0.0, AngleMath.wrap180(Double.NaN));
        assertEquals(0.0, AngleMath.wrap180(Double.POSITIVE_INFINITY));
        for (int d = -1080; d <= 1080; d += 7) {
            double w = AngleMath.wrap180(d);
            assertTrue(w > -180.0 && w <= 180.0, "out of range: " + w);
        }
    }

    @Test
    public void compassHeadingMatchesWorldDirections() {
        assertEquals(0.0, AngleMath.heading(0, -1));
        assertEquals(90.0, AngleMath.heading(1, 0));
        assertEquals(180.0, AngleMath.heading(0, 1));
        assertEquals(-90.0, AngleMath.heading(-1, 0));
        assertEquals(45.0, AngleMath.heading(1, -1));
        assertEquals(135.0, AngleMath.heading(1, 1));
        assertEquals(-135.0, AngleMath.heading(-1, 1));
        assertEquals(-45.0, AngleMath.heading(-1, -1));
        assertEquals(0.0, AngleMath.heading(0, 0));
        assertEquals(180.0, AngleMath.heading(-1e-15, 1));
    }

    @Test
    public void posToRotUsesCompassAndUpIsPositive() {
        PosToRotNode node = new PosToRotNode("p", 0, 0);
        assertEquals(0L, node.evaluate("yaw", p2r(0, 0, 0, 0, 0, -10), null));
        assertEquals(0L, node.evaluate("pitch", p2r(0, 0, 0, 0, 0, -10), null));
        assertEquals(90L, node.evaluate("yaw", p2r(0, 0, 0, 10, 0, 0), null));
        assertEquals(180L, node.evaluate("yaw", p2r(0, 0, 0, 0, 0, 10), null));
        assertEquals(-90L, node.evaluate("yaw", p2r(0, 0, 0, -10, 0, 0), null));
        assertEquals(45L, node.evaluate("yaw", p2r(0, 0, 0, 10, 0, -10), null));
        assertEquals(135L, node.evaluate("yaw", p2r(0, 0, 0, 10, 0, 10), null));
        assertEquals(-135L, node.evaluate("yaw", p2r(0, 0, 0, -10, 0, 10), null));
        assertEquals(-45L, node.evaluate("yaw", p2r(0, 0, 0, -10, 0, -10), null));

        assertEquals(90L, node.evaluate("pitch", p2r(0, 0, 0, 0, 10, 0), null));
        assertEquals(-90L, node.evaluate("pitch", p2r(0, 0, 0, 0, -10, 0), null));
        assertEquals(45L, node.evaluate("pitch", p2r(0, 0, 0, 0, 10, -10), null));
        assertEquals(-45L, node.evaluate("pitch", p2r(0, 64, 0, 7, 57, 0), null));
        assertEquals(0L, node.evaluate("yaw", p2r(0, 0, 0, 0, 10, 0), null));

        assertEquals(0L, node.evaluate("yaw", p2r(5, 10, -3, 5, 10, -3), null));
        assertEquals(0L, node.evaluate("pitch", p2r(5, 10, -3, 5, 10, -3), null));

        assertEquals(90L, node.evaluate("pitch", Map.of("x1", 0.0, "y1", 0.0, "z1", 0.0, "x2", 0.0, "y2", 10.0, "z2", 0.0), null));
        assertEquals(90L, node.evaluate("yaw", Map.of("x", "0", "y", "0", "z", "0", "x_end", "12,5", "y_end", "0", "z_end", "0"), null));
        assertEquals(0L, node.evaluate("unknown", p2r(0, 0, 0, 1, 1, 1), null));
    }

    @Test
    public void rotToPosUsesCompassAndUpIsPositive() {
        RotToPosNode node = new RotToPosNode("r", 0, 0);
        Map<String, Object> north = Map.of("yaw", 0.0, "pitch", 0.0, "distance", 10.0, "x", 0.0, "y", 0.0, "z", 0.0);
        assertEquals(0L, node.evaluate("x_out", north, null));
        assertEquals(0L, node.evaluate("y_out", north, null));
        assertEquals(-10L, node.evaluate("z_out", north, null));

        Map<String, Object> east = Map.of("yaw", 90.0, "pitch", 0.0, "distance", 10.0, "x", 100.0, "y", 64.0, "z", -5.0);
        assertEquals(110L, node.evaluate("x_out", east, null));
        assertEquals(64L, node.evaluate("y_out", east, null));
        assertEquals(-5L, node.evaluate("z_out", east, null));

        Map<String, Object> up = Map.of("yaw", 33.0, "pitch", 90.0, "distance", 10.0, "x", 0.0, "y", 0.0, "z", 0.0);
        assertEquals(0L, node.evaluate("x_out", up, null));
        assertEquals(10L, node.evaluate("y_out", up, null));
        assertEquals(0L, node.evaluate("z_out", up, null));

        Map<String, Object> wrapped = Map.of("yaw", 450.0, "pitch", 0.0, "distance", 10.0, "x", 0.0, "y", 0.0, "z", 0.0);
        assertEquals(10L, node.evaluate("x_out", wrapped, null));
        assertEquals(0L, node.evaluate("z_out", wrapped, null));
    }

    @Test
    public void posToRotAndRotToPosRoundTrip() {
        PosToRotNode p2r = new PosToRotNode("p", 0, 0);
        RotToPosNode r2p = new RotToPosNode("r", 0, 0);
        Random rnd = new Random(1234);
        for (int i = 0; i < 500; i++) {
            double sx = rnd.nextDouble() * 2000 - 1000, sy = rnd.nextDouble() * 300, sz = rnd.nextDouble() * 2000 - 1000;
            double tx = rnd.nextDouble() * 2000 - 1000, ty = rnd.nextDouble() * 300, tz = rnd.nextDouble() * 2000 - 1000;
            Map<String, Object> in = p2r(sx, sy, sz, tx, ty, tz);
            double yaw = num(p2r.evaluate("yaw", in, null));
            double pitch = num(p2r.evaluate("pitch", in, null));
            assertTrue(yaw > -180.0 && yaw <= 180.0);
            assertTrue(pitch >= -90.0 && pitch <= 90.0);
            double dist = Math.sqrt((tx - sx) * (tx - sx) + (ty - sy) * (ty - sy) + (tz - sz) * (tz - sz));
            Map<String, Object> back = Map.of("yaw", yaw, "pitch", pitch, "distance", dist, "x", sx, "y", sy, "z", sz);
            assertEquals(tx, num(r2p.evaluate("x_out", back, null)), 0.02);
            assertEquals(ty, num(r2p.evaluate("y_out", back, null)), 0.02);
            assertEquals(tz, num(r2p.evaluate("z_out", back, null)), 0.02);
        }
    }

    @Test
    public void helmetConversionFromMinecraftRotation() {
        assertEquals(0.0, AngleMath.fromMinecraftYaw(180.0));
        assertEquals(0.0, AngleMath.fromMinecraftYaw(-180.0));
        assertEquals(180.0, AngleMath.fromMinecraftYaw(0.0));
        assertEquals(-90.0, AngleMath.fromMinecraftYaw(90.0));
        assertEquals(90.0, AngleMath.fromMinecraftYaw(-90.0));
        assertEquals(90.0, AngleMath.fromMinecraftYaw(270.0));
        assertEquals(90.0, AngleMath.fromMinecraftYaw(-450.0));
        assertEquals(30.0, AngleMath.fromMinecraftPitch(-30.0));
        assertEquals(-90.0, AngleMath.fromMinecraftPitch(90.0));

        for (int mcYaw = -360; mcYaw <= 360; mcYaw += 15) {
            for (int mcPitch = -90; mcPitch <= 90; mcPitch += 15) {
                Vec3 look = Vec3.directionFromRotation(mcPitch, mcYaw);
                double[] dir = AngleMath.direction(AngleMath.fromMinecraftYaw(mcYaw), AngleMath.fromMinecraftPitch(mcPitch));
                assertEquals(look.x, dir[0], 1e-3, "x at yaw=" + mcYaw + " pitch=" + mcPitch);
                assertEquals(look.y, dir[1], 1e-3, "y at yaw=" + mcYaw + " pitch=" + mcPitch);
                assertEquals(look.z, dir[2], 1e-3, "z at yaw=" + mcYaw + " pitch=" + mcPitch);
            }
        }
    }

    @Test
    public void gyroscopeLevelShipReportsAbsoluteHeadingOfArrow() {
        Quaterniond identity = new Quaterniond();
        assertArrayEquals(new double[]{0, 0, 0}, orient(identity, Direction.NORTH), 1e-9);
        assertArrayEquals(new double[]{0, 0, 90}, orient(identity, Direction.EAST), 1e-9);
        assertArrayEquals(new double[]{0, 0, 180}, orient(identity, Direction.SOUTH), 1e-9);
        assertArrayEquals(new double[]{0, 0, -90}, orient(identity, Direction.WEST), 1e-9);

        Quaterniond turnRight30 = new Quaterniond().rotationAxis(Math.toRadians(-30), 0, 1, 0);
        assertArrayEquals(new double[]{0, 0, 30}, orient(turnRight30, Direction.NORTH), 1e-9);
        assertArrayEquals(new double[]{0, 0, 120}, orient(turnRight30, Direction.EAST), 1e-9);
        assertArrayEquals(new double[]{0, 0, -150}, orient(turnRight30, Direction.SOUTH), 1e-9);
    }

    @Test
    public void gyroscopeNoseUpIsPositivePitchAndRightBankIsPositiveRoll() {
        for (Direction f : HORIZONTALS) {
            double fx = f.getStepX(), fz = f.getStepZ();
            Quaterniond noseUp = new Quaterniond().rotationAxis(Math.toRadians(25), -fz, 0, fx);
            double[] up = orient(noseUp, f);
            assertEquals(25.0, up[0], 1e-9, "pitch for " + f);
            assertEquals(0.0, up[1], 1e-9, "roll for " + f);
            assertAngle(AngleMath.heading(fx, fz), up[2], 1e-9, "yaw for " + f);

            Quaterniond rightBank = new Quaterniond().rotationAxis(Math.toRadians(40), fx, 0, fz);
            double[] bank = orient(rightBank, f);
            assertEquals(0.0, bank[0], 1e-9, "pitch for " + f);
            assertEquals(40.0, bank[1], 1e-9, "roll for " + f);
            assertAngle(AngleMath.heading(fx, fz), bank[2], 1e-9, "yaw for " + f);

            double[] rightWing = AngleMath.rotate(new double[]{rightBank.x, rightBank.y, rightBank.z, rightBank.w}, -fz, 0, fx);
            assertTrue(rightWing[1] < 0.0, "right wing must go down on positive roll for " + f);
        }
    }

    @Test
    public void gyroscopeAxesAreDecoupledForAllFacings() {
        double[] yaws = {-170, -90, -45, 0, 30, 90, 135, 180};
        double[] pitches = {-80, -45, -10, 0, 10, 45, 80};
        double[] rolls = {-170, -120, -60, 0, 45, 120, 175, 180};
        for (Direction f : HORIZONTALS) {
            for (double y : yaws) {
                for (double p : pitches) {
                    for (double r : rolls) {
                        double[] out = orient(shipQuat(f, y, p, r), f);
                        String ctx = " facing=" + f + " y=" + y + " p=" + p + " r=" + r;
                        assertEquals(p, out[0], 1e-6, "pitch" + ctx);
                        assertAngle(r, out[1], 1e-6, "roll" + ctx);
                        assertAngle(y, out[2], 1e-6, "yaw" + ctx);
                        assertTrue(out[1] > -180.0 && out[1] <= 180.0);
                        assertTrue(out[2] > -180.0 && out[2] <= 180.0);
                    }
                }
            }
        }
    }

    @Test
    public void gyroscopeYawStaysPutWhenPlaneRollsOrPitchesFromLevel() {
        for (Direction nose : HORIZONTALS) {
            double nx = nose.getStepX(), nz = nose.getStepZ();
            for (Direction arrow : HORIZONTALS) {
                for (double heading : new double[]{-150, -30, 0, 60, 135}) {
                    Quaterniond level = new Quaterniond().rotationAxis(Math.toRadians(-heading), 0, 1, 0);
                    double before = orient(level, arrow)[2];
                    for (double a : new double[]{-75, -40, -10, 25, 60, 85}) {
                        Quaterniond rolled = new Quaterniond(level).mul(new Quaterniond().rotationAxis(Math.toRadians(a), nx, 0, nz));
                        Quaterniond pitched = new Quaterniond(level).mul(new Quaterniond().rotationAxis(Math.toRadians(a), -nz, 0, nx));
                        String ctx = " nose=" + nose + " arrow=" + arrow + " heading=" + heading + " angle=" + a;
                        assertAngle(before, orient(rolled, arrow)[2], 1e-6, "yaw after roll" + ctx);
                        assertAngle(before, orient(pitched, arrow)[2], 1e-6, "yaw after pitch" + ctx);
                    }
                }
            }
        }
    }

    @Test
    public void gyroscopeGimbalLockStaysFinite() {
        for (Direction f : HORIZONTALS) {
            double[] up = orient(shipQuat(f, 40, 90, 0), f);
            assertEquals(90.0, up[0], 1e-6);
            assertEquals(0.0, up[1], 1e-6);
            assertAngle(40, up[2], 1e-6, "yaw nose-up " + f);

            double[] down = orient(shipQuat(f, -120, -90, 0), f);
            assertEquals(-90.0, down[0], 1e-6);
            assertEquals(0.0, down[1], 1e-6);
            assertAngle(-120, down[2], 1e-6, "yaw nose-down " + f);
        }
    }

    private static double[] track(AttitudeTracker t, Quaterniond q, Direction f, long tick) {
        return t.update(q.x, q.y, q.z, q.w, f.getStepX(), f.getStepZ(), tick);
    }

    private static Quaterniond turned(Direction f, double heading, double bank, double pitch, double roll) {
        double fx = f.getStepX(), fz = f.getStepZ();
        double turn = AngleMath.heading(fx, fz) - heading;
        return new Quaterniond().rotationAxis(Math.toRadians(turn), 0, 1, 0)
                .mul(new Quaterniond().rotationAxis(Math.toRadians(bank), fx, 0, fz))
                .mul(new Quaterniond().rotationAxis(Math.toRadians(pitch), -fz, 0, fx))
                .mul(new Quaterniond().rotationAxis(Math.toRadians(roll), fx, 0, fz));
    }

    @Test
    public void gyroscopePitchRunsThroughAFullLoopAndYawStaysPut() {
        for (Direction f : HORIZONTALS) {
            for (double heading : new double[]{-150, 0, 35, 90, 180}) {
                for (int dir : new int[]{1, -1}) {
                    for (double step : new double[]{0.5, 7, 33}) {
                        AttitudeTracker t = new AttitudeTracker();
                        long tick = 0;
                        for (double a = 0; a <= 720; a += step) {
                            double[] o = track(t, turned(f, heading, 0, dir * a, 0), f, tick++);
                            String ctx = " facing=" + f + " heading=" + heading + " angle=" + dir * a + " step=" + step;
                            assertAngle(dir * a, o[0], 1e-4, "pitch" + ctx);
                            assertAngle(0, o[1], 1e-4, "roll" + ctx);
                            assertAngle(heading, o[2], 1e-4, "yaw" + ctx);
                        }
                    }
                }
            }
        }
    }

    @Test
    public void gyroscopeTellsUpDownAndUpsideDownApart() {
        AttitudeTracker t = new AttitudeTracker();
        double[] seen = new double[4];
        for (int a = 0; a < 360; a += 10) {
            double[] o = track(t, turned(Direction.NORTH, 0, 0, a, 0), Direction.NORTH, a);
            if (a % 90 == 0) seen[a / 90] = o[0];
        }
        assertArrayEquals(new double[]{0, 90, 180, -90}, seen, 1e-6);
    }

    @Test
    public void gyroscopeRollDoesNotMoveYawOrPitch() {
        for (Direction f : HORIZONTALS) {
            for (double pitch : new double[]{-88, -83, -60, 0, 45, 80, 86, 90}) {
                AttitudeTracker t = new AttitudeTracker();
                long tick = 0;
                for (double p = 0; Math.abs(p) < Math.abs(pitch); p += Math.signum(pitch) * 5) {
                    track(t, turned(f, 60, 0, p, 0), f, tick++);
                }
                for (double r = 0; r <= 720; r += 9) {
                    double[] o = track(t, turned(f, 60, 0, pitch, r), f, tick++);
                    String ctx = " facing=" + f + " pitch=" + pitch + " roll=" + r;
                    assertAngle(pitch, o[0], 1e-4, "pitch" + ctx);
                    assertAngle(r, o[1], 1e-4, "roll" + ctx);
                    assertAngle(60, o[2], 1e-4, "yaw" + ctx);
                }
            }
        }
    }

    @Test
    public void gyroscopeLoopWithASmallBankHasNoJumps() {
        for (double bank : new double[]{-4, -1, 0.2, 2, 4.5}) {
            AttitudeTracker t = new AttitudeTracker();
            double[] last = null;
            for (int i = 0; i <= 1440; i++) {
                double a = i * 0.5;
                double[] o = track(t, turned(Direction.EAST, 20, bank, a, 0), Direction.EAST, i);
                String ctx = " bank=" + bank + " angle=" + a;
                assertAngle(a, o[0], 6, "pitch" + ctx);
                assertAngle(20, o[2], 32, "yaw" + ctx);
                if (last != null) {
                    for (int k = 0; k < 3; k++) {
                        assertAngle(last[k], o[k], 8, "step of value " + k + ctx);
                    }
                }
                last = o;
            }
        }
    }

    @Test
    public void gyroscopeReturnsToTheCompassWhenTheCraftRollsUpright() {
        AttitudeTracker t = new AttitudeTracker();
        long tick = 0;
        for (int a = 0; a <= 180; a += 5) track(t, turned(Direction.NORTH, 30, 0, a, 0), Direction.NORTH, tick++);
        assertTrue(t.isOverTop());
        double[] o = null;
        for (int r = 0; r <= 180; r += 5) o = track(t, turned(Direction.NORTH, 30, 0, 180, r), Direction.NORTH, tick++);
        assertFalse(t.isOverTop());
        assertArrayEquals(new double[]{0, 0, -150}, o, 1e-6);
    }

    @Test
    public void gyroscopeKeepsItsReadingAfterAReload() {
        Quaterniond over = turned(Direction.WEST, -70, 0, 140, 10);
        AttitudeTracker loaded = new AttitudeTracker();
        loaded.setOverTop(true);
        double[] o = track(loaded, over, Direction.WEST, 5000);
        assertAngle(140, o[0], 1e-6, "pitch");
        assertAngle(10, o[1], 1e-6, "roll");
        assertAngle(-70, o[2], 1e-6, "yaw");
    }

    @Test
    public void gyroscopeReadingAlwaysDescribesTheRealAttitude() {
        Random rnd = new Random(7);
        AttitudeTracker t = new AttitudeTracker();
        Quaterniond q = new Quaterniond();
        for (int i = 0; i < 20000; i++) {
            q.mul(new Quaterniond().rotateXYZ(rnd.nextGaussian() * 0.05, rnd.nextGaussian() * 0.05, rnd.nextGaussian() * 0.05)).normalize();
            double[] o = track(t, q, Direction.NORTH, i);
            double[] again = track(t, q, Direction.NORTH, i);
            assertArrayEquals(o, again, 1e-9, "reading twice in a tick changes nothing");
            double[] nose = AngleMath.rotate(new double[]{q.x, q.y, q.z, q.w}, 0, 0, -1);
            double[] shown = AngleMath.direction(o[2], o[0]);
            double dot = nose[0] * shown[0] + nose[1] * shown[1] + nose[2] * shown[2];
            double vertical = Math.toDegrees(Math.acos(Math.min(1, Math.abs(nose[1]))));
            double off = Math.toDegrees(Math.acos(Math.min(1, dot)));
            assertTrue(off <= (vertical < AttitudeTracker.BLEND_CONE ? AttitudeTracker.BLEND_CONE : 0.01), "nose is off by " + off + " at " + vertical + " from vertical");
        }
    }

    @Test
    public void gyroscopeIgnoresQuaternionScaleAndDegenerateInput() {
        Quaterniond q = shipQuat(Direction.EAST, -135, -25, 40);
        double[] a = GyroscopeSensorBlockEntity.computeOrientation(q.x * 3.5, q.y * 3.5, q.z * 3.5, q.w * 3.5, Direction.EAST);
        assertEquals(-25.0, a[0], 1e-6);
        assertEquals(40.0, a[1], 1e-6);
        assertEquals(-135.0, a[2], 1e-6);
        assertArrayEquals(new double[]{0, 0, 0}, GyroscopeSensorBlockEntity.computeOrientation(0, 0, 0, 0, Direction.NORTH), 1e-9);
        assertArrayEquals(new double[]{0, 0, 0}, GyroscopeSensorBlockEntity.computeOrientation(Double.NaN, 0, 0, 1, Direction.NORTH), 1e-9);
        assertArrayEquals(new double[]{0, 0, 0}, GyroscopeSensorBlockEntity.computeOrientation(0, 0, 0, 1, Direction.UP), 1e-9);
    }

    @Test
    public void gyroscopeAgreesWithPosToRotTowardsItsNose() {
        PosToRotNode p2r = new PosToRotNode("p", 0, 0);
        Random rnd = new Random(42);
        for (int i = 0; i < 300; i++) {
            Direction f = HORIZONTALS[rnd.nextInt(4)];
            Quaterniond q = new Quaterniond().rotateXYZ(rnd.nextDouble() * 7 - 3.5, rnd.nextDouble() * 7 - 3.5, rnd.nextDouble() * 7 - 3.5);
            double[] gyro = orient(q, f);
            double[] nose = AngleMath.rotate(new double[]{q.x, q.y, q.z, q.w}, f.getStepX(), 0, f.getStepZ());
            double yaw = num(p2r.evaluate("yaw", p2r(10, 20, 30, 10 + nose[0] * 50, 20 + nose[1] * 50, 30 + nose[2] * 50), null));
            double pitch = num(p2r.evaluate("pitch", p2r(10, 20, 30, 10 + nose[0] * 50, 20 + nose[1] * 50, 30 + nose[2] * 50), null));
            assertEquals(gyro[0], pitch, 1e-3, "pitch mismatch");
            if (Math.abs(gyro[0]) < 89.0) {
                assertAngle(gyro[2], yaw, 1e-3, "yaw mismatch");
            }
        }
    }

    @Test
    public void gyroscopeNodeReadsSableOrientation() throws Exception {
        GyroscopeNode gyroNode = new GyroscopeNode("g1", 0, 0);
        assertEquals(java.util.List.of("Pitch", "Roll", "Yaw"), gyroNode.getOutputPorts());
        EvaluationContext empty = new EvaluationContext(null, null, null, null);
        assertEquals(0L, gyroNode.evaluate("Pitch", Map.of(), empty));
        assertEquals(0L, gyroNode.evaluate("Yaw", Map.of(), empty));

        net.minecraft.world.level.Level mockLevel = org.mockito.Mockito.mock(net.minecraft.world.level.Level.class);
        BlockPos gyroPos = new BlockPos(10, 64, -20);
        java.lang.reflect.Constructor<Object> objectConstructor = Object.class.getDeclaredConstructor();
        GyroscopeSensorBlockEntity gyro = (GyroscopeSensorBlockEntity) sun.reflect.ReflectionFactory.getReflectionFactory()
                .newConstructorForSerialization(GyroscopeSensorBlockEntity.class, objectConstructor).newInstance();
        java.lang.reflect.Field levelField = BlockEntity.class.getDeclaredField("level");
        levelField.setAccessible(true);
        levelField.set(gyro, mockLevel);
        java.lang.reflect.Field posField = BlockEntity.class.getDeclaredField("worldPosition");
        posField.setAccessible(true);
        posField.set(gyro, gyroPos);
        org.mockito.Mockito.when(mockLevel.getBlockEntity(gyroPos)).thenReturn(gyro);

        MainComputerBlockEntity mockComputer = org.mockito.Mockito.mock(MainComputerBlockEntity.class);
        org.mockito.Mockito.when(mockComputer.getGyroscopePos(0)).thenReturn(gyroPos);

        Quaterniond q = shipQuat(Direction.NORTH, -135, 30, -15);
        dev.ryanhcode.sable.companion.SubLevelAccess access = org.mockito.Mockito.mock(dev.ryanhcode.sable.companion.SubLevelAccess.class);
        org.mockito.Mockito.when(access.getLogicalPose()).thenReturn(
                new dev.ryanhcode.sable.companion.DummyPose(new dev.ryanhcode.sable.companion.DummyQuaternion(q.x, q.y, q.z, q.w)));
        dev.ryanhcode.sable.companion.SableCompanion.mockSubLevelAccess = access;

        EvaluationContext ctx = new EvaluationContext(mockLevel, BlockPos.ZERO, mockComputer, null);
        assertEquals(30.0, num(gyroNode.evaluate("Pitch", Map.of(), ctx)), 1e-6);
        assertEquals(-15.0, num(gyroNode.evaluate("Roll", Map.of(), ctx)), 1e-6);
        assertEquals(-135.0, num(gyroNode.evaluate("Yaw", Map.of(), ctx)), 1e-6);
        assertEquals(30.0, num(gyroNode.evaluate("pitch_x", Map.of(), ctx)), 1e-6);
        assertEquals(-15.0, num(gyroNode.evaluate("pitch_z", Map.of(), ctx)), 1e-6);

        dev.ryanhcode.sable.companion.SableCompanion.mockSubLevelAccess = null;
        assertEquals(0L, gyroNode.evaluate("Yaw", Map.of(), ctx));
    }

    private static double[] bodyToWorld(Quaterniond q, Direction forward, double yaw, double pitch, double dist) {
        double fx = forward.getStepX();
        double fz = forward.getStepZ();
        double cp = Math.cos(Math.toRadians(pitch));
        double fwd = cp * Math.cos(Math.toRadians(yaw));
        double right = cp * Math.sin(Math.toRadians(yaw));
        double up = Math.sin(Math.toRadians(pitch));
        org.joml.Vector3d v = new org.joml.Vector3d(fwd * fx - right * fz, up, fwd * fz + right * fx).mul(dist);
        q.transform(v);
        return new double[]{v.x, v.y, v.z};
    }

    private static double[] target(Quaterniond q, Direction forward, double tx, double ty, double tz) {
        return GyroscopeTargetNode.compute(new double[]{q.x, q.y, q.z, q.w}, forward, 0, 0, 0, tx, ty, tz);
    }

    @Test
    public void gyroTargetOnLevelShipFacingNorth() {
        Quaterniond id = new Quaterniond();
        double[] ahead = target(id, Direction.NORTH, 0, 0, -10);
        assertArrayEquals(new double[]{0, 0, 0, 10}, ahead, 1e-9);
        double[] right = target(id, Direction.NORTH, 10, 0, 0);
        assertArrayEquals(new double[]{90, 0, 90, 10}, right, 1e-9);
        double[] left = target(id, Direction.NORTH, -10, 0, 0);
        assertArrayEquals(new double[]{-90, 0, -90, 10}, left, 1e-9);
        double[] above = target(id, Direction.NORTH, 0, 10, 0);
        assertEquals(90.0, above[1], 1e-9);
        assertEquals(0.0, above[2], 1e-9);
        double[] below = target(id, Direction.NORTH, 0, -10, 0);
        assertEquals(-90.0, below[1], 1e-9);
        assertEquals(180.0, below[2], 1e-9);
        double[] behind = target(id, Direction.NORTH, 0, 0, 10);
        assertEquals(180.0, behind[0], 1e-9);
        assertEquals(0.0, behind[1], 1e-9);
        double[] upAhead = target(id, Direction.NORTH, 0, 10, -10);
        assertEquals(0.0, upAhead[0], 1e-9);
        assertEquals(45.0, upAhead[1], 1e-9);
        assertArrayEquals(new double[]{0, 0, 0, 0}, target(id, Direction.NORTH, 0, 0, 0), 1e-12);
    }

    @Test
    public void gyroTargetRecoversBodyAnglesForAnyAttitude() {
        Random rnd = new Random(42);
        for (Direction f : HORIZONTALS) {
            for (int i = 0; i < 300; i++) {
                double shipYaw = rnd.nextDouble() * 360 - 180;
                double shipPitch = rnd.nextDouble() * 178 - 89;
                double shipRoll = rnd.nextDouble() * 360 - 180;
                double tYaw = rnd.nextDouble() * 358 - 179;
                double tPitch = rnd.nextDouble() * 160 - 80;
                double dist = 1 + rnd.nextDouble() * 500;
                Quaterniond q = shipQuat(f, shipYaw, shipPitch, shipRoll);
                double[] w = bodyToWorld(q, f, tYaw, tPitch, dist);
                double[] out = target(q, f, w[0], w[1], w[2]);
                String ctx = f + " ship=" + shipYaw + "/" + shipPitch + "/" + shipRoll + " target=" + tYaw + "/" + tPitch;
                assertAngle(tYaw, out[0], 1e-4, "yaw " + ctx);
                assertEquals(tPitch, out[1], 1e-4, "pitch " + ctx);
                double right = Math.cos(Math.toRadians(tPitch)) * Math.sin(Math.toRadians(tYaw));
                double up = Math.sin(Math.toRadians(tPitch));
                assertAngle(Math.toDegrees(Math.atan2(right, up)), out[2], 1e-4, "bank " + ctx);
                assertEquals(dist, out[3], 1e-5, "distance " + ctx);
            }
        }
    }

    @Test
    public void gyroTargetOnLevelShipMatchesPosToRotMinusHeading() {
        Random rnd = new Random(7);
        for (Direction f : HORIZONTALS) {
            for (int i = 0; i < 200; i++) {
                double heading = rnd.nextDouble() * 360 - 180;
                double tx = rnd.nextDouble() * 200 - 100;
                double ty = rnd.nextDouble() * 200 - 100;
                double tz = rnd.nextDouble() * 200 - 100;
                double[] p2r = PosToRotNode.compute(0, 0, 0, tx, ty, tz);
                double[] out = target(shipQuat(f, heading, 0, 0), f, tx, ty, tz);
                assertAngle(p2r[0] - heading, out[0], 1e-4, "yaw " + f + " heading=" + heading);
                assertEquals(p2r[1], out[1], 1e-4, "pitch " + f + " heading=" + heading);
            }
        }
    }

    @Test
    public void gyroTargetFlipsWhenUpsideDown() {
        Quaterniond inverted = shipQuat(Direction.NORTH, 0, 0, 180);
        double[] skyTarget = target(inverted, Direction.NORTH, 0, 10, 0);
        assertEquals(-90.0, skyTarget[1], 1e-6);
        double[] east = target(inverted, Direction.NORTH, 10, 0, 0);
        assertAngle(-90.0, east[0], 1e-6, "east target is on the left when inverted");
        double[] ahead = target(inverted, Direction.NORTH, 0, 0, -10);
        assertAngle(0.0, ahead[0], 1e-6, "ahead stays ahead");
        assertEquals(0.0, ahead[1], 1e-6);

        Quaterniond bankedRight = shipQuat(Direction.NORTH, 0, 0, 90);
        double[] eastBanked = target(bankedRight, Direction.NORTH, 10, 0, 0);
        assertEquals(0.0, eastBanked[2], 1e-6);
        assertEquals(90.0, eastBanked[1], 1e-6);
    }

    @Test
    public void gyroTargetNodeReadsGyroscopeAndInputs() throws Exception {
        GyroscopeTargetNode node = new GyroscopeTargetNode("t1", 0, 0);
        assertEquals("gyroscope_target", node.getType());
        assertEquals(java.util.List.of("x", "y", "z"), node.getInputPorts());
        assertEquals(java.util.List.of("yaw", "pitch", "bank", "distance"), node.getOutputPorts());
        assertEquals(0L, node.evaluate("yaw", Map.of(), new EvaluationContext(null, null, null, null)));

        node.setGyroIndex(3);
        GyroscopeTargetNode copy = new GyroscopeTargetNode("t2", 0, 0);
        copy.loadProperties(node.saveProperties());
        assertEquals(3, copy.getGyroIndex());
        copy.loadProperties(new net.minecraft.nbt.CompoundTag());
        assertEquals(0, copy.getGyroIndex());

        net.minecraft.world.level.Level mockLevel = org.mockito.Mockito.mock(net.minecraft.world.level.Level.class);
        BlockPos gyroPos = new BlockPos(10, 64, -20);
        java.lang.reflect.Constructor<Object> objectConstructor = Object.class.getDeclaredConstructor();
        GyroscopeSensorBlockEntity gyro = (GyroscopeSensorBlockEntity) sun.reflect.ReflectionFactory.getReflectionFactory()
                .newConstructorForSerialization(GyroscopeSensorBlockEntity.class, objectConstructor).newInstance();
        java.lang.reflect.Field levelField = BlockEntity.class.getDeclaredField("level");
        levelField.setAccessible(true);
        levelField.set(gyro, mockLevel);
        java.lang.reflect.Field posField = BlockEntity.class.getDeclaredField("worldPosition");
        posField.setAccessible(true);
        posField.set(gyro, gyroPos);
        org.mockito.Mockito.when(mockLevel.getBlockEntity(gyroPos)).thenReturn(gyro);

        MainComputerBlockEntity mockComputer = org.mockito.Mockito.mock(MainComputerBlockEntity.class);
        org.mockito.Mockito.when(mockComputer.getGyroscopePos(0)).thenReturn(gyroPos);
        EvaluationContext ctx = new EvaluationContext(mockLevel, BlockPos.ZERO, mockComputer, null);

        GyroscopeTargetNode live = new GyroscopeTargetNode("t3", 0, 0);
        Map<String, Object> north = Map.of("x", 10.5, "y", 64.5, "z", -29.5);
        assertEquals(0.0, num(live.evaluate("yaw", north, ctx)), 1e-6);
        assertEquals(10.0, num(live.evaluate("distance", north, ctx)), 1e-6);

        Quaterniond q = shipQuat(Direction.NORTH, 90, 0, 0);
        dev.ryanhcode.sable.companion.SubLevelAccess access = org.mockito.Mockito.mock(dev.ryanhcode.sable.companion.SubLevelAccess.class);
        org.mockito.Mockito.when(access.getLogicalPose()).thenReturn(
                new dev.ryanhcode.sable.companion.DummyPose(new dev.ryanhcode.sable.companion.DummyQuaternion(q.x, q.y, q.z, q.w)));
        dev.ryanhcode.sable.companion.SableCompanion.mockSubLevelAccess = access;

        Map<String, Object> south = Map.of("x", "10.5", "y", 74.5, "z", -9.5);
        assertEquals(90.0, num(live.evaluate("yaw", south, ctx)), 1e-6);
        assertEquals(45.0, num(live.evaluate("pitch", south, ctx)), 1e-6);
        assertEquals(Math.sqrt(200.0), num(live.evaluate("distance", south, ctx)), 1e-5);
        assertEquals(45.0, num(live.evaluate("bank", south, ctx)), 1e-6);

        Map<String, Object> alias = Map.of("target_x", 10.5, "target_y", 64.5, "target_z", -9.5);
        assertEquals(90.0, num(live.evaluate("yaw", alias, ctx)), 1e-6);
        assertEquals(0L, live.evaluate("unknown", alias, ctx));

        live.setGyroIndex(1);
        assertEquals(0L, live.evaluate("yaw", south, ctx));
    }

    @Test
    public void atan2NodeIsMathematicalAtan2InDegrees() {
        Atan2Node atan2 = new Atan2Node("a", 0, 0);
        assertEquals(0L, atan2.evaluate("result", Map.of("y", 0.0, "x", 1.0), null));
        assertEquals(0L, atan2.evaluate("result", Map.of("y", 0.0, "x", 0.0), null));
        assertEquals(45L, atan2.evaluate("result", Map.of("y", 1.0, "x", 1.0), null));
        assertEquals(90L, atan2.evaluate("result", Map.of("y", 1.0, "x", 0.0), null));
        assertEquals(135L, atan2.evaluate("result", Map.of("y", 1.0, "x", -1.0), null));
        assertEquals(180L, atan2.evaluate("result", Map.of("y", 0.0, "x", -1.0), null));
        assertEquals(180L, atan2.evaluate("result", Map.of("y", -0.0, "x", -1.0), null));
        assertEquals(180L, atan2.evaluate("result", Map.of("y", -1e-15, "x", -1.0), null));
        assertEquals(-135L, atan2.evaluate("result", Map.of("y", -1.0, "x", -1.0), null));
        assertEquals(-90L, atan2.evaluate("result", Map.of("y", -1.0, "x", 0.0), null));
        assertEquals(-45L, atan2.evaluate("result", Map.of("y", -1.0, "x", 1.0), null));
        assertEquals(30L, atan2.evaluate("result", Map.of("y", 1.0, "x", Math.sqrt(3.0)), null));
        assertEquals(90L, atan2.evaluate("result", Map.of("y", "2,5", "x", "0"), null));
        assertEquals(0L, atan2.evaluate("result", null, null));
        for (int deg = -720; deg <= 720; deg += 5) {
            double rad = Math.toRadians(deg);
            double res = num(atan2.evaluate("result", Map.of("y", Math.sin(rad), "x", Math.cos(rad)), null));
            assertAngle(deg, res, 1e-6, "atan2 at " + deg);
            assertTrue(res > -180.0 && res <= 180.0);
        }
    }

    @Test
    public void atan2OfDxAndMinusDzGivesCompassHeading() {
        Atan2Node atan2 = new Atan2Node("a", 0, 0);
        PosToRotNode p2r = new PosToRotNode("p", 0, 0);
        Random rnd = new Random(7);
        for (int i = 0; i < 100; i++) {
            double dx = rnd.nextDouble() * 200 - 100, dz = rnd.nextDouble() * 200 - 100;
            double viaAtan2 = num(atan2.evaluate("result", Map.of("y", dx, "x", -dz), null));
            double viaP2r = num(p2r.evaluate("yaw", p2r(0, 0, 0, dx, 0, dz), null));
            assertAngle(viaP2r, viaAtan2, 1e-6, "heading");
        }
    }

    @Test
    public void degreeVectorReturnsShortestSignedDifference() {
        DegreeVectorNode node = new DegreeVectorNode("d", 0, 0);
        assertEquals(20L, node.evaluate("result", Map.of("a", 170.0, "b", -170.0), null));
        assertEquals(-20L, node.evaluate("result", Map.of("a", -170.0, "b", 170.0), null));
        assertEquals(180L, node.evaluate("result", Map.of("a", 0.0, "b", 180.0), null));
        assertEquals(180L, node.evaluate("result", Map.of("a", 0.0, "b", -180.0), null));
        assertEquals(0L, node.evaluate("result", Map.of("a", 10.0, "b", 370.0), null));
        assertEquals(-90L, node.evaluate("result", Map.of("a", 90.0, "b", 0.0), null));
        assertEquals(0L, node.evaluate("result", Map.of(), null));
    }

    @Test
    public void trigNodesTakeDegreesAndReturnCleanValues() {
        SinNode sin = new SinNode("s", 0, 0);
        CosNode cos = new CosNode("c", 0, 0);
        TanNode tan = new TanNode("t", 0, 0);
        CtgNode ctg = new CtgNode("g", 0, 0);
        assertEquals(0L, sin.evaluate("result", Map.of("number", 180.0), null));
        assertEquals(0L, sin.evaluate("result", Map.of("number", 360.0), null));
        assertEquals(1L, sin.evaluate("result", Map.of("number", 90.0), null));
        assertEquals(-1L, sin.evaluate("result", Map.of("number", -90.0), null));
        assertEquals(0.5, num(sin.evaluate("result", Map.of("number", 30.0), null)), 1e-12);
        assertEquals(0.5, num(sin.evaluate("result", Map.of("number", 390.0), null)), 1e-12);
        assertEquals(0L, cos.evaluate("result", Map.of("number", 90.0), null));
        assertEquals(-1L, cos.evaluate("result", Map.of("number", 180.0), null));
        assertEquals(0.5, num(cos.evaluate("result", Map.of("number", 60.0), null)), 1e-12);
        assertEquals(1L, tan.evaluate("result", Map.of("number", 45.0), null));
        assertEquals(0L, tan.evaluate("result", Map.of("number", 90.0), null));
        assertEquals(0L, tan.evaluate("result", Map.of("number", 180.0), null));
        assertEquals(1L, ctg.evaluate("result", Map.of("number", 45.0), null));
        assertEquals(0L, ctg.evaluate("result", Map.of("number", 0.0), null));
        assertEquals(0L, ctg.evaluate("result", Map.of("number", 90.0), null));
        assertEquals(0.5, num(sin.evaluate("result", Map.of("number", "30,0"), null)), 1e-12);
        assertEquals(0L, sin.evaluate("result", null, null));
    }

    @Test
    public void customExpressionTrigIsConsistentlyInRadians() {
        assertEquals(Math.PI, num(ExpressionEvaluator.evaluate("atan2(0, -1)", Map.of())), 1e-12);
        assertEquals(-Math.PI / 2, num(ExpressionEvaluator.evaluate("atan2(-1, 0)", Map.of())), 1e-12);
        assertEquals(45.0, num(ExpressionEvaluator.evaluate("deg(atan2(1, 1))", Map.of())), 1e-9);
        assertEquals(Math.sqrt(0.5), num(ExpressionEvaluator.evaluate("sin(atan2(1, 1))", Map.of())), 1e-12);
        assertEquals(0.5, num(ExpressionEvaluator.evaluate("sin(rad(30))", Map.of())), 1e-12);
        assertEquals(30.0, num(ExpressionEvaluator.evaluate("deg(asin(0.5))", Map.of())), 1e-9);
        assertEquals(60.0, num(ExpressionEvaluator.evaluate("deg(acos(0.5))", Map.of())), 1e-9);
        assertEquals(45.0, num(ExpressionEvaluator.evaluate("deg(atan(1))", Map.of())), 1e-9);
        assertEquals(5.0, num(ExpressionEvaluator.evaluate("hypot(3, 4)", Map.of())), 1e-12);
        assertEquals(-90.0, num(ExpressionEvaluator.evaluate("wrap(270)", Map.of())), 1e-12);
        assertEquals(180.0, num(ExpressionEvaluator.evaluate("wrap(-180)", Map.of())), 1e-12);
        assertEquals(-1.0, num(ExpressionEvaluator.evaluate("sign(-7)", Map.of())), 1e-12);
        assertEquals(10.0, num(ExpressionEvaluator.evaluate("clamp(15, 0, 10)", Map.of())), 1e-12);
        assertEquals(0.0, num(ExpressionEvaluator.evaluate("clamp(-3, 0, 10)", Map.of())), 1e-12);
        assertEquals(0.0, num(ExpressionEvaluator.evaluate("atan2(0, 0)", Map.of())), 1e-12);
    }

    public static class FakeCannonEntity {
        private final Direction initial;
        private final double yaw;
        private final double pitch;

        public FakeCannonEntity(Direction initial, double yaw, double pitch) {
            this.initial = initial;
            this.yaw = yaw;
            this.pitch = pitch;
        }

        public Direction getInitialOrientation() {
            return initial;
        }

        public Vec3 applyRotation(Vec3 v, float partial) {
            double[] d = AngleMath.direction(yaw, pitch);
            return new Vec3(d[0], d[1], d[2]);
        }
    }

    public static class FakeCannonMountBlockEntity extends BlockEntity {
        public FakeCannonEntity entity;

        public FakeCannonMountBlockEntity() {
            super(null, BlockPos.ZERO, null);
        }

        public FakeCannonEntity getContraption() {
            return entity;
        }
    }

    @Test
    public void cannonAimUsesRealBarrelDirection() throws Exception {
        java.lang.reflect.Constructor<Object> objectConstructor = Object.class.getDeclaredConstructor();
        FakeCannonMountBlockEntity be = (FakeCannonMountBlockEntity) sun.reflect.ReflectionFactory.getReflectionFactory()
                .newConstructorForSerialization(FakeCannonMountBlockEntity.class, objectConstructor).newInstance();
        assertNull(CBCIntegrationHelper.getWorldAim(null, be));

        be.entity = new FakeCannonEntity(Direction.SOUTH, 120.0, 15.0);
        double[] aim = CBCIntegrationHelper.getWorldAim(null, be);
        assertNotNull(aim);
        assertEquals(120.0, aim[0], 1e-6);
        assertEquals(15.0, aim[1], 1e-6);

        be.entity = new FakeCannonEntity(Direction.NORTH, -179.5, -5.0);
        aim = CBCIntegrationHelper.getWorldAim(null, be);
        assertEquals(-179.5, aim[0], 1e-6);
        assertEquals(-5.0, aim[1], 1e-6);
    }
}
