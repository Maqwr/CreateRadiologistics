package com.radiologistics.create.devtest;

import com.radiologistics.create.devtest.GraphBuilder.PidRef;
import com.radiologistics.create.devtest.GraphBuilder.Ref;
import net.minecraft.nbt.CompoundTag;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class CarrierScheme {
    public String carrierName = "Sky Base";
    public double deckHeight = 0.5;
    public double aimBack = 10;
    public double deckLength = 40;
    public double deckWidth = 9;
    public double deckHeading = 0;
    public double cruiseY = 120;
    public double cruiseSpeed = 60;
    public double approachHeight = 12;
    public double glideAngle = 35;

    public double closeGain = 0.12;
    public double closeMax = 20;
    public double closeMin = 5;
    public double overshoot = 3;
    public double commitHeight = 3;
    public double crossGain = 0.15;
    public double crossMax = 15;
    public double crossPenalty = 2;
    public double lineupGain = 1.5;
    public double lineupMax = 80;
    public double reverseAhead = 40;
    public double reverseBack = 60;
    public double patternOffset = 40;
    public double slowBaseSpeed = 25;
    public double plant = 0.3;
    public double heightGain = 1.0;
    public double climbRate = 8;
    public double sinkRate = 12;
    public double searchGain = 0.3;
    public double radarLag = 0.30;
    public double velSmooth = 0.5;
    public double minBaseSpeed = 2;
    public double touchHeight = 0.6;
    public double freshTime = 3;
    public double glideSinkMax = 5;
    public double fallOffSink = 5;
    public double parkPitch = -12;
    public double gearHeight = 1.5;

    public double minAirSpeed = 24;
    public double alphaTarget = 0.5;
    public double alphaKp = 0;
    public double alphaKi = 0.15;
    public double alphaLimit = 8;
    public double alphaBoost = 2;
    public double boostMax = 20;
    public double maxThrottle = 15;
    public double pitchMin = -30;
    public double pitchMax = 20;
    public double pathKp = 0.3;
    public double pathKi = 0.1;
    public double pathTrim = 15;
    public double liftoffSpeed = 12;
    public double bankGain = 2.0;
    public double bankLimit = 40;
    public double turnError = 30;
    public double lowBankLimit = 10;
    public double lowBankHeight = 8;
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
    public double glidePitch = -6;
    public double yawKp = 0.15;
    public double yawKd = 0.1;
    public double speedKp = 0.6;
    public double speedKi = 0.15;

    private GraphBuilder g;

    public CompoundTag build() {
        g = new GraphBuilder();
        g.comment("note_usage", "Radiologistics deck-landing autopilot. Put the carrier's name in carrier_name: a Sable ship shows on the radar under the name on its Nameplate, so other ships and mobs are ignored. deck_height is the deck surface Y minus the carrier's radar Y (watch radar Y in a number viewer while the carrier flies level), aim_back how many metres behind the radar point the plane touches down, deck_length and deck_width the deck size, deck_heading the deck direction (compass degrees) used only while the carrier stands still. cruise_y and cruise_speed are for flying straight while the carrier is not on the radar: the plane searches at the height where it was let go (held in the air or still on the ground) but never below cruise_y, because the radar sees only about 20 blocks up and down (Create Radars server config radarYScanRange), so let it go near the carrier's altitude; approach_height is how high above the deck it closes in from behind, glide_angle how steep it then comes down onto the deck (it never levels out). Flip the lever behind the seat (any redstone link on lever + compass works): while the signal is on, the plane flies straight at its search height until the radar sees the carrier, then gets behind it on its course line, catches up, comes down steeply onto the touchdown point and keeps the engine matching the carrier's speed with the nose pressed down, so it stays on the deck. Once it has seen the carrier, the plane keeps flying to where the carrier should be by its last course and speed whenever the radar loses it, until it sees it again or the lever is switched off. Switching the signal off cuts the engine and glides wings level. Every node has a caption under its name: double-click a node title to edit it.", 0, 0);
        g.comment("note_hardware", "Hardware, nose to the north: plane radar on the nose looking forward (Create Radars, its network filterer linked to this computer as the radar module), nose blocks, gyroscope #0 with its arrow to the nose, seat, lever and this computer; servo bearing 0 = left tail flap facing west, 1 = right tail flap facing east (the flaps work as elevators and ailerons); vector thruster at the tail, throttle through its receiver link on feather + white dye, its link slots west/east/down/up on feather + red/green/blue/yellow dye; engage link on lever + compass; the portable engine drives the alternator, which powers the thruster behind it, and the flap cogs.", 0, 0);

        Ref name = g.text("carrier_name", carrierName);
        Ref deckH = g.param("deck_height", deckHeight);
        Ref aimB = g.param("aim_back", aimBack);
        Ref deckL = g.param("deck_length", deckLength);
        Ref deckW = g.param("deck_width", deckWidth);
        Ref deckHd = g.param("deck_heading", deckHeading);
        Ref cruiseAlt = g.param("cruise_y", cruiseY);
        Ref cruiseV = g.param("cruise_speed", cruiseSpeed);
        Ref approachH = g.param("approach_height", approachHeight);
        Ref glideA = g.param("glide_angle", glideAngle);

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
        Ref slowGround = g.lt("taxi", speed, g.k(liftoffSpeed));
        Ref track = g.atan2("track", vx, g.mul(null, vz, g.k(-1)));
        Ref heading = g.iff("heading", slowGround, yaw, track);
        Ref holdY = g.iff("hold_y", slowGround, y, g.prev("held_y", 0));
        g.store("held_y", holdY);
        Ref searchY = g.max("search_y", cruiseAlt, holdY);

        g.node("detected_objects", "radar", 0, 0);
        g.connect(name, "radar", "name");
        Ref seen = g.gt("seen", g.ref("radar", "count"), g.k(0.5));
        Ref mx = g.ref("radar", "x");
        Ref my = g.ref("radar", "y");
        Ref mz = g.ref("radar", "z");
        Ref lx = g.prev("rx", 0);
        Ref ly = g.prev("ry", 0);
        Ref lz = g.prev("rz", 0);
        g.store("rx", mx);
        g.store("ry", my);
        g.store("rz", mz);
        Ref moved = g.add("radar_moved", g.add(null, g.abs(null, g.sub(null, mx, lx)), g.abs(null, g.sub(null, my, ly))),
                g.abs(null, g.sub(null, mz, lz)));
        Ref changed = g.and("radar_update", seen, g.gt(null, moved, g.k(0.001)));
        Ref agePrev = g.prev("radar_age", 0);
        Ref age = g.iff("radar_age_now", changed, g.k(0), g.add(null, agePrev, g.k(1)));
        g.store("radar_age", age);
        Ref interval = g.add("update_interval", agePrev, g.k(1));
        Ref updPrev = g.prev("radar_updates", 0);
        Ref updates = g.iff("radar_updates_now", seen, g.iff(null, changed, g.add(null, updPrev, g.k(1)), updPrev), g.k(0));
        g.store("radar_updates", updates);
        Ref velOk = g.and("velocity_update", changed, g.gt(null, updPrev, g.k(0.5)));
        Ref bvx = baseVelocity("x", mx, lx, interval, velOk);
        Ref bvy = baseVelocity("y", my, ly, interval, velOk);
        Ref bvz = baseVelocity("z", mz, lz, interval, velOk);
        Ref lostPrev = g.prev("lost_ticks", 100000);
        Ref lost = g.iff("lost_ticks_now", seen, g.k(0), g.min(null, g.add(null, lostPrev, g.k(1)), g.k(100000)));
        g.store("lost_ticks", lost);
        Ref fresh = g.lt("contact_fresh", lost, g.k(freshTime * 20));
        Ref everPrev = g.gt(null, g.prev("seen_ever", 0), g.k(0.5));
        Ref tracking = g.and("tracking", on, g.or(null, everPrev, seen));
        g.store("seen_ever", g.iff(null, tracking, g.k(1), g.k(0)));
        Ref lead = g.mul("radar_lead", g.add(null, age, g.k(radarLag * 20)), g.k(0.05));
        Ref bx = baseAxis("x", mx, bvx, lead, seen);
        Ref by = baseAxis("y", my, bvy, lead, seen);
        Ref bz = baseAxis("z", mz, bvz, lead, seen);

        Ref bvh = g.sqrt("base_speed", g.add(null, g.square(null, bvx), g.square(null, bvz)));
        Ref moving = g.gt("base_moving", bvh, g.k(minBaseSpeed));
        Ref bvhSafe = g.max(null, bvh, g.k(0.1));
        Ref ux = g.iff("dir_x", moving, g.div(null, bvx, bvhSafe),
                g.apply("sin", "deck_sin", "result", new String[]{"number"}, deckHd));
        Ref uz = g.iff("dir_z", moving, g.div(null, bvz, bvhSafe),
                g.mul(null, g.apply("cos", "deck_cos", "result", new String[]{"number"}, deckHd), g.k(-1)));
        Ref nx = g.mul("side_x", uz, g.k(-1));
        Ref nz = ux;

        Ref ax = g.sub("aim_x", bx, g.mul(null, ux, aimB));
        Ref az = g.sub("aim_z", bz, g.mul(null, uz, aimB));
        Ref ay = g.add("deck_y", by, deckH);
        Ref rx = g.sub("rel_x", x, ax);
        Ref rz = g.sub("rel_z", z, az);
        Ref s = g.add("along", g.mul(null, rx, ux), g.mul(null, rz, uz));
        Ref e = g.add("cross", g.mul(null, rx, nx), g.mul(null, rz, nz));
        Ref h = g.sub("deck_gap", g.sub(null, y, ay), g.k(gearHeight));
        Ref sRear = g.sub("deck_rear", aimB, g.mul(null, deckL, g.k(0.5)));
        Ref sFront = g.sub("deck_front_safe", g.add(null, aimB, g.mul(null, deckL, g.k(0.5))), g.k(3));
        Ref overDeck = g.and("over_deck", g.and(null, g.gt(null, s, sRear), g.lt(null, s, sFront)),
                g.lt(null, g.abs(null, e), g.mul(null, deckW, g.k(0.5))));

        Ref gap = g.mul("gap", s, g.k(-1));
        Ref lineup = g.min("lineup", g.mul(null, g.abs(null, e), g.k(lineupGain)), g.k(lineupMax));
        Ref gapToGo = g.sub("gap_to_go", gap, lineup);
        Ref wAlongRaw = g.clamp("close_raw", g.mul(null, gapToGo, g.k(closeGain)), -2 * closeMax, closeMax);
        Ref late = g.gt("late", s, g.k(overshoot));
        Ref wClose = g.iff("closing_speed", g.gt(null, gapToGo, g.k(0)), g.max(null, wAlongRaw, g.k(closeMin)),
                g.iff(null, late, g.min(null, wAlongRaw, g.k(-closeMin)), wAlongRaw));
        Ref turnSize = g.mul("turn_size", g.square(null, speed), g.k(2 / (11 * Math.tan(Math.toRadians(bankLimit)))));
        Ref slowness = g.clamp("slow_base", g.sub(null, g.k(1), g.div(null, bvh, g.k(slowBaseSpeed))), 0, 1);
        Ref extra = g.mul("pattern_extra", turnSize, slowness);
        Ref backLimit = g.mul("fly_back_to", g.add(null, g.k(reverseBack), extra), g.k(-1));
        Ref offset = g.max("pattern_offset", g.k(patternOffset), extra);
        Ref revPrev = g.gt(null, g.prev("reverse_flag", 0), g.k(0.5));
        Ref reverse = g.and("reverse", tracking, g.or(null, g.gt(null, s, g.k(reverseAhead)),
                g.and(null, revPrev, g.gt(null, s, backLimit))));
        g.store("reverse_flag", g.iff(null, reverse, g.k(1), g.k(0)));
        Ref wAlong = g.iff("along_speed", reverse, g.mul(null, g.add(null, bvh, g.k(closeMax)), g.k(-1)), wClose);
        Ref lineTarget = g.iff("line_offset", reverse, g.iff(null, g.lt(null, e, g.k(0)), g.mul(null, offset, g.k(-1)), offset), g.k(0));
        Ref wCross = g.clamp("cross_speed", g.mul(null, g.sub(null, e, lineTarget), g.k(-crossGain)), -crossMax, crossMax);
        Ref gx = g.add("ground_vx", bvx, g.add(null, g.mul(null, ux, wAlong), g.mul(null, nx, wCross)));
        Ref gz = g.add("ground_vz", bvz, g.add(null, g.mul(null, uz, wAlong), g.mul(null, nz, wCross)));
        Ref wantSpeed = g.sqrt("wanted_speed", g.add(null, g.square(null, gx), g.square(null, gz)));
        Ref alongGround = g.add("along_ground", g.add(null, g.mul(null, bvx, ux), g.mul(null, bvz, uz)), wAlong);
        Ref alongFloor = g.max(null, g.abs(null, alongGround), speed);
        Ref alongCourse = g.iff("along_course", g.lt(null, alongGround, g.k(0)), g.mul(null, alongFloor, g.k(-1)), alongFloor);
        Ref cx = g.add("course_vx", g.mul(null, ux, alongCourse), g.mul(null, nx, wCross));
        Ref cz = g.add("course_vz", g.mul(null, uz, alongCourse), g.mul(null, nz, wCross));
        Ref wantCourse = g.atan2("wanted_course", cx, g.mul(null, cz, g.k(-1)));

        Ref touchdown = g.and("touchdown", g.and(null, tracking, fresh), g.and(null, overDeck, g.and(null, g.lt(null, h, g.k(touchHeight)), g.gt(null, h, g.k(-1)))));
        Ref fellOff = g.lt("falling_off", g.sub(null, vy, bvy), g.k(-fallOffSink));
        Ref stayed = g.and("still_on_deck", g.gt(null, g.prev("landed_flag", 0), g.k(0.5)), g.not(null, fellOff));
        Ref landed = g.and("landed", on, g.or(null, stayed, touchdown));
        g.store("landed_flag", g.iff(null, landed, g.k(1), g.k(0)));

        Ref courseCmd = g.iff("course_cmd", tracking, wantCourse, yaw);
        Ref courseError = g.wrapError("course_error", courseCmd, heading);
        Ref nearDeck = g.and("near_deck", g.and(null, tracking, g.lt(null, h, g.k(lowBankHeight))),
                g.and(null, g.gt(null, s, g.k(-30)), g.lt(null, g.abs(null, e), deckW)));
        Ref bankLimitNow = g.iff("bank_limit", nearDeck, g.k(lowBankLimit), g.k(bankLimit));
        Ref bankLast = g.prev("bank_last", 0);
        Ref keepSide = g.and("keep_turning", g.gt(null, g.abs(null, courseError), g.k(120)), g.gt(null, g.abs(null, bankLast), g.k(1)));
        Ref bankRaw = g.iff("bank_raw", keepSide, g.mul(null, bankLast, g.k(100)), g.mul(null, courseError, g.k(bankGain)));
        Ref bank = g.min("bank", g.max(null, bankRaw, g.mul(null, bankLimitNow, g.k(-1))), bankLimitNow);
        g.store("bank_last", bank);
        Ref rollCmd = g.iff("roll_cmd", g.and(null, on, g.not(null, landed)), bank, g.k(0));

        Ref relAlong = g.add("closing_now", g.mul(null, g.sub(null, vx, bvx), ux), g.mul(null, g.sub(null, vz, bvz), uz));
        Ref tanSet = g.apply("tan", "glide_tan", "result", new String[]{"number"}, glideA);
        Ref tanG = g.min("glide_tan_now", tanSet, g.div(null, g.k(glideSinkMax), g.max(null, relAlong, g.k(1))));
        Ref glideH = g.mul("glide_height", g.max(null, gap, g.k(0)), tanG);
        Ref crossPen = g.mul("cross_penalty", g.max(null, g.sub(null, g.abs(null, e), g.max("cross_free", g.sub(null, g.mul(null, deckW, g.k(0.5)), g.k(2)), g.k(0.5))), g.k(0)), g.k(crossPenalty));
        Ref goAround = g.or("go_around", reverse, g.and(null, late, g.or(null, g.gt(null, h, g.k(commitHeight)), g.gt(null, s, sFront))));
        Ref hWanted = g.iff("wanted_gap", goAround, approachH,
                g.sub(null, g.min(null, approachH, g.add(null, glideH, crossPen)), g.k(plant)));
        Ref onGlide = g.and("on_glide", g.and(null, g.lt(null, glideH, approachH), g.lt(null, s, g.k(0))), g.not(null, reverse));
        Ref sink = g.iff("glide_sink", onGlide, g.mul(null, g.mul(null, g.max(null, relAlong, g.k(0)), tanG), g.k(-1)), g.k(0));
        Ref vyTrack = g.clamp("climb_track", g.add(null, g.add(null, bvy, sink), g.mul(null, g.sub(null, hWanted, h), g.k(heightGain))),
                -sinkRate, climbRate);
        Ref vySearch = g.clamp("climb_search", g.mul(null, g.sub(null, searchY, y), g.k(searchGain)), -sinkRate, climbRate);
        Ref vyCmd = g.iff("climb_cmd", tracking, vyTrack, vySearch);
        Ref pathCmd = g.atan2("path_cmd", vyCmd, g.max(null, speed, g.k(10)));
        PidRef pathPid = g.pid("path_pid", pathCmd, gamma, g.k(pathKp), g.k(pathKi), g.k(0),
                g.k(-pathTrim), g.k(pathTrim), false, g.or("path_reset", g.or(null, off, slowGround), landed));
        Ref pitchFly = g.clamp("pitch_fly", g.add(null, pathCmd, pathPid.output()), pitchMin, pitchMax);
        Ref pitchRoll = g.clamp("pitch_roll", pathCmd, -4, 12);
        Ref pitchOn = g.iff("pitch_on", landed, g.k(parkPitch), g.iff(null, slowGround, pitchRoll, pitchFly));
        Ref pitchCmd = g.iff("pitch_cmd", on, pitchOn, g.k(glidePitch));

        PidRef pitchPid = g.pid("pitch_pid", pitchCmd, pitch, g.k(pitchKp), g.k(pitchKi), g.k(pitchKd),
                g.k(-surfaceLimit), g.k(surfaceLimit), false, null);
        PidRef rollPid = g.pid("roll_pid", rollCmd, roll, g.k(rollKp), g.k(rollKi), g.k(rollKd),
                g.k(-surfaceLimit), g.k(surfaceLimit), false, null);
        Ref elev = pitchPid.output();
        Ref ail = rollPid.output();
        Ref pitchSurface = g.mul("elevator", elev, g.k(elevatorSign));
        Ref left = g.mul("flap_left", g.sub(null, pitchSurface, ail), g.k(surfaceSign));
        Ref right = g.mul("flap_right", g.add(null, pitchSurface, ail), g.k(-surfaceSign));
        g.servo("servo_left", 0, 0, 0);
        g.servo("servo_right", 1, 0, 0);
        g.connect(left, "servo_left", "angle");
        g.connect(right, "servo_right", "angle");

        Ref vecPitch = g.clamp("vector_pitch", g.mul(null, elev, g.k(vectorPitchGain * vectorPitchSign)), -15, 15);
        PidRef yawPid = g.pid("yaw_pid", g.iff("nose_target", slowGround, courseCmd, track), yaw, g.k(yawKp), g.k(0), g.k(yawKd), g.k(-15), g.k(15), true, off);
        Ref vecYaw = g.mul("vector_yaw", g.mul(null, yawPid.output(), g.k(vectorYawSign)), g.iff(null, on, g.k(1), g.k(0)));
        vectorOut(0, g.clamp("vec_west", vecYaw, 0, 15));
        vectorOut(1, g.clamp("vec_east", g.mul(null, vecYaw, g.k(-1)), 0, 15));
        vectorOut(2, g.clamp("vec_down", vecPitch, 0, 15));
        vectorOut(3, g.clamp("vec_up", g.mul(null, vecPitch, g.k(-1)), 0, 15));

        Ref alpha = g.sub("alpha", pitch, gamma);
        Ref turning = g.gt("turning", g.abs(null, courseError), g.k(turnError));
        Ref alphaLevel = g.iff("alpha_level", turning, g.k(alphaTarget), alpha);
        PidRef liftPid = g.pid("lift_pid", alphaLevel, g.k(alphaTarget), g.k(alphaKp), g.k(alphaKi), g.k(0),
                g.k(0), g.k(cruiseSpeed), false, g.or("lift_reset", g.or(null, off, slowGround), landed));
        Ref liftSpeed = g.add("lift_speed", g.k(minAirSpeed), liftPid.output());
        Ref liftBoost = g.clamp("lift_boost", g.mul(null, g.sub(null, alpha, g.k(alphaLimit)), g.k(alphaBoost)), 0, boostMax);
        Ref flySpeed = g.iff("fly_speed", g.and(null, tracking, g.not(null, turning)), g.max(null, wantSpeed, liftSpeed), liftSpeed);
        Ref speedCmd = g.iff("speed_cmd", landed, bvh, g.min(null, cruiseV, g.add(null, flySpeed, liftBoost)));
        PidRef speedPid = g.pid("speed_pid", speedCmd, speed, g.k(speedKp), g.k(speedKi), g.k(0),
                g.k(0), g.k(maxThrottle), false, off);
        Ref throttle = g.iff("throttle", off, g.k(0), speedPid.output());
        g.linkOut("throttle_out", TestPlane.THROTTLE_FREQ_1, TestPlane.THROTTLE_FREQ_2, 0, 0);
        g.connect(g.floor("throttle_level", g.add(null, throttle, g.k(0.5))), "throttle_out", "power");

        captions();
        g.autoLabels();
        g.layout(0, 0, 240, 16);
        return g.build();
    }

    private void captions() {
        g.label("carrier_name", "SET: carrier name on its Nameplate")
                .label("deck_height", "SET: deck Y minus radar Y")
                .label("aim_back", "SET: touchdown m behind radar point")
                .label("deck_length", "SET: deck length, m")
                .label("deck_width", "SET: deck width, m")
                .label("deck_heading", "Deck heading if the carrier stands")
                .label("cruise_y", "Lowest search altitude, abs Y")
                .label("cruise_speed", "Top airspeed, m/s")
                .label("approach_height", "Height above deck when behind")
                .label("glide_angle", "Glide onto the deck, degrees")
                .label("engage", "Engage link: lever + compass")
                .label("gyro", "Gyroscope #0: attitude")
                .label("pos", "Gyroscope #0: position")
                .label("on", "Autopilot engaged")
                .label("off", "Autopilot off")
                .label("speed", "Ground speed, m/s")
                .label("path_angle", "Flight path angle, degrees")
                .label("radar", "Radar: carrier by name")
                .label("seen", "Carrier on the radar now")
                .label("radar_moved", "Radar point moved this tick")
                .label("radar_update", "Fresh radar update")
                .label("radar_age_now", "Ticks since the radar update")
                .label("update_interval", "Ticks between radar updates")
                .label("radar_updates_now", "Updates since the carrier came in")
                .label("velocity_update", "Update usable for speed")
                .label("tracking", "Following the carrier")
                .label("lost_ticks_now", "Ticks without the carrier")
                .label("contact_fresh", "Saw it in the last 3 s")
                .label("radar_lead", "Radar delay to make up, s")
                .label("base_speed", "Carrier speed, m/s")
                .label("base_moving", "Carrier is moving")
                .label("dir_x", "Carrier course, east share")
                .label("dir_z", "Carrier course, south share")
                .label("deck_sin", "Standing deck, east share")
                .label("deck_cos", "Standing deck, north share")
                .label("side_x", "Right of the course, east share")
                .label("aim_x", "Touchdown point X")
                .label("aim_z", "Touchdown point Z")
                .label("deck_y", "Deck surface Y")
                .label("rel_x", "Plane east of touchdown, m")
                .label("rel_z", "Plane south of touchdown, m")
                .label("along", "Along course from touchdown, m")
                .label("cross", "Right of the course line, m")
                .label("deck_gap", "Skids above the deck, m")
                .label("deck_rear", "Deck rear edge, along course")
                .label("deck_front_safe", "Deck front edge minus 3 m")
                .label("over_deck", "Plane is over the deck")
                .label("gap", "Metres behind touchdown")
                .label("late", "Ahead of the touchdown point")
                .label("lineup", "Stay back while off the line, m")
                .label("lineup_lt", "Line-up under its cap?")
                .label("gap_to_go", "Gap to close now, m")
                .label("close_raw", "Catch-up speed from the gap")
                .label("closing_speed", "Catch-up speed, m/s")
                .label("reverse", "Far ahead: fly back past it")
                .label("along_speed", "Speed along the course, m/s")
                .label("line_offset", "Line to follow, m right")
                .label("turn_size", "Width of a U-turn now, m")
                .label("slow_base", "How slow the carrier is, 0..1")
                .label("pattern_extra", "Wider circuit if it is slow")
                .label("fly_back_to", "Fly back until this far behind")
                .label("pattern_offset", "Side offset flying back, m")
                .label("pattern_offset_gt", "Fixed offset is wider?")
                .label("get_reverse_flag", "Flying back, last tick")
                .label("set_reverse_flag", "Remembers flying back")
                .label("cross_speed", "Sideways speed to the line")
                .label("ground_vx", "Wanted ground speed east")
                .label("ground_vz", "Wanted ground speed south")
                .label("wanted_speed", "Wanted ground speed, m/s")
                .label("wanted_course", "Wanted course, compass deg")
                .label("along_ground", "Wanted speed along its course")
                .label("along_course", "Along part, at least own speed")
                .label("course_vx", "Course vector, east")
                .label("course_vz", "Course vector, south")
                .label("touchdown", "Skids reached the deck")
                .label("landed", "On deck: hold speed, nose down")
                .label("falling_off", "Dropping: slid off the deck")
                .label("still_on_deck", "Landed and not dropping")
                .label("course_cmd", "Course to fly")
                .label("course_error", "Course error, degrees")
                .label("track", "Track over the ground, compass")
                .label("heading", "Track, or nose on the ground")
                .label("closing_now", "Catching up now, m/s")
                .label("nose_target", "Nose along the track")
                .label("near_deck", "Low and close to the deck")
                .label("bank_limit", "Bank limit, low near the deck")
                .label("keep_turning", "Turning around: keep the side")
                .label("get_bank_last", "Bank on the last tick")
                .label("set_bank_last", "Remembers the bank")
                .label("bank_raw", "Bank from the course error")
                .label("bank", "Bank angle, limited")
                .label("bank_lt", "Bank under the limit?")
                .label("roll_cmd", "Roll to hold")
                .label("glide_tan", "glide_angle as a ratio")
                .label("glide_tan_now", "Slope it can follow now")
                .label("glide_tan_now_lt", "glide_angle slope is gentler?")
                .label("glide_height", "Glide line height here")
                .label("cross_penalty", "Stay high while off the line")
                .label("cross_free", "Off the line allowed, m")
                .label("cross_free_gt", "Margin above 0.5 m?")
                .label("go_around", "Hold approach height")
                .label("wanted_gap", "Wanted height above deck")
                .label("on_glide", "On the glide down")
                .label("glide_sink", "Sink rate of the glide")
                .label("climb_track", "Climb rate near the carrier")
                .label("climb_search", "Climb rate to search height")
                .label("hold_y", "Height while slow or held")
                .label("get_held_y", "Height kept, last tick")
                .label("set_held_y", "Remembers the height")
                .label("search_y", "Search height: cruise_y or higher")
                .label("search_y_gt", "cruise_y above the kept height?")
                .label("climb_cmd", "Climb rate to fly, m/s")
                .label("path_cmd", "Path angle to fly")
                .label("taxi", "Too slow to fly yet")
                .label("path_pid", "Path angle hold")
                .label("path_reset", "Path hold off")
                .label("pitch_fly", "Pitch in flight")
                .label("pitch_roll", "Pitch on the takeoff run")
                .label("pitch_on", "Pitch while engaged")
                .label("pitch_cmd", "Pitch to hold")
                .label("pitch_pid", "Pitch hold")
                .label("roll_pid", "Roll hold")
                .label("elevator", "Elevator part of the flaps")
                .label("flap_left", "Left flap angle")
                .label("flap_right", "Right flap angle")
                .label("servo_left", "Servo bearing 0: left flap")
                .label("servo_right", "Servo bearing 1: right flap")
                .label("vector_pitch", "Thrust vector for pitch")
                .label("yaw_pid", "Nose to the track with thrust")
                .label("vector_yaw", "Thrust vector for course")
                .label("alpha", "Angle of attack, degrees")
                .label("alpha_level", "Attack angle, held in turns")
                .label("lift_pid", "Speed the wings need")
                .label("lift_reset", "Lift speed hold off")
                .label("lift_speed", "Airspeed for enough lift")
                .label("lift_boost", "Extra speed at high alpha")
                .label("turning", "Turning hard: fly slow")
                .label("fly_speed", "Speed to fly")
                .label("speed_cmd", "Speed: carrier speed on deck")
                .label("speed_pid", "Speed hold")
                .label("throttle", "Throttle 0..15")
                .label("throttle_level", "Throttle as a redstone level")
                .label("throttle_out", "Link to the thruster: throttle")
                .label("get_landed_flag", "Landed on the last tick")
                .label("set_landed_flag", "Stays landed")
                .label("get_radar_age", "Radar age, last tick")
                .label("set_radar_age", "Remembers the radar age")
                .label("get_radar_updates", "Updates, last tick")
                .label("set_radar_updates", "Remembers the update count")
                .label("get_lost_ticks", "Ticks lost, last tick")
                .label("set_lost_ticks", "Remembers ticks lost")
                .label("get_seen_ever", "Saw the carrier before")
                .label("set_seen_ever", "Remembers it saw the carrier");
        for (String axis : new String[]{"x", "y", "z"}) {
            g.label("get_r" + axis, "Radar " + axis + " on the last tick")
                    .label("set_r" + axis, "Remembers radar " + axis)
                    .label("base_raw_v" + axis, "Carrier " + axis + " speed, raw")
                    .label("base_v" + axis, "Carrier " + axis + " speed, m/s")
                    .label("get_bv" + axis, "Carrier " + axis + " speed, last tick")
                    .label("set_bv" + axis, "Remembers carrier " + axis + " speed")
                    .label("base_" + axis, "Carrier " + axis + " now")
                    .label("get_b" + axis, "Carrier " + axis + ", last tick")
                    .label("set_b" + axis, "Remembers carrier " + axis);
        }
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

    private Ref baseVelocity(String axis, Ref measured, Ref last, Ref interval, Ref valid) {
        Ref previous = g.prev("bv" + axis, 0);
        Ref raw = g.div("base_raw_v" + axis, g.mul(null, g.sub(null, measured, last), g.k(20)), g.max(null, interval, g.k(1)));
        Ref sane = g.lt(null, g.abs(null, raw), g.k(120));
        Ref next = g.iff("base_v" + axis, g.and(null, valid, sane),
                g.add(null, previous, g.mul(null, g.sub(null, raw, previous), g.k(velSmooth))), previous);
        g.store("bv" + axis, next);
        return next;
    }

    private Ref baseAxis(String axis, Ref measured, Ref velocity, Ref lead, Ref seen) {
        Ref previous = g.prev("b" + axis, 0);
        Ref next = g.iff("base_" + axis, seen, g.add(null, measured, g.mul(null, velocity, lead)),
                g.add(null, previous, g.mul(null, velocity, g.k(0.05))));
        g.store("b" + axis, next);
        return next;
    }

    private void vectorOut(int index, Ref value) {
        String id = "vector_" + TestPlane.VECTOR_SIDES[index];
        g.linkOut(id, TestPlane.VECTOR_FREQ_1, TestPlane.VECTOR_FREQ_2[index], 0, 0);
        g.connect(g.floor(id + "_level", g.add(null, value, g.k(0.5))), id, "power");
    }

    public Path export(Path file) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, build().toString(), StandardCharsets.UTF_8);
        return file;
    }
}
