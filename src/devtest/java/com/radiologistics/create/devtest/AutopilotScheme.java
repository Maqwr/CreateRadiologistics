package com.radiologistics.create.devtest;

import com.radiologistics.create.devtest.GraphBuilder.PidRef;
import com.radiologistics.create.devtest.GraphBuilder.Ref;
import net.minecraft.nbt.CompoundTag;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class AutopilotScheme {
    public double targetX = 0;
    public double targetY = -60;
    public double targetZ = -300;
    public double cruiseY = 265;
    public double diveHeight = 40;
    public double descentAngle = 12;
    public double descentRamp = 25;
    public double cruiseSpeed = 80;
    public double minAirSpeed = 24;
    public double alphaTarget = 0.5;
    public double alphaKp = 0;
    public double alphaKi = 0.15;
    public double approachSpeed = 24;
    public double slowGain = 0.35;
    public double touchHeight = 3;
    public double noseHeight = 0.5;
    public double diveAngle = 30;
    public double aimOffset = 0;
    public double approachLength = 128;
    public double approachRamp = 20;
    public double gearHeight = 1.5;

    public double maxThrottle = 15;
    public double heightGain = 0.4;
    public double climbMax = 20;
    public double pitchMin = -85;
    public double pitchMax = 20;
    public double groundPitchMin = -4;
    public double flareSlope = 3;
    public double flareTop = 12;
    public double pathKp = 0.3;
    public double pathKi = 0.1;
    public double pathTrim = 15;
    public double liftoffSpeed = 12;
    public double bankGain = 1.0;
    public double bankLimit = 25;
    public double diveBankLimit = 10;

    public double pitchKp = 0.7;
    public double pitchKi = 0.2;
    public double pitchKd = 0.45;
    public double rollKp = 1.5;
    public double rollKi = 0.3;
    public double rollKd = 0.2;
    public double surfaceLimit = 40;
    public double surfaceSign = 1;
    public double elevatorSign = 1;
    public double vectorPitchSign = 1;
    public double vectorYawSign = 1;
    public double vectorPitchGain = 0.3;
    public double alphaLimit = 8;
    public double alphaBoost = 2;
    public double boostMax = 20;
    public double glidePitch = -6;
    public double yawKp = 0.15;
    public double yawKd = 0.1;
    public double speedKp = 0.6;
    public double speedKi = 0.15;

    private GraphBuilder g;

    public CompoundTag build() {
        g = new GraphBuilder();
        g.comment("note_usage", "Radiologistics dive-landing autopilot. Set target_x, target_y and target_z to the landing point (target_y = the Y you stand on there, F3 feet Y). cruise_y is the absolute altitude to cruise at (keep it under the build limit: above it there is no air and the wings stop working), cruise_speed the top airspeed (the autopilot picks the airspeed the air at cruise_y needs, up to this), descent_angle the path it descends on from cruise_y, dive_height the height of the last straight stretch before the dive, dive_angle how far below the horizon the target has to be before the plane pushes over (from then on the nose stays pointed at the target, so the dive steepens to 60-90 degrees), approach_speed the airspeed it slows down to on that stretch (it flies faster when the wings run out of lift, for example with heavy cargo), aim_offset how many metres before the target it aims. Flip the lever behind the seat (any redstone link on lever + compass works) to fly: while the signal is on, the plane climbs to cruise_y, turns to the target, descends, slows down and dives nose first into the target without levelling out, steering onto it while still in the air. When the nose hits the ground at the target the engine stops and the flaps go flat. Switching the signal off cuts the engine and glides wings level. Every node has a caption under its name: double-click a node title to edit it.", 0, 0);
        g.comment("note_hardware", "Hardware, nose to the north: cargo line in the nose, then gyroscope #0 with its arrow to the nose, seat, lever and this computer; servo bearing 0 = left tail flap facing west, 1 = right tail flap facing east (the flaps work as elevators and ailerons); vector thruster at the tail, throttle through its receiver link on feather + white dye, its link slots west/east/down/up on feather + red/green/blue/yellow dye; engage link on lever + compass; the portable engine drives the alternator, which powers the thruster behind it, and the flap cogs.", 0, 0);

        Ref tx = g.param("target_x", targetX);
        Ref ty = g.param("target_y", targetY);
        Ref tz = g.param("target_z", targetZ);
        Ref cruiseAlt = g.param("cruise_y", cruiseY);
        Ref diveH = g.param("dive_height", diveHeight);
        Ref descA = g.param("descent_angle", descentAngle);
        Ref cruiseV = g.param("cruise_speed", cruiseSpeed);
        Ref diveA = g.param("dive_angle", diveAngle);
        Ref offset = g.param("aim_offset", aimOffset);
        Ref approachV = g.param("approach_speed", approachSpeed);

        g.linkIn("engage", TestPlane.ENGAGE_FREQ_1, TestPlane.ENGAGE_FREQ_2, 0, 0);
        g.gyro("gyro", 0, 0);
        g.gyroPosition("pos", 0, 0);
        Ref engage = g.ref("engage", "value");
        Ref pitch = g.ref("gyro", "Pitch");
        Ref roll = g.ref("gyro", "Roll");
        Ref yaw = g.ref("gyro", "Yaw");
        Ref x = g.ref("pos", "x");
        Ref y = g.ref("pos", "y");
        Ref z = g.ref("pos", "z");

        Ref on = g.gt("on", engage, g.k(0.5));
        Ref off = g.not("off", on);

        Ref vx = velocity("x", x);
        Ref vy = velocity("y", y);
        Ref vz = velocity("z", z);
        Ref speed = g.sqrt("speed", g.add(null, g.square(null, vx), g.square(null, vz)));
        Ref gamma = g.atan2("path_angle", vy, g.max(null, speed, g.k(1)));

        Ref dx = g.sub("dx", tx, x);
        Ref dz = g.sub("dz", tz, z);
        Ref dist = g.sqrt("distance", g.add(null, g.square(null, dx), g.square(null, dz)));
        Ref agl = g.sub("agl", g.sub("height", y, ty), g.k(gearHeight));

        Ref aim = offset;
        Ref diveTan = g.apply("tan", "dive_tan", "result", new String[]{"number"}, diveA);
        Ref descTan = g.apply("tan", "descent_tan", "result", new String[]{"number"}, descA);
        Ref cruiseRel = g.sub("cruise_rel", g.sub(null, cruiseAlt, ty), g.k(gearHeight));
        Ref toGo = g.max("dist_to_go", g.sub(null, dist, aim), g.k(0.1));
        Ref sight = g.atan2("sight_angle", g.add(null, agl, g.k(gearHeight - noseHeight)), toGo);
        Ref dive = g.and("dive", on, g.or(null, g.gt(null, g.prev("dive_flag", 0), g.k(0.5)), g.gt("dive_start", sight, diveA)));
        g.store("dive_flag", g.iff(null, dive, g.k(1), g.k(0)));
        Ref run = g.max("descent_run", g.sub(null, g.sub(null, toGo, g.div(null, diveH, diveTan)), g.k(approachLength)), g.k(0));
        Ref descent = g.add("descent_height", diveH, g.mul(null, run, descTan));
        Ref wanted = g.min("wanted_height", descent, cruiseRel);
        Ref heightError = g.sub("height_error", wanted, agl);
        Ref descentRampNow = g.mul(null, g.clamp("descent_ramp", g.div(null, g.sub(null, cruiseRel, descent), g.k(descentRamp)), 0, 1),
                g.clamp("approach_ramp", g.div(null, run, g.k(approachRamp)), 0, 1));
        Ref pathFeed = g.iff("path_feed", dive, g.mul(null, sight, g.k(-1)), g.mul(null, descA, g.mul(null, descentRampNow, g.k(-1))));
        Ref heightTerm = g.iff("height_term", dive, g.k(0), g.mul(null, heightError, g.k(heightGain)));
        Ref pathCmd = g.clamp("path_cmd", g.add(null, pathFeed, heightTerm), pitchMin, climbMax);
        Ref pathTarget = g.add("path_target", pathCmd, g.k(0));
        Ref flare = g.add("flare_pitch", g.mul(null, agl, g.k(-flareSlope)), g.k(flareTop));
        PidRef pathPid = g.pid("path_pid", pathTarget, gamma, g.k(pathKp), g.k(pathKi), g.k(0),
                g.k(-pathTrim), g.k(pathTrim), false, g.or("path_reset", off, g.lt(null, speed, g.k(liftoffSpeed))));
        Ref onGround = g.lt("on_ground", agl, g.k(1));
        Ref groundFloor = g.iff("ground_floor", g.and(null, onGround, g.not(null, dive)), g.k(groundPitchMin), g.k(pitchMin));
        Ref pitchWanted = g.max("pitch_wanted", g.clamp(null, g.add(null, pathTarget, pathPid.output()), pitchMin, pitchMax), groundFloor);
        Ref pitchCmd = g.iff("pitch_cmd", on, pitchWanted, g.min(null, g.max(null, flare, g.k(glidePitch)), g.k(0)));

        g.node("pos_to_rot", "course", 0, 0);
        g.connect(x, "course", "x").connect(y, "course", "y").connect(z, "course", "z");
        g.connect(tx, "course", "x_end").connect(y, "course", "y_end").connect(tz, "course", "z_end");
        Ref course = g.ref("course", "yaw");
        Ref courseError = g.wrapError("course_error", course, yaw);
        Ref nearFade = g.clamp("near_fade", g.div(null, dist, g.k(6)), 0, 1);
        Ref behind = g.and("behind", dive, g.gt(null, g.abs(null, courseError), g.k(90)));
        Ref bankLimitNow = g.iff("bank_limit", dive, g.k(diveBankLimit), g.k(bankLimit));
        Ref bankRaw = g.mul("bank_raw", g.mul(null, courseError, g.k(bankGain)), nearFade);
        Ref bank = g.min("bank", g.max(null, bankRaw, g.mul(null, bankLimitNow, g.k(-1))), bankLimitNow);
        Ref rollCmd = g.iff("roll_cmd", g.and(null, on, g.not(null, behind)), bank, g.k(0));

        PidRef pitchPid = g.pid("pitch_pid", pitchCmd, pitch, g.k(pitchKp), g.k(pitchKi), g.k(pitchKd),
                g.k(-surfaceLimit), g.k(surfaceLimit), false, null);
        PidRef rollPid = g.pid("roll_pid", rollCmd, roll, g.k(rollKp), g.k(rollKi), g.k(rollKd),
                g.k(-surfaceLimit), g.k(surfaceLimit), false, null);
        Ref elev = pitchPid.output();
        Ref ail = rollPid.output();

        Ref touchdown = g.and("touchdown", dive, g.lt(null, agl, g.k(touchHeight)));
        Ref landed = g.and("landed", on, g.or(null, g.gt(null, g.prev("landed_flag", 0), g.k(0.5)), touchdown));
        g.store("landed_flag", g.iff(null, landed, g.k(1), g.k(0)));
        Ref live = g.iff("surfaces_live", landed, g.k(0), g.k(1));
        Ref pitchSurface = g.mul("elevator", elev, g.k(elevatorSign));
        Ref left = g.mul("flap_left", g.mul(null, g.sub(null, pitchSurface, ail), live), g.k(surfaceSign));
        Ref right = g.mul("flap_right", g.mul(null, g.add(null, pitchSurface, ail), live), g.k(-surfaceSign));
        g.servo("servo_left", 0, 0, 0);
        g.servo("servo_right", 1, 0, 0);
        g.connect(left, "servo_left", "angle");
        g.connect(right, "servo_right", "angle");

        Ref vecPitch = g.clamp("vector_pitch", g.mul(null, elev, g.k(vectorPitchGain * vectorPitchSign)), -15, 15);
        PidRef yawPid = g.pid("yaw_pid", course, yaw, g.k(yawKp), g.k(0), g.k(yawKd), g.k(-15), g.k(15), true, off);
        Ref vecYaw = g.mul("vector_yaw", g.mul(null, yawPid.output(), g.k(vectorYawSign)), g.mul(null, nearFade, g.iff(null, on, g.k(1), g.k(0))));
        vectorOut(0, g.clamp("vec_west", vecYaw, 0, 15));
        vectorOut(1, g.clamp("vec_east", g.mul(null, vecYaw, g.k(-1)), 0, 15));
        vectorOut(2, g.clamp("vec_down", vecPitch, 0, 15));
        vectorOut(3, g.clamp("vec_up", g.mul(null, vecPitch, g.k(-1)), 0, 15));

        Ref glide = g.and("glide", dive, on);
        Ref slowExcess = g.sub("slow_excess", descent, diveH);
        Ref alpha = g.sub("alpha", pitch, gamma);
        PidRef liftPid = g.pid("lift_pid", alpha, g.k(alphaTarget), g.k(alphaKp), g.k(alphaKi), g.k(0),
                g.k(0), g.k(cruiseSpeed), false, g.or("lift_reset", g.or(null, off, onGround), dive));
        Ref cruiseCmd = g.min("cruise_cmd", cruiseV, g.add(null, g.k(minAirSpeed), liftPid.output()));
        Ref liftBoost = g.clamp("lift_boost", g.mul(null, g.sub(null, alpha, g.k(alphaLimit)), g.k(alphaBoost)), 0, boostMax);
        Ref speedCmd = g.add("speed_cmd", g.min(null, cruiseCmd, g.add(null, approachV, g.mul(null, slowExcess, g.k(slowGain)))), liftBoost);
        Ref idle = g.or("engine_idle", g.or(null, off, glide), landed);
        PidRef speedPid = g.pid("speed_pid", speedCmd, speed, g.k(speedKp), g.k(speedKi), g.k(0),
                g.k(0), g.k(maxThrottle), false, idle);
        Ref throttle = g.iff("throttle", idle, g.k(0), speedPid.output());
        g.linkOut("throttle_out", TestPlane.THROTTLE_FREQ_1, TestPlane.THROTTLE_FREQ_2, 0, 0);
        g.connect(g.floor("throttle_level", g.add(null, throttle, g.k(0.5))), "throttle_out", "power");

        captions();
        g.autoLabels();
        g.layout(0, 0, 240, 16);
        return g.build();
    }

    private void captions() {
        g.label("target_x", "SET: landing point X")
                .label("target_y", "SET: ground Y at the landing point")
                .label("target_z", "SET: landing point Z")
                .label("cruise_y", "Cruise altitude, absolute Y")
                .label("dive_height", "Approach height before the dive")
                .label("descent_angle", "Descent from cruise, degrees")
                .label("cruise_speed", "Top cruise airspeed, m/s")
                .label("dive_angle", "Dive once target is this low, deg")
                .label("aim_offset", "Aim this many m short of target")
                .label("approach_speed", "Airspeed before the dive, m/s")
                .label("engage", "Lever + compass: fly while on")
                .label("gyro", "Gyroscope #0: attitude")
                .label("pos", "Gyroscope #0: position")
                .label("on", "Autopilot engaged")
                .label("off", "Autopilot switched off")
                .label("speed", "Ground speed, m/s")
                .label("path_angle", "Flight path angle, degrees")
                .label("dx", "X left to the target")
                .label("dz", "Z left to the target")
                .label("distance", "Horizontal distance to target")
                .label("height", "Gyro height above target ground")
                .label("agl", "Skid height above target ground")
                .label("dive_tan", "tan(dive_angle)")
                .label("descent_tan", "tan(descent_angle)")
                .label("cruise_rel", "Cruise height above target")
                .label("dist_to_go", "Distance to the aim point, m")
                .label("dist_to_go_gt", "Still short of the aim point?")
                .label("descent_run_gt", "Any descent distance left?")
                .label("sight_angle", "Target below the horizon, deg")
                .label("descent_run", "Distance left on the descent")
                .label("approach_ramp", "Levels off for the approach")
                .label("height_term", "Height correction, off in dive")
                .label("descent_height", "Descent line height here")
                .label("dive", "Dive: aim the nose at target")
                .label("dive_start", "Target low enough to dive")
                .label("get_dive_flag", "Diving on the last tick")
                .label("set_dive_flag", "Stays in the dive")
                .label("wanted_height", "Height to fly at now")
                .label("wanted_height_lt", "Lower of descent and cruise")
                .label("height_error", "Below the wanted height (+)")
                .label("path_feed", "Path angle of the current line")
                .label("descent_ramp", "Eases into the descent")
                .label("path_cmd", "Wanted flight path angle")
                .label("path_target", "Path angle target")
                .label("flare_pitch", "Flare when switched off")
                .label("path_pid", "Pitch trim to hold the path")
                .label("path_reset", "Reset when slow or off")
                .label("on_ground", "Skids on the ground")
                .label("ground_floor", "No nose-down on the runway")
                .label("pitch_wanted", "Pitch to hold")
                .label("pitch_wanted_gt", "Keep above the ground floor")
                .label("pitch_cmd", "Pitch command, degrees")
                .label("course", "Bearing to the target")
                .label("course_error", "Turn still needed, degrees")
                .label("near_fade", "Fades steering at the target")
                .label("behind", "Passed over the target")
                .label("bank_limit", "Max bank now")
                .label("bank_raw", "Bank from the turn needed")
                .label("bank", "Bank angle, limited")
                .label("bank_lt", "Clip to the bank limit")
                .label("roll_cmd", "Roll command, degrees")
                .label("pitch_pid", "Elevator from pitch error")
                .label("roll_pid", "Ailerons from roll error")
                .label("touchdown", "Nose reached the ground")
                .label("landed", "Landed: engine off, flaps flat")
                .label("get_landed_flag", "Landed on the last tick")
                .label("set_landed_flag", "Remembers the landing")
                .label("surfaces_live", "1 in flight, 0 after landing")
                .label("elevator", "Elevator deflection")
                .label("flap_left", "Left flap angle")
                .label("flap_right", "Right flap angle")
                .label("servo_left", "Bearing 0: left tail flap")
                .label("servo_right", "Bearing 1: right tail flap")
                .label("vector_pitch", "Thrust vector for pitch")
                .label("yaw_pid", "Thrust vector for yaw")
                .label("vector_yaw", "Yaw vector, faded at target")
                .label("glide", "Engine off in the dive")
                .label("slow_excess", "Height above the approach level")
                .label("alpha", "Angle of attack, degrees")
                .label("lift_pid", "Cruise speed from attack angle")
                .label("lift_reset", "Reset when off, on ground, in dive")
                .label("cruise_cmd", "Cruise airspeed now")
                .label("cruise_cmd_lt", "Cap at cruise_speed")
                .label("lift_boost", "More speed when wings run out")
                .label("speed_cmd", "Wanted airspeed, m/s")
                .label("engine_idle", "Engine stopped")
                .label("speed_pid", "Throttle from speed error")
                .label("throttle", "Throttle 0..15")
                .label("throttle_level", "Throttle as a redstone level")
                .label("throttle_out", "Link to the thruster: throttle");
        for (String side : TestPlane.VECTOR_SIDES) {
            g.label("vector_" + side, "Link to the thruster: " + side + " vector")
                    .label("vector_" + side + "_level", side + " vector as a level")
                    .label("vec_" + side, side + " vector, 0..15");
        }
    }

    private Ref velocity(String axis, Ref position) {
        Ref previous = g.prev("p" + axis, 0);
        Ref smooth = g.prev("v" + axis, 0);
        Ref raw = g.mul("raw_v" + axis, g.sub(null, position, previous), g.k(20));
        Ref sane = g.iff(null, g.gt(null, g.abs(null, raw), g.k(80)), smooth, raw);
        Ref next = g.add("v" + axis, smooth, g.mul(null, g.sub(null, sane, smooth), g.k(0.3)));
        g.store("p" + axis, position);
        g.store("v" + axis, next);
        g.label("get_p" + axis, axis + " on the last tick")
                .label("get_v" + axis, "Smoothed " + axis + " speed, last tick")
                .label("raw_v" + axis, axis + " speed this tick, m/s")
                .label("v" + axis, "Smoothed " + axis + " speed, m/s")
                .label("set_p" + axis, "Remembers " + axis + " for next tick")
                .label("set_v" + axis, "Remembers " + axis + " speed");
        return next;
    }

    private void vectorOut(int index, Ref value) {
        String id = "vector_" + TestPlane.VECTOR_SIDES[index];
        g.linkOut(id, TestPlane.VECTOR_FREQ_1, TestPlane.VECTOR_FREQ_2[index], 0, 0);
        g.connect(g.floor(id + "_level", g.add(null, value, g.k(0.5))), id, "power");
    }

    public static AutopilotScheme example() {
        return new AutopilotScheme();
    }

    public Path export(Path file) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, build().toString(), StandardCharsets.UTF_8);
        return file;
    }
}
