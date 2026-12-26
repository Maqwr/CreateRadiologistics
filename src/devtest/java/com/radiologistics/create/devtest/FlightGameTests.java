package com.radiologistics.create.devtest;

import com.radiologistics.create.block.MainComputerBlockEntity;
import com.radiologistics.create.devtest.GraphBuilder.Ref;
import com.radiologistics.create.node.nodes.NumberNode;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

@GameTestHolder("radiologistics")
@PrefixGameTestTemplate(false)
public final class FlightGameTests {
    private FlightGameTests() {
    }

    static String scenario() {
        return System.getProperty("radiologistics.devtest.scenario", "autopilot");
    }

    static String f(double v) {
        return String.format(Locale.US, "%.3f", v);
    }

    public static void forceArea(ServerLevel level, int x0, int z0, int x1, int z1) {
        for (int cx = Math.min(x0, x1) >> 4; cx <= Math.max(x0, x1) >> 4; cx++) {
            for (int cz = Math.min(z0, z1) >> 4; cz <= Math.max(z0, z1) >> 4; cz++) {
                level.setChunkForced(cx, cz, true);
            }
        }
    }

    public static int groundY(ServerLevel level, int x, int z) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    static void runway(ServerLevel level, int tx, int tz, int bx, int bz, int length, int y) {
        double dx = bx - tx;
        double dz = bz - tz;
        double len = Math.max(1, Math.sqrt(dx * dx + dz * dz));
        dx /= len;
        dz /= len;
        BlockState stone = net.minecraft.world.level.block.Blocks.SMOOTH_STONE.defaultBlockState();
        for (double s = 0; s <= Math.min(length, len); s += 0.5) {
            for (double w = -8; w <= 8; w += 0.5) {
                level.setBlock(BlockPos.containing(tx + 0.5 + dx * s - dz * w, y, tz + 0.5 + dz * s + dx * w), stone, 2);
            }
        }
    }

