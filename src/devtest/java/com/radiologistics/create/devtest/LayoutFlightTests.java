package com.radiologistics.create.devtest;

import com.radiologistics.create.node.nodes.NumberNode;
import com.radiologistics.create.node.AngleMath;
import com.radiologistics.create.ponder.PlaneLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@GameTestHolder("radiologistics")
@PrefixGameTestTemplate(false)
public final class LayoutFlightTests {
    static final List<BlockPos> WAYPOINT_ORDER = List.of(PlaneLayout.RUDDER, PlaneLayout.LEFT_ELEVATOR, PlaneLayout.RIGHT_ELEVATOR, PlaneLayout.LEFT_AILERON, PlaneLayout.RIGHT_AILERON);
    static final List<BlockPos> MOUSE_ORDER = List.of(PlaneLayout.LEFT_ELEVATOR, PlaneLayout.RIGHT_ELEVATOR, PlaneLayout.LEFT_AILERON, PlaneLayout.RIGHT_AILERON, PlaneLayout.RUDDER);

    private static final String VARIANTS = "mouse/ahead:wx~0:wy~50:wz~-300/right:wx~300:wy~40:wz~-100/behind:wx~40:wy~40:wz~300/left:wx~-250:wy~100:wz~-50";

    private LayoutFlightTests() {
    }

    private static final class Flight {
        final LayoutPlane plane;
        final CompoundTag scheme;
        final Set<Long> forced = new HashSet<>();
        final int ground;
        int ready = -1;
        final Map<String, String> fields;
        Vec3 waypoint;
        double maxRoll;
        double minHeight = 999;
        double nearest = 9999;
        int reached = -1;
        String failure;

        Flight(LayoutPlane plane, CompoundTag scheme, int ground, Map<String, String> fields) {
            this.plane = plane;
            this.scheme = scheme;
            this.ground = ground;
            this.fields = fields;
        }

        void log(String text, Object... args) {
            FlightRecorder.LOG.info("[layout] {} {}", plane.name, String.format(Locale.US, text, args));
        }

        void look(double pitch, double yaw) {
            var variables = plane.computer().getGraph().getVariables();
            variables.put("look_pitch", pitch);
            variables.put("look_yaw", yaw);
        }
    }

    @GameTest(template = "empty", timeoutTicks = 4000)
    public static void layout(GameTestHelper helper) {
        if (!FlightGameTests.scenario().equals("layout")) {
            helper.succeed();
            return;
        }
        ServerLevel level = helper.getLevel();
        Map<String, String> args = DevArgs.fromSystem();
        int end = Integer.parseInt(args.getOrDefault("end", "800"));
        int every = Integer.parseInt(args.getOrDefault("every", "50"));
        GraphBuilder scripted = ExampleSchemes.mouseFlight(true);
        scripted.variable("look_pitch", 12).variable("look_yaw", 0);
        CompoundTag scheme = scripted.build();
        List<Flight> flights = new ArrayList<>();
        String[] variants = args.getOrDefault("variants", VARIANTS).split("/");
        for (int i = 0; i < variants.length; i++) {
            String[] parts = variants[i].split(":");
            PlaneLayout layout = LayoutPlane.layout();
            Map<String, String> fields = new java.util.HashMap<>();
            for (int k = 1; k < parts.length; k++) {
                String[] pair = parts[k].split("~");
                fields.put(pair[0], pair[1]);
            }
            DevArgs.apply(layout, fields);
            layout.build();
            int x = 2000 * i;
            FlightGameTests.forceArea(level, x - 32, 64 - 96, x + 32, 64 + 32);
            int ground = FlightGameTests.groundY(level, x, 64);
            BlockPos origin = new BlockPos(x, ground - PlaneLayout.box(layout.all()).from().getY(), 64);
            boolean waypoint = fields.containsKey("wx");
            Flight flight = new Flight(new LayoutPlane(parts[0], level, origin, layout, waypoint ? WAYPOINT_ORDER : MOUSE_ORDER), waypoint ? ExampleSchemes.build("waypoint_autopilot") : scheme, ground, fields);
            if (waypoint) {
                flight.waypoint = new Vec3(x + number(fields, "wx"), ground + number(fields, "wy"), 64 + number(fields, "wz"));
                fields.put("number_wp_x", "" + flight.waypoint.x);
                fields.put("number_wp_y", "" + flight.waypoint.y);
                fields.put("number_wp_z", "" + flight.waypoint.z);
            }
            flights.add(flight);
        }
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        int[] tick = {0};
        helper.onEachTick(() -> {
            int t = tick[0]++;
            for (Flight flight : flights) {
                if (flight.failure != null) continue;
                try {
                    flight.failure = step(level, player, flight, t, every);
                } catch (Exception e) {
                    FlightRecorder.LOG.error("[layout] step failed", e);
                    flight.failure = e.toString();
                }
                if (flight.failure != null) {
                    flight.log("FAIL %s", flight.failure);
                }
            }
            if (t >= end) {
                List<String> failures = new ArrayList<>();
                for (Flight flight : flights) {
                    String failure = flight.failure != null ? flight.failure : verdict(flight);
                    flight.log("%s", failure == null ? "PASS" : "FAIL " + failure);
                    if (failure != null) failures.add(flight.plane.name + ": " + failure);
                }
                if (failures.isEmpty()) {
                    helper.succeed();
                } else {
                    helper.fail(String.join("; ", failures));
                }
            }
        });
    }