    static void platform(ServerLevel level, int x0, int z0, int x1, int z1, int y) {
        BlockState stone = net.minecraft.world.level.block.Blocks.SMOOTH_STONE.defaultBlockState();
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                level.setBlock(new BlockPos(x, y, z), stone, 2);
            }
        }
    }

    static void followChunks(ServerLevel level, double x, double z, int radius, Set<Long> forced) {
        int cx = ((int) Math.floor(x)) >> 4;
        int cz = ((int) Math.floor(z)) >> 4;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                long key = ChunkPos.asLong(cx + dx, cz + dz);
                if (forced.add(key)) level.setChunkForced(cx + dx, cz + dz, true);
            }
        }
    }

    static double speedOf(BlockEntity be) {
        return be instanceof KineticBlockEntity k ? k.getSpeed() : Double.NaN;
    }

    static void setNumber(TestPlane plane, String id, double value) {
        MainComputerBlockEntity c = plane.computer();
        if (c != null && c.getGraph().getNodes().get(id) instanceof NumberNode n) n.setValue(value);
    }

    static Object nodeValue(TestPlane plane, String id) {
        MainComputerBlockEntity c = plane.computer();
        if (c == null || !(c.getGraph().getNodes().get(id) instanceof NumberNode n)) return null;
        return n.getValue();
    }

    @GameTest(template = "empty", timeoutTicks = 3000)
    public static void probe(GameTestHelper helper) {
        if (!scenario().equals("probe")) {
            helper.succeed();
            return;
        }
        ServerLevel level = helper.getLevel();
        Map<String, String> args = DevArgs.fromSystem();
        int bx = 0;
        int bz = 64;
        Set<Long> forced = new HashSet<>();
        forceArea(level, bx - 48, bz - 300, bx + 48, bz + 48);
        int h = groundY(level, bx, bz);
        BlockPos origin = new BlockPos(bx, h, bz);
        FlightRecorder.LOG.info("[probe] ground {} block {}", h, level.getBlockState(origin.below()));

        GraphBuilder g = new GraphBuilder();
        g.number("thr", 0, 0, 0);
        g.linkOut("throttle", TestPlane.THROTTLE_FREQ_1, TestPlane.THROTTLE_FREQ_2, 200, 0);
        g.link("thr", "value", "throttle", "power");
        for (int i = 0; i < 4; i++) {
            String side = TestPlane.VECTOR_SIDES[i];
            g.number("vec_" + side, 0, 0, 60 + 40 * i);
            g.linkOut("vector_" + side, TestPlane.VECTOR_FREQ_1, TestPlane.VECTOR_FREQ_2[i], 200, 60 + 40 * i);
            g.link("vec_" + side, "value", "vector_" + side, "power");
        }
        g.number("tl", 0, 0, 240);
        g.number("tr", 0, 0, 280);
        g.servo("servo_l", 0, 200, 240);
        g.servo("servo_r", 1, 200, 280);
        g.link("tl", "value", "servo_l", "angle");
        g.link("tr", "value", "servo_r", "angle");
        g.linkIn("engage_in", TestPlane.ENGAGE_FREQ_1, TestPlane.ENGAGE_FREQ_2, 0, 340);
        g.setVar("set_engage", "engage", 200, 340);
        g.link("engage_in", "value", "set_engage", "value");
        g.variable("engage", 0);

        PlaneSession session = new PlaneSession(level, origin, g.build(), "probe");
        TestPlane plane = session.plane();
        DevArgs.apply(plane, args);
        FlightRecorder rec = new FlightRecorder("probe");
        AtomicInteger ready = new AtomicInteger(-1);
        double[] last = new double[3];
        int throttleOn = Integer.parseInt(args.getOrDefault("thr", "15"));
        int vecStart = Integer.parseInt(args.getOrDefault("vecStart", "100000"));
        String vecSide = args.getOrDefault("vecSide", "down");
        double tailDeflect = Double.parseDouble(args.getOrDefault("tail", "0"));
        int tailStart = Integer.parseInt(args.getOrDefault("tailStart", "100000"));
        int end = Integer.parseInt(args.getOrDefault("end", "900"));
        int thrOff = Integer.parseInt(args.getOrDefault("thrOff", "100000"));
        boolean pitchMode = args.getOrDefault("tailMode", "roll").equals("pitch");

        helper.onEachTick(() -> {
            try {
                PlaneSession.State st = session.tick();
                if (st == PlaneSession.State.FAILED) {
                    rec.close();
                    helper.fail(session.failure());
                    return;
                }
                if (st != PlaneSession.State.READY) return;
                int rt = ready.incrementAndGet();
                FlightRecorder.Sample s = FlightRecorder.sample(level, plane, rt);
                rec.write(s);
                if (rt % 10 == 0) followChunks(level, s.x(), s.z(), 2, forced);
                if (rt == 20) plane.setLever(true);
                if (rt == 40) setNumber(plane, "thr", throttleOn);
                if (rt == thrOff) setNumber(plane, "thr", 0);
                if (rt == vecStart) setNumber(plane, "vec_" + vecSide, 15);
                if (rt == vecStart + 30) setNumber(plane, "vec_" + vecSide, 0);
                if (rt == tailStart) {
                    setNumber(plane, "tl", tailDeflect);
                    setNumber(plane, "tr", pitchMode ? -tailDeflect : tailDeflect);
                }
                if (rt == tailStart + Integer.parseInt(args.getOrDefault("tailHold", "30"))) {
                    setNumber(plane, "tl", 0);
                    setNumber(plane, "tr", 0);
                }
                if (s.y() - h > 30) setNumber(plane, "thr", 0);
                if (rt % 10 == 0) {
                    double ax = (s.vx() - last[0]) / 0.5, ay = (s.vy() - last[1]) / 0.5, az = (s.vz() - last[2]) / 0.5;
                    FlightRecorder.LOG.info("[probe] t={} pos=({}, {}, {}) v=({}, {}, {}) |v|={} a=({}, {}, {}) p/r/y=({}, {}, {}) thr={} thrust={} fe={} eng={} alt={} servo={}/{} engage={}",
                            rt, f(s.x()), f(s.y() - h), f(s.z()), f(s.vx()), f(s.vy()), f(s.vz()), f(s.speed()), f(ax), f(ay), f(az),
                            f(s.pitch()), f(s.roll()), f(s.yaw()), s.throttle(), f(s.thrust()), s.energy(),
                            f(speedOf(plane.be("engine"))), f(speedOf(plane.be("alternator"))),
                            f(s.servoAngle()[0]), f(s.servoAngle()[1]), s.vars().get("engage"));
                    last[0] = s.vx();
                    last[1] = s.vy();
                    last[2] = s.vz();
                }
                if (rt == end) {
                    rec.close();
                    helper.succeed();
                }
            } catch (Exception e) {
                FlightRecorder.LOG.error("[probe] tick failed", e);
                rec.close();
                helper.fail("exception " + e);
            }
        });
    }

    @SuppressWarnings("unchecked")
    static Map<String, Map<String, Object>> evalCache(TestPlane plane) {
        MainComputerBlockEntity c = plane.computer();
        if (c == null) return Map.of();
        try {
            java.lang.reflect.Field field = c.getGraph().getClass().getDeclaredField("evalCache");
            field.setAccessible(true);
            return (Map<String, Map<String, Object>>) field.get(c.getGraph());
        } catch (ReflectiveOperationException e) {
            return Map.of();
        }
    }

    static String pressure(ServerLevel level, double y) {
        return f(dev.ryanhcode.sable.physics.config.dimension_physics.DimensionPhysicsData.getAirPressure(level, new org.joml.Vector3d(0, y, 0)));
    }

    static String thrusterInfo(dev.propulsionteam.propulsionsimulated.content.thruster.vector_thruster.VectorThrusterBlockEntity t) {
        if (t == null) return "none";
        return String.format("%.2f/%.2f/%d/%d", t.getThrottle(), t.getCurrentThrust(), t.getEnergyHandler(null).getEnergyStored(), t.getEmptyBlocks());
    }

    static double out(Map<String, Map<String, Object>> cache, String node, String port) {
        Map<String, Object> m = cache.get(node);
        Object v = m == null ? null : m.get(port);
        if (v instanceof Number n) return n.doubleValue();
        if (v instanceof Boolean b) return b ? 1 : 0;
        return Double.NaN;
    }

    @GameTest(template = "empty", timeoutTicks = 12000)
    public static void autopilot(GameTestHelper helper) {
        if (!scenario().equals("autopilot")) {
            helper.succeed();
            return;
        }
        ServerLevel level = helper.getLevel();
        Map<String, String> args = DevArgs.fromSystem();
        AutopilotScheme ap = new AutopilotScheme();
        DevArgs.apply(ap, args);
        int bx = 0;
        int bz = 64;
        Set<Long> forced = new HashSet<>();
        forceArea(level, bx - 48, bz - 64, bx + 48, bz + 48);
        followChunks(level, ap.targetX, ap.targetZ, 3, forced);
        if (args.containsKey("groundY")) {
            int gy = Integer.parseInt(args.get("groundY"));
            int tx0 = (int) Math.floor(ap.targetX);
            int tz0 = (int) Math.floor(ap.targetZ);
            platform(level, bx - 6, bz - 140, bx + 6, bz + 14, gy - 1);
            platform(level, tx0 - 40, tz0 - 40, tx0 + 40, tz0 + 40, gy - 1);
            runway(level, tx0, tz0, bx, bz, 400, gy - 1);
        }
        int h = groundY(level, bx, bz);
        int th = groundY(level, (int) Math.floor(ap.targetX), (int) Math.floor(ap.targetZ));
        ap.targetY = th;
        level.setBlock(new BlockPos((int) Math.floor(ap.targetX), th, (int) Math.floor(ap.targetZ)), net.minecraft.world.level.block.Blocks.REDSTONE_TORCH.defaultBlockState(), 2);
        BlockPos origin = new BlockPos(bx, h, bz);
        FlightRecorder.LOG.info("[ap] start {} target ({}, {}, {}) args {}", origin, ap.targetX, ap.targetY, ap.targetZ, args);
        FlightRecorder.LOG.info("[ap] sea level {} pressure ground {} y137 {} y265 {} y300 {}", level.getSeaLevel(), pressure(level, h), pressure(level, 137), pressure(level, 265), pressure(level, 300));

        PlaneSession session = new PlaneSession(level, origin, ap.build(), "ap");
        TestPlane plane = session.plane();
        if (DevArgs.apply(plane, args) > 0) plane.relayout();
        FlightRecorder rec = new FlightRecorder("autopilot");
        AtomicInteger ready = new AtomicInteger(-1);
        AtomicInteger still = new AtomicInteger();
        int limit = Integer.parseInt(args.getOrDefault("limit", "4000"));
        int logEvery = Integer.parseInt(args.getOrDefault("logEvery", "20"));
        int offTick = Integer.parseInt(args.getOrDefault("offTick", "-1"));
        double[] maxAlt = {Double.NEGATIVE_INFINITY};
        int[] lastDive = {-1};
        Vec3[] impact = {null};
        Vec3[] contact = {null};

        helper.onEachTick(() -> {
            try {
                PlaneSession.State st = session.tick();
                if (st == PlaneSession.State.FAILED) {
                    rec.close();
                    helper.fail(session.failure());
                    return;
                }
                if (st != PlaneSession.State.READY) return;
                int rt = ready.incrementAndGet();
                FlightRecorder.Sample s = FlightRecorder.sample(level, plane, rt);
                rec.write(s);
                if (rt % 10 == 0) followChunks(level, s.x(), s.z(), 3, forced);
                if (rt == 20) {
                    plane.setLever(true);
                    FlightRecorder.LOG.info("[ap] lever on");
                }
                if (rt == offTick) {
                    plane.setLever(false);
                    FlightRecorder.LOG.info("[ap] lever off");
                }
                Map<String, Map<String, Object>> c = evalCache(plane);
                double agl = out(c, "agl", "result");
                double dist = out(c, "distance", "result");
                maxAlt[0] = Math.max(maxAlt[0], agl);
                if (contact[0] == null && out(c, "dive", "result") > 0.5) {
                    Vec3 tip = plane.worldPoint("cargo");
                    if (tip.y - th < 1.5) {
                        contact[0] = tip;
                        FlightRecorder.LOG.info("[ap] t={} CONTACT nose ({}, {}, {}) miss {} m, speed {}, pitch {}", rt, f(tip.x), f(tip.y), f(tip.z),
                                f(Math.hypot(tip.x - ap.targetX, tip.z - ap.targetZ)), f(out(c, "speed", "result")), f(s.pitch()));
                    }
                }
                if (impact[0] == null && out(c, "landed", "result") > 0.5) {
                    impact[0] = plane.worldPoint("cargo");
                    FlightRecorder.LOG.info("[ap] t={} IMPACT nose ({}, {}, {}) miss {} m, speed {}, pitch {}", rt, f(impact[0].x), f(impact[0].y), f(impact[0].z),
                            f(Math.hypot(impact[0].x - ap.targetX, impact[0].z - ap.targetZ)), f(out(c, "speed", "result")), f(s.pitch()));
                }
                int dive = (int) out(c, "dive", "result");
                if (dive != lastDive[0] && rt > 20) {
                    FlightRecorder.LOG.info("[ap] t={} dive {} at ({}, {}, {}) agl {} dist {} speed {}", rt, dive,
                            f(s.x()), f(s.y()), f(s.z()), f(agl), f(dist), f(out(c, "speed", "result")));
                    lastDive[0] = dive;
                }
                if (rt % logEvery == 0) {
                    FlightRecorder.LOG.info("[ap] t={} pos=({}, {}, {}) agl={} dist={} spd={} vy={} p/r/y=({}, {}, {}) pCmd={} rCmd={} want={} pt={} ga={} thr={} elev={} ail={} vW/E/D/U={}/{}/{}/{} servo={}/{} T={} he={} land={} vc={} al={}",
                            rt, f(s.x()), f(s.y()), f(s.z()), f(agl), f(dist), f(out(c, "speed", "result")), f(out(c, "vy", "result")),
                            f(s.pitch()), f(s.roll()), f(s.yaw()), f(out(c, "pitch_cmd", "result")), f(out(c, "roll_cmd", "result")), f(out(c, "wanted_height", "result")), f(out(c, "path_target", "result")), f(out(c, "path_angle", "result")),
                            s.throttle(), f(out(c, "pitch_pid", "output")), f(out(c, "roll_pid", "output")),
                            out(c, "vector_west_level", "result"), out(c, "vector_east_level", "result"),
                            out(c, "vector_down_level", "result"), out(c, "vector_up_level", "result"),
                            f(s.servoAngle()[0]), f(s.servoAngle()[1]), thrusterInfo(plane.thruster()), f(out(c, "height_error", "result")), out(c, "landed", "result"), f(out(c, "speed_cmd", "result")), f(out(c, "alpha", "result")));
                }
                boolean stopped = rt > 60 && s.speed() < 0.3 && agl < 5.0;
                if (stopped && dist < 40) {
                    if (still.incrementAndGet() == 40) {
                        Vec3 nose = plane.worldPoint("cargo");
                        double miss = contact[0] != null ? Math.hypot(contact[0].x - ap.targetX, contact[0].z - ap.targetZ) : Double.NaN;
                        FlightRecorder.LOG.info("[ap] LANDED at ({}, {}, {}) target ({}, {}) contact miss {} m, nose at rest ({}, {}, {}), max agl {}, ticks {}, attitude p/r {} {}",
                                f(s.x()), f(s.y()), f(s.z()), f(ap.targetX), f(ap.targetZ), f(miss), f(nose.x), f(nose.y), f(nose.z), f(maxAlt[0]), rt, f(s.pitch()), f(s.roll()));
                        rec.close();
                        if (impact[0] == null) helper.fail("stopped without a touchdown");
                        else helper.succeed();
                    }
                } else {
                    still.set(0);
                }
                if (rt >= limit) {
                    rec.close();
                    helper.fail("autopilot did not land within " + limit + " ticks");
                }
            } catch (Exception e) {
                FlightRecorder.LOG.error("[ap] tick failed", e);
                rec.close();
                helper.fail("exception " + e);
            }
        });
    }

    @GameTest(template = "empty", timeoutTicks = 12000)
    public static void command(GameTestHelper helper) {
        if (!scenario().equals("command")) {
            helper.succeed();
            return;
        }
        ServerLevel level = helper.getLevel();
        Map<String, String> args = DevArgs.fromSystem();
        String export = args.get("export");
        if (export != null) {
            try {
                FlightRecorder.LOG.info("[cmd] scheme written to {}", AutopilotScheme.example().export(java.nio.file.Path.of(export)).toAbsolutePath());
            } catch (java.io.IOException e) {
                helper.fail("export failed: " + e);
                return;
            }
        }
        int px = 0;
        int pz = 76;
        Set<Long> forced = new HashSet<>();
        forceArea(level, px - 48, pz - 80, px + 48, pz + 32);
        int oz = pz - DevTestCommands.SPAWN_DISTANCE;
        double tz = oz - DevTestCommands.DEFAULT_TARGET_DISTANCE;
        followChunks(level, px, tz, 3, forced);
        int h = groundY(level, px, pz);
        CommandSourceStack source = level.getServer().createCommandSourceStack()
                .withLevel(level).withPosition(new Vec3(px + 0.5, h, pz + 0.5)).withPermission(4);
        level.getServer().getCommands().performPrefixedCommand(source, "rltest plane");
        PlaneSession session = DevTestCommands.last();
        if (session == null) {
            helper.fail("/rltest plane did not start a plane");
            return;
        }
        TestPlane plane = session.plane();
        AtomicInteger ready = new AtomicInteger(-1);
        AtomicInteger still = new AtomicInteger();
        int limit = Integer.parseInt(args.getOrDefault("limit", "4000"));
        Vec3[] cmdImpact = {null};

        helper.onEachTick(() -> {
            try {
                PlaneSession.State st = session.state();
                if (st == PlaneSession.State.FAILED) {
                    helper.fail(session.failure());
                    return;
                }
                if (st != PlaneSession.State.READY) return;
                int rt = ready.incrementAndGet();
                FlightRecorder.Sample s = FlightRecorder.sample(level, plane, rt);
                if (rt % 10 == 0) followChunks(level, s.x(), s.z(), 3, forced);
                if (rt == 20) plane.setLever(true);
                Map<String, Map<String, Object>> c = evalCache(plane);
                double agl = out(c, "agl", "result");
                double tx = nodeValue(plane, "target_x") instanceof Number n ? n.doubleValue() : Double.NaN;
                double tzz = nodeValue(plane, "target_z") instanceof Number n ? n.doubleValue() : Double.NaN;
                double tyy = nodeValue(plane, "target_y") instanceof Number n ? n.doubleValue() : Double.NaN;
                if (cmdImpact[0] == null && out(c, "dive", "result") > 0.5 && plane.worldPoint("cargo").y - tyy < 1.5) {
                    cmdImpact[0] = plane.worldPoint("cargo");
                    FlightRecorder.LOG.info("[cmd] t={} CONTACT nose ({}, {}, {}) miss {} m, pitch {}", rt, f(cmdImpact[0].x), f(cmdImpact[0].y), f(cmdImpact[0].z),
                            f(Math.hypot(cmdImpact[0].x - tx, cmdImpact[0].z - tzz)), f(s.pitch()));
                }
                if (rt % 100 == 0) {
                    FlightRecorder.LOG.info("[cmd] t={} pos=({}, {}, {}) agl={} target=({}, {})", rt, f(s.x()), f(s.y()), f(s.z()), f(agl), f(tx), f(tzz));
                }
                Vec3 nose = plane.worldPoint("cargo");
                double miss = Math.hypot(nose.x - tx, nose.z - tzz);
                if (rt > 60 && s.speed() < 0.3 && agl < 5.0 && miss < 40) {
                    if (still.incrementAndGet() == 40) {
                        miss = Math.hypot(cmdImpact[0] == null ? Double.NaN : cmdImpact[0].x - tx, cmdImpact[0] == null ? 0 : cmdImpact[0].z - tzz);
                        FlightRecorder.LOG.info("[cmd] LANDED at ({}, {}, {}) target ({}, {}) contact miss {} m, ticks {}, attitude p/r {} {}",
                                f(s.x()), f(s.y()), f(s.z()), f(tx), f(tzz), f(miss), rt, f(s.pitch()), f(s.roll()));
                        if (cmdImpact[0] == null) helper.fail("stopped without a touchdown");
                        else helper.succeed();
                    }
                } else {
                    still.set(0);
                }
                if (rt >= limit) helper.fail("plane did not land within " + limit + " ticks");
            } catch (Exception e) {
                FlightRecorder.LOG.error("[cmd] tick failed", e);
                helper.fail("exception " + e);
            }
        });
    }

    static String text(Map<String, Map<String, Object>> cache, String node, String port) {
        Map<String, Object> m = cache.get(node);
        Object v = m == null ? null : m.get(port);
        return v == null ? "" : String.valueOf(v);
    }

    @GameTest(template = "empty", timeoutTicks = 6000)
    public static void skybase(GameTestHelper helper) {
        if (!scenario().equals("skybase")) {
            helper.succeed();
            return;
        }
        ServerLevel level = helper.getLevel();
        Map<String, String> args = DevArgs.fromSystem();
        int bx = 0;
        int bz = 64;
        Set<Long> forced = new HashSet<>();
        forceArea(level, bx - 48, bz - 300, bx + 48, bz + 48);
        int h = groundY(level, bx, bz);
        BlockPos origin = new BlockPos(bx, h, bz);
        String baseName = args.getOrDefault("baseName", "Sky Base");

        GraphBuilder g = new GraphBuilder();
        Ref filter = g.text("carrier_name", baseName);
        g.node("detected_objects", "radar", 200, 0);
        g.connect(filter, "radar", "name");
        g.node("detected_objects", "radar_all", 200, 200);
        String[][] views = {{"radar", "count", "number_viewer"}, {"radar", "x", "number_viewer"}, {"radar", "y", "number_viewer"}, {"radar", "z", "number_viewer"}, {"radar", "name", "text_viewer"},
                {"radar_all", "count", "number_viewer"}, {"radar_all", "x", "number_viewer"}, {"radar_all", "y", "number_viewer"}, {"radar_all", "z", "number_viewer"}, {"radar_all", "name", "text_viewer"}};
        for (String[] v : views) {
            g.node(v[2], "view_" + v[0] + "_" + v[1], 400, 0);
            g.link(v[0], v[1], "view_" + v[0] + "_" + v[1], "value");
        }
        g.gyroPosition("pos", 0, 300);
        PlaneSession session = new PlaneSession(level, origin, g.build(), "sb");
        TestPlane plane = session.plane();
        plane.radar = true;
        DevArgs.apply(plane, args);
        plane.relayout();

        int baseY = Integer.parseInt(args.getOrDefault("baseY", "100"));
        int baseAhead = Integer.parseInt(args.getOrDefault("baseAhead", "150"));
        int baseSide = Integer.parseInt(args.getOrDefault("baseSide", "0"));
        int limit = Integer.parseInt(args.getOrDefault("limit", "400"));
        int logEvery = Integer.parseInt(args.getOrDefault("logEvery", "1"));
        AtomicInteger ready = new AtomicInteger(-1);
        SkyBase[] base = {null};

        helper.onEachTick(() -> {
            try {
                PlaneSession.State st = session.tick();
                if (st == PlaneSession.State.FAILED) {
                    helper.fail(session.failure());
                    return;
                }
                if (st != PlaneSession.State.READY) return;
                int rt = ready.incrementAndGet();
                if (rt == 0) {
                    SkyBase b = new SkyBase(level, new BlockPos(bx + baseSide, baseY, bz - baseAhead));
                    DevArgs.apply(b, args);
                    if (args.containsKey("baseHeading")) b.heading = SkyBase.direction(args.get("baseHeading"));
                    b.name = baseName;
                    if (args.containsKey("baseSpeed")) b.speed = Double.parseDouble(args.get("baseSpeed"));
                    forceArea(level, bx + baseSide - 64, bz - baseAhead - 64, bx + baseSide + 64, bz - baseAhead + 64);
                    b.build();
                    if (!b.assemble()) {
                        helper.fail(b.lastError());
                        return;
                    }
                    base[0] = b;
                    Object sub = b.subLevel();
                    String uid = String.valueOf(sub.getClass().getMethod("getUniqueId").invoke(sub));
                    FlightRecorder.LOG.info("[sb] base id {} getName {} helper {} sable loaded {}", uid, sub.getClass().getMethod("getName").invoke(sub),
                            com.radiologistics.create.compat.SableIntegrationHelper.getSubLevelName(level, b.deckPoint(b.length / 2.0, 0), uid), com.radiologistics.create.compat.SableIntegrationHelper.isLoaded());
                    FlightRecorder.LOG.info("[sb] base assembled name '{}' center {} heading {} speed {} plane radar facing {}", b.name, b.deckPoint(b.length / 2.0, 0), b.heading, b.speed, plane.radarFacing);
                }
                SkyBase b = base[0];
                if (b == null) return;
                b.drive();
                Vec3 center = b.deckPoint(b.length / 2.0, 0);
                if (rt % 10 == 0) followChunks(level, center.x, center.z, 3, forced);
                Map<String, Map<String, Object>> c = evalCache(plane);
                if (rt % logEvery == 0) {
                    Vec3 v = b.velocity();
                    FlightRecorder.LOG.info("[sb] t={} deck=({}, {}, {}) v=({}, {}, {}) seen={} at=({}, {}, {}) name='{}' all={} first='{}' ({}, {}, {})", rt,
                            f(center.x), f(center.y), f(center.z), f(v.x), f(v.y), f(v.z),
                            f(out(c, "radar", "count")), f(out(c, "radar", "x")), f(out(c, "radar", "y")), f(out(c, "radar", "z")), text(c, "radar", "name"),
                            f(out(c, "radar_all", "count")), text(c, "radar_all", "name"), f(out(c, "radar_all", "x")), f(out(c, "radar_all", "y")), f(out(c, "radar_all", "z")));
                }
                if (rt >= limit) helper.succeed();
            } catch (Exception e) {
                FlightRecorder.LOG.error("[sb] tick failed", e);
                helper.fail("exception " + e);
            }
        });
    }

    @GameTest(template = "empty", timeoutTicks = 14000)
    public static void carrier(GameTestHelper helper) {
        if (!scenario().equals("carrier")) {
            helper.succeed();
            return;
        }
        ServerLevel level = helper.getLevel();
        Map<String, String> args = DevArgs.fromSystem();
        int baseY = Integer.parseInt(args.getOrDefault("baseY", "40"));
        CarrierScheme cs = new CarrierScheme();
        cs.cruiseY = baseY + 20;
        DevArgs.apply(cs, args);
        if (args.containsKey("baseName")) cs.carrierName = args.get("baseName");
        String export = args.get("export");
        if (export != null) {
            try {
                FlightRecorder.LOG.info("[cv] scheme written to {}", new CarrierScheme().export(java.nio.file.Path.of(export)).toAbsolutePath());
            } catch (java.io.IOException e) {
                helper.fail("export failed: " + e);
                return;
            }
        }
        int bx = 0;
        int bz = 64;
        Set<Long> forced = new HashSet<>();
        forceArea(level, bx - 48, bz - 140, bx + 48, bz + 48);
        int h = groundY(level, bx, bz);
        int air = Integer.parseInt(args.getOrDefault("airStart", "0"));
        int leverTick = Integer.parseInt(args.getOrDefault("leverTick", "20"));
        int dropTick = Integer.parseInt(args.getOrDefault("dropTick", "0"));
        BlockPos origin = new BlockPos(bx, h + air, bz);
        FlightRecorder.LOG.info("[cv] start {} base Y {} args {}", origin, baseY, args);

        PlaneSession session = new PlaneSession(level, origin, cs.build(), "cv");
        TestPlane plane = session.plane();
        plane.radar = true;
        DevArgs.apply(plane, args);
        plane.relayout();
        java.util.List<BlockPos> stand = new java.util.ArrayList<>();
        if (air > 0) {
            net.minecraft.world.phys.AABB box = plane.bounds();
            for (int x = (int) Math.floor(box.minX); x < (int) Math.ceil(box.maxX); x++) {
                for (int z = (int) Math.floor(box.minZ); z < (int) Math.ceil(box.maxZ); z++) {
                    BlockPos sp = new BlockPos(x, origin.getY() - 1, z);
                    level.setBlock(sp, TestPlane.state("minecraft:glass"), 2);
                    stand.add(sp);
                }
            }
        }
        FlightRecorder rec = new FlightRecorder("carrier");
        int limit = Integer.parseInt(args.getOrDefault("limit", "6000"));
        int logEvery = Integer.parseInt(args.getOrDefault("logEvery", "20"));
        int baseAhead = Integer.parseInt(args.getOrDefault("baseAhead", "180"));
        int baseSide = Integer.parseInt(args.getOrDefault("baseSide", "0"));
        int spawnTick = Integer.parseInt(args.getOrDefault("spawnTick", "2500"));
        String baseName = args.getOrDefault("baseName", cs.carrierName);
        int hideAt = Integer.parseInt(args.getOrDefault("hideAt", "0"));
        int hideFor = Integer.parseInt(args.getOrDefault("hideFor", "0"));
        AtomicInteger ready = new AtomicInteger(-1);
        AtomicInteger onDeck = new AtomicInteger();
        SkyBase[] base = {null};
        SkyBase[] decoy = {null};
        Vec3[] last = {null};
        boolean[] touched = {false};

        helper.onEachTick(() -> {
            try {
                PlaneSession.State st = session.tick();
                if (st == PlaneSession.State.FAILED) {
                    rec.close();
                    helper.fail(session.failure());
                    return;
                }
                if (st != PlaneSession.State.READY) return;
                int rt = ready.incrementAndGet();
                FlightRecorder.Sample s = FlightRecorder.sample(level, plane, rt);
                rec.write(s);
                if (rt % 10 == 0) followChunks(level, s.x(), s.z(), 3, forced);
                if (rt == leverTick) {
                    plane.setLever(true);
                    FlightRecorder.LOG.info("[cv] lever on");
                }
                if (air > 0 && rt == dropTick) {
                    for (BlockPos sp : stand) level.setBlock(sp, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                    FlightRecorder.LOG.info("[cv] released in the air at Y {}", f(s.y()));
                }
                if (base[0] == null && (rt >= spawnTick || (rt > 40 && s.y() > baseY + 5))) {
                    double yawRad = Math.toRadians(s.yaw());
                    double fx = Math.sin(yawRad);
                    double fz = -Math.cos(yawRad);
                    int rx0 = (int) Math.floor(s.x() + fx * baseAhead - fz * baseSide);
                    int rz0 = (int) Math.floor(s.z() + fz * baseAhead + fx * baseSide);
                    SkyBase b = new SkyBase(level, new BlockPos(rx0, baseY, rz0));
                    DevArgs.apply(b, args);
                    b.name = baseName;
                    b.heading = SkyBase.direction(args.getOrDefault("baseHeading", "north"));
                    if (args.containsKey("baseSpeed")) b.speed = Double.parseDouble(args.get("baseSpeed"));
                    forceArea(level, rx0 - 64, rz0 - 64, rx0 + 64, rz0 + 64);
                    b.build();
                    if (!b.assemble()) {
                        rec.close();
                        helper.fail(b.lastError());
                        return;
                    }
                    base[0] = b;
                    String decoyName = args.get("decoy");
                    if (decoyName != null) {
                        int dx = (int) Math.floor(s.x() + fx * (baseAhead - 70) + fz * 25);
                        int dz = (int) Math.floor(s.z() + fz * (baseAhead - 70) - fx * 25);
                        SkyBase d = new SkyBase(level, new BlockPos(dx, baseY + 4, dz));
                        d.name = decoyName;
                        d.heading = SkyBase.direction(args.getOrDefault("decoyHeading", "west"));
                        d.speed = Double.parseDouble(args.getOrDefault("decoySpeed", "15"));
                        d.stripeBlock = "minecraft:red_concrete";
                        forceArea(level, dx - 64, dz - 64, dx + 64, dz + 64);
                        d.build();
                        if (!d.assemble()) {
                            rec.close();
                            helper.fail("decoy: " + d.lastError());
                            return;
                        }
                        decoy[0] = d;
                        FlightRecorder.LOG.info("[cv] decoy '{}' at {} heading {} speed {}", d.name, d.deckPoint(d.length / 2.0, 0), d.heading, d.speed);
                    }
                    FlightRecorder.LOG.info("[cv] t={} base '{}' at {} heading {} speed {} plane ({}, {}, {}) yaw {}", rt, b.name,
                            b.deckPoint(b.length / 2.0, 0), b.heading, b.speed, f(s.x()), f(s.y()), f(s.z()), f(s.yaw()));
                }
                SkyBase b = base[0];
                Map<String, Map<String, Object>> c = evalCache(plane);
                Vec3 p = new Vec3(s.x(), s.y(), s.z());
                double sT = Double.NaN, eT = Double.NaN, hT = Double.NaN, rel = Double.NaN;
                if (decoy[0] != null) {
                    decoy[0].drive();
                    if (rt % 10 == 0) {
                        Vec3 dc = decoy[0].deckPoint(decoy[0].length / 2.0, 0);
                        followChunks(level, dc.x, dc.z, 3, forced);
                    }
                }
                if (b != null && hideAt > 0 && rt == hideAt) {
                    SableProbe.setName(b.subLevel(), "Hidden");
                    FlightRecorder.LOG.info("[cv] t={} base hidden from the radar for {} ticks", rt, hideFor);
                }
                if (b != null && hideAt > 0 && hideFor > 0 && rt == hideAt + hideFor) {
                    SableProbe.setName(b.subLevel(), b.name);
                    FlightRecorder.LOG.info("[cv] t={} base back on the radar", rt);
                }
                if (b != null) {
                    b.drive();
                    Vec3 aim = b.deckPoint((b.length - 1) / 2.0 - cs.aimBack, 0);
                    Vec3 u = Vec3.atLowerCornerOf(b.heading.getNormal());
                    Vec3 n = Vec3.atLowerCornerOf(b.heading.getClockWise().getNormal());
                    Vec3 d = p.subtract(aim);
                    sT = d.dot(u);
                    eT = d.dot(n);
                    hT = d.y - cs.gearHeight;
                    Vec3 bv = b.velocity();
                    Vec3 pv = last[0] == null ? Vec3.ZERO : p.subtract(last[0]).scale(20);
                    rel = Math.hypot(pv.x - bv.x, pv.z - bv.z);
                    Vec3 center = b.deckPoint(b.length / 2.0, 0);
                    if (rt % 10 == 0) followChunks(level, center.x, center.z, 3, forced);
                    boolean landedNow = out(c, "landed", "result") > 0.5;
                    if (touched[0] && !landedNow) {
                        touched[0] = false;
                        onDeck.set(0);
                        FlightRecorder.LOG.info("[cv] t={} BOLTER: off the deck at along {} height {}, flying again", rt, f(sT), f(hT));
                    }
                    if (!touched[0] && landedNow) {
                        touched[0] = true;
                        FlightRecorder.LOG.info("[cv] t={} TOUCHDOWN along {} cross {} height {} rel speed {} pitch {} roll {} (scheme along {} cross {} gap {})", rt,
                                f(sT), f(eT), f(hT), f(rel), f(s.pitch()), f(s.roll()), f(out(c, "along", "result")), f(out(c, "cross", "result")), f(out(c, "deck_gap", "result")));
                    }
                    double half = b.width / 2.0 + 0.5;
                    double rear = -((b.length - 1) / 2.0 - cs.aimBack) - 0.5;
                    double front = (b.length - 1) / 2.0 + cs.aimBack + 0.5;
                    boolean on = touched[0] && hT < 1.2 && Math.abs(eT) < half && sT > rear && sT < front && rel < 1.5;
                    if (on) {
                        if (onDeck.incrementAndGet() == 100) {
                            FlightRecorder.LOG.info("[cv] ON DECK t={} along {} cross {} height {} rel speed {} attitude p/r {} {}", rt,
                                    f(sT), f(eT), f(hT), f(rel), f(s.pitch()), f(s.roll()));
                            rec.close();
                            helper.succeed();
                            return;
                        }
                    } else {
                        onDeck.set(0);
                    }
                    if (touched[0] && hT < -20) {
                        rec.close();
                        helper.fail("fell off the deck");
                        return;
                    }
                }
                last[0] = p;
                if (rt % logEvery == 0) {
                    FlightRecorder.LOG.info("[cv] t={} pos=({}, {}, {}) spd={} p/r/y=({}, {}, {}) thr={} trk={} seen={} s={} e={} h={} | S={} E={} H={} rel={} want={} crs={} close={} gapW={} land={} rev={} bv=({}, {}) best=({}, {}, {})",
                            rt, f(s.x()), f(s.y()), f(s.z()), f(s.groundSpeed()), f(s.pitch()), f(s.roll()), f(s.yaw()), s.throttle(),
                            f(out(c, "tracking", "result")), f(out(c, "seen", "result")), f(sT), f(eT), f(hT),
                            f(out(c, "along", "result")), f(out(c, "cross", "result")), f(out(c, "deck_gap", "result")), f(rel),
                            f(out(c, "wanted_speed", "result")), f(out(c, "wanted_course", "result")), f(out(c, "along_speed", "result")),
                            f(out(c, "wanted_gap", "result")), f(out(c, "landed", "result")), f(out(c, "reverse", "result")),
                            f(out(c, "base_vx", "result")), f(out(c, "base_vz", "result")),
                            f(out(c, "base_x", "result")), f(out(c, "base_y", "result")), f(out(c, "base_z", "result")));
                }
                if (rt >= limit) {
                    rec.close();
                    helper.fail("no deck landing within " + limit + " ticks");
                }
            } catch (Exception e) {
                FlightRecorder.LOG.error("[cv] tick failed", e);
                helper.fail("exception " + e);
            }
        });
    }

    @GameTest(template = "empty", timeoutTicks = 12000)
    public static void deckcommand(GameTestHelper helper) {
        if (!scenario().equals("deckcommand")) {
            helper.succeed();
            return;
        }
        ServerLevel level = helper.getLevel();
        Map<String, String> args = DevArgs.fromSystem();
        int px = 0;
        int pz = 76;
        Set<Long> forced = new HashSet<>();
        forceArea(level, px - 48, pz - 80, px + 48, pz + 32);
        int h = groundY(level, px, pz);
        CommandSourceStack source = level.getServer().createCommandSourceStack()
                .withLevel(level).withPosition(new Vec3(px + 0.5, h, pz + 0.5)).withPermission(4);
        level.getServer().getCommands().performPrefixedCommand(source, "rltest deckplane");
        PlaneSession session = DevTestCommands.last();
        if (session == null) {
            helper.fail("/rltest deckplane did not start a plane");
            return;
        }
        TestPlane plane = session.plane();
        String speed = args.getOrDefault("baseSpeed", "25");
        int limit = Integer.parseInt(args.getOrDefault("limit", "6000"));
        AtomicInteger ready = new AtomicInteger(-1);
        AtomicInteger onDeck = new AtomicInteger();
        Vec3[] last = {null};
        boolean[] spawned = {false};

        helper.onEachTick(() -> {
            try {
                PlaneSession.State st = session.state();
                if (st == PlaneSession.State.FAILED) {
                    helper.fail(session.failure());
                    return;
                }
                if (st != PlaneSession.State.READY) return;
                int rt = ready.incrementAndGet();
                FlightRecorder.Sample s = FlightRecorder.sample(level, plane, rt);
                if (rt % 10 == 0) followChunks(level, s.x(), s.z(), 3, forced);
                if (rt == 20) plane.setLever(true);
                Vec3 p = new Vec3(s.x(), s.y(), s.z());
                if (!spawned[0] && rt > 40 && s.y() > h + 50) {
                    spawned[0] = true;
                    double yawRad = Math.toRadians(s.yaw());
                    forceArea(level, (int) (s.x() + Math.sin(yawRad) * 140) - 64, (int) (s.z() - Math.cos(yawRad) * 140) - 64,
                            (int) (s.x() + Math.sin(yawRad) * 140) + 64, (int) (s.z() - Math.cos(yawRad) * 140) + 64);
                    CommandSourceStack pilot = level.getServer().createCommandSourceStack().withLevel(level)
                            .withPosition(p).withRotation(new Vec2(0, (float) (s.yaw() + 180))).withPermission(4);
                    level.getServer().getCommands().performPrefixedCommand(pilot, "rltest skybase " + speed);
                    if (DevTestCommands.lastBase() == null) {
                        helper.fail("/rltest skybase did not spawn a base");
                        return;
                    }
                    FlightRecorder.LOG.info("[dc] t={} skybase spawned, plane ({}, {}, {}) yaw {}", rt, f(s.x()), f(s.y()), f(s.z()), f(s.yaw()));
                }
                SkyBase b = DevTestCommands.lastBase();
                if (b != null) {
                    Vec3 center = b.deckPoint((b.length - 1) / 2.0, 0);
                    if (rt % 10 == 0) followChunks(level, center.x, center.z, 3, forced);
                    Vec3 u = Vec3.atLowerCornerOf(b.heading.getNormal());
                    Vec3 n = Vec3.atLowerCornerOf(b.heading.getClockWise().getNormal());
                    Vec3 d = p.subtract(center);
                    double along = d.dot(u);
                    double cross = d.dot(n);
                    double height = d.y - 1.5;
                    Vec3 bv = b.velocity();
                    Vec3 pv = last[0] == null ? Vec3.ZERO : p.subtract(last[0]).scale(20);
                    double rel = Math.hypot(pv.x - bv.x, pv.z - bv.z);
                    boolean landed = out(evalCache(plane), "landed", "result") > 0.5;
                    if (landed && Math.abs(along) < b.length / 2.0 && Math.abs(cross) < b.width / 2.0 + 0.5 && height < 1.2 && rel < 1.5) {
                        if (onDeck.incrementAndGet() == 100) {
                            FlightRecorder.LOG.info("[dc] ON DECK t={} along centre {} cross {} height {} rel speed {}", rt, f(along), f(cross), f(height), f(rel));
                            helper.succeed();
                            return;
                        }
                    } else {
                        onDeck.set(0);
                    }
                    if (rt % 100 == 0) {
                        FlightRecorder.LOG.info("[dc] t={} along centre {} cross {} height {} rel {} landed {}", rt, f(along), f(cross), f(height), f(rel), landed);
                    }
                }
                last[0] = p;
                if (rt >= limit) helper.fail("no deck landing within " + limit + " ticks");
            } catch (Exception e) {
                FlightRecorder.LOG.error("[dc] tick failed", e);
                helper.fail("exception " + e);
            }
        });
    }
}