    private static String verdict(Flight flight) {
        if (flight.minHeight < 5) return String.format(Locale.US, "came down to %.1f blocks", flight.minHeight);
        if (flight.maxRoll > 70) return String.format(Locale.US, "rolled to %.0f degrees", flight.maxRoll);
        if (flight.waypoint != null) {
            return flight.reached < 0 ? String.format(Locale.US, "missed the waypoint by %.1f blocks", flight.nearest) : null;
        }
        return heading(flight, -120);
    }

    private static String heading(Flight flight, double wanted) {
        LayoutPlane.Pose pose = flight.plane.pose();
        double error = Math.abs(AngleMath.wrap180(pose.yaw() - wanted));
        return error > 15 || Math.abs(pose.roll()) > 15 ? String.format(Locale.US, "looking at %.0f it flies at %.0f with roll %.0f", wanted, pose.yaw(), pose.roll()) : null;
    }

    private static double number(Map<String, String> fields, String key) {
        return Double.parseDouble(fields.getOrDefault(key, "0"));
    }

    private static String step(ServerLevel level, Player player, Flight flight, int t, int every) {
        LayoutPlane plane = flight.plane;
        if (t == 0) {
            plane.place();
        } else if (t == 3) {
            String failure = plane.wire(player, flight.scheme);
            flight.fields.forEach((id, value) -> {
                if (plane.placedComputer().getGraph().getNodes().get(id) instanceof NumberNode number) number.setValue(Double.parseDouble(value));
            });
            return failure;
        } else if (t == 6) {
            return plane.assemble();
        } else if (t == 10) {
            flight.log("%s", plane.mass());
            plane.fuel(PlaneLayout.LEFT_ENGINE);
        } else if (t == 30) {
            plane.fuel(PlaneLayout.RIGHT_ENGINE);
        } else if (t == 60) {
            String carried = plane.carried();
            flight.log("%s; airframe %s", plane.power(), plane.mass());
            flight.log("surfaces %s", carried == null ? "ok" : carried);
            flight.log("rotation %s", plane.rotation());
            plane.engage(true);
            if (carried != null) {
                return carried;
            }
            if (plane.overstressed()) {
                return "the engines are overstressed";
            }
        }
        if (t < 10) {
            return null;
        }
        if (plane.track()) {
            flight.log("t=%d the plane moved to another structure: %s", t, plane.mass());
        }
        LayoutPlane.Pose pose = plane.pose();
        if (t % 10 == 0) {
            FlightGameTests.followChunks(level, pose.at().x, pose.at().z, 3, flight.forced);
        }
        double agl = pose.at().y - flight.ground;
        flight.maxRoll = Math.max(flight.maxRoll, Math.abs(pose.roll()));
        if (t > 100) flight.minHeight = Math.min(flight.minHeight, agl);
        if (flight.waypoint != null) {
            double distance = pose.at().distanceTo(flight.waypoint);
            flight.nearest = Math.min(flight.nearest, distance);
            if (distance < 8 && flight.reached < 0) flight.reached = t;
            if (t % every == 0) {
                flight.log("t=%d agl=%.1f x=%.0f z=%.0f v=%.1f vy=%.1f p/r/y=%.0f/%.0f/%.0f servo %s | left %.0f nearest %.1f reached %d roll<%.0f height>%.1f", t, agl, pose.at().x - plane.origin.getX(), pose.at().z - plane.origin.getZ(),
                    pose.speed(), pose.velocity().y, pose.pitch(), pose.roll(), pose.yaw(), plane.surfaces(), distance, flight.nearest, flight.reached, flight.maxRoll, flight.minHeight);
            }
            return null;
        }
        if (t == 200) flight.look(0, 0);
        if (t == 280) {
            double drift = Math.abs(pose.at().x - plane.origin.getX() - 0.5);
            if (drift > 3 || Math.abs(pose.roll()) > 3) {
                return String.format(Locale.US, "does not fly straight: drift %.1f, roll %.1f", drift, pose.roll());
            }
            flight.look(0, 90);
        }
        if (t == 460) {
            String failure = heading(flight, 90);
            if (failure != null) return failure;
            flight.look(-10, -120);
        }
        if (t == 600) flight.look(5, -120);
        if (t % every == 0) {
            flight.log("t=%d agl=%.1f x=%.0f z=%.0f v=%.1f vy=%.1f p/r/y=%.0f/%.0f/%.0f servo %s | %s", t, pose.at().y - flight.ground, pose.at().x - plane.origin.getX(), pose.at().z - plane.origin.getZ(),
                pose.speed(), pose.velocity().y, pose.pitch(), pose.roll(), pose.yaw(), plane.surfaces(), t % 100 == 0 ? plane.power() : "");
        }
        return null;
    }
}
