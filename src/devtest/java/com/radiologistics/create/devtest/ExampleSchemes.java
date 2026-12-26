package com.radiologistics.create.devtest;

import com.radiologistics.create.devtest.GraphBuilder.PidRef;
import com.radiologistics.create.devtest.GraphBuilder.Ref;
import com.radiologistics.create.node.nodes.DisplayLinkNode;
import com.radiologistics.create.node.nodes.ScreenNode;
import com.radiologistics.create.node.nodes.ServoAngleNode;
import net.minecraft.nbt.CompoundTag;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public final class ExampleSchemes {
    public static final Map<String, Supplier<GraphBuilder>> GENERATED = new LinkedHashMap<>();

    static {
        GENERATED.put("speedometer", ExampleSchemes::speedometer);
        GENERATED.put("altimeter", ExampleSchemes::altimeter);
        GENERATED.put("compass", ExampleSchemes::compass);
        GENERATED.put("artificial_horizon", ExampleSchemes::artificialHorizon);
        GENERATED.put("mouse_flight", ExampleSchemes::mouseFlight);
        GENERATED.put("waypoint_autopilot", ExampleSchemes::waypointAutopilot);
        GENERATED.put("stabilizer", ExampleSchemes::stabilizer);
        GENERATED.put("stock_exchange", ExampleSchemes::stockExchange);
        GENERATED.put("production_stats", ExampleSchemes::productionStats);
        GENERATED.put("radio_gate_receiver", ExampleSchemes::radioGateReceiver);
        GENERATED.put("radio_gate_sender", ExampleSchemes::radioGateSender);
        GENERATED.put("radio_jammer", ExampleSchemes::radioJammer);
        GENERATED.put("greeter", ExampleSchemes::greeter);
        GENERATED.put("pilot_hud", ExampleSchemes::pilotHud);
        GENERATED.put("station_announcer", ExampleSchemes::stationAnnouncer);
        GENERATED.put("searchlight", ExampleSchemes::searchlight);
    }

    private ExampleSchemes() {
    }

    public static CompoundTag build(String id) {
        Supplier<GraphBuilder> builder = GENERATED.get(id);
        if (builder == null) throw new IllegalArgumentException("Unknown example " + id);
        return builder.get().build();
    }

    public static void writeAll(Path dir) throws IOException {
        Files.createDirectories(dir);
        for (String id : GENERATED.keySet()) {
            Files.writeString(dir.resolve(id + ".snbt"), build(id).toString(), StandardCharsets.UTF_8);
        }
    }

    private static GraphBuilder finish(GraphBuilder g) {
        return g.autoLabels().layout(0, 0, 240, 16);
    }

    private static Ref textVar(GraphBuilder g, String name, String initial) {
        g.textVariable(name, initial, "text");
        String id = "get_" + name;
        g.getVar(id, name, 0, 0);
        return g.ref(id, "value");
    }

    private static Ref on(GraphBuilder g, String id) {
        return g.gt(id + "_on", g.ref(id, "value"), g.k(0));
    }

    private static Ref screen(GraphBuilder g, String id, int index, Ref gizmos) {
        ((ScreenNode) g.node("screen", id, 0, 0)).setScreenIndex(index);
        g.connect(gizmos, id, "gizmos");
        return gizmos;
    }

    static GraphBuilder speedometer() {
        GraphBuilder g = new GraphBuilder();
        g.comment("about", "Speedometer: shows how fast your craft moves, in blocks per second. Put gyroscope 0 and screen 0 on the craft. Set the end of the scale in the max speed node.", 0, 0);
        g.gyroPosition("position", 0, 0);
        Ref x = g.ref("position", "x");
        Ref y = g.ref("position", "y");
        Ref z = g.ref("position", "z");
        Ref max = g.param("max_speed", 40);
        String measure = g.custom("measure", List.of("x", "y", "z", "px", "py", "pz", "last"), List.of("speed"), """
                double raw = hypot(hypot(x - px, y - py), z - pz) * 20;
                speed = last + (raw - last) * 0.2;
                if (raw > 200) { speed = last; }
                """, "x", x, "y", y, "z", z, "px", g.prev("speed_x", 0), "py", g.prev("speed_y", 0), "pz", g.prev("speed_z", 0), "last", g.prev("speed_now", 0));
        g.store("speed_x", x);
        g.store("speed_y", y);
        g.store("speed_z", z);
        g.store("speed_now", g.ref(measure, "speed"));
        String dial = g.custom("dial", List.of("speed", "top"), List.of("gizmos"), """
                double a = rad(-120 + 240 * clamp(speed / max(top, 1), 0, 1));
                string g = '[{"type":"2d","shape":"rect","x":50,"y":50,"w":100,"h":100,"color":"#C0101820","layer":-1}';
                g = g + ',{"type":"2d","shape":"circle","x":50,"y":50,"w":92,"h":92,"color":"#60FFFFFF","outline":1}';
                g = g + ',{"type":"2d","shape":"text","x":21,"y":67,"text":"0","color":"#9FB8C8","scale":0.6}';
                g = g + ',{"type":"2d","shape":"text","x":21,"y":33,"text":"' + fixed(top / 4, 0) + '","color":"#9FB8C8","scale":0.6}';
                g = g + ',{"type":"2d","shape":"text","x":50,"y":15,"text":"' + fixed(top / 2, 0) + '","color":"#9FB8C8","scale":0.6}';
                g = g + ',{"type":"2d","shape":"text","x":79,"y":33,"text":"' + fixed(top * 3 / 4, 0) + '","color":"#9FB8C8","scale":0.6}';
                g = g + ',{"type":"2d","shape":"text","x":79,"y":67,"text":"' + fixed(top, 0) + '","color":"#9FB8C8","scale":0.6}';
                g = g + ',{"type":"2d","shape":"rect","x":' + fixed(50 + sin(a) * 13, 2) + ',"y":' + fixed(50 - cos(a) * 13, 2) + ',"w":2,"h":26,"rot":' + fixed(deg(a), 1) + ',"color":"#FFD060"}';
                g = g + ',{"type":"2d","shape":"circle","x":50,"y":50,"w":6,"h":6,"color":"#FFD060"}';
                g = g + ',{"type":"2d","shape":"text","x":50,"y":73,"text":"' + fixed(speed, 1) + '","color":"#80FFFF"}';
                gizmos = g + ',{"type":"2d","shape":"text","x":50,"y":84,"text":"blocks/s","color":"#9FB8C8","scale":0.5}]';
                """, "speed", g.ref(measure, "speed"), "top", max);
        screen(g, "speed_screen", 0, g.ref(dial, "gizmos"));
        g.label("position", "Gyroscope 0 position")
                .label("max_speed", "Max speed on the scale")
                .label("measure", "Speed in blocks per second")
                .label("dial", "Speedometer dial")
                .label("speed_screen", "Screen 0");
        return finish(g);
    }

    static GraphBuilder altimeter() {
        GraphBuilder g = new GraphBuilder();
        g.comment("about", "Altimeter: shows the height of your craft and how fast it climbs or sinks, in blocks per second. Put gyroscope 0 and screen 0 on the craft.", 0, 0);
        g.gyroPosition("position", 0, 0);
        Ref y = g.ref("position", "y");
        String measure = g.custom("measure", List.of("y", "py", "last"), List.of("climb"), """
                double raw = (y - py) * 20;
                climb = last + (raw - last) * 0.2;
                if (abs(raw) > 200) { climb = last; }
                """, "y", y, "py", g.prev("height_y", 0), "last", g.prev("climb_now", 0));
        g.store("height_y", y);
        g.store("climb_now", g.ref(measure, "climb"));
        String panel = g.custom("panel", List.of("height", "climb"), List.of("gizmos"), """
                double bar = clamp(climb * 4, -40, 40);
                string color = '#80FFFF';
                string plus = '';
                if (climb >= 0.05) { color = '#60FF80'; plus = '+'; }
                if (climb <= -0.05) { color = '#FF9050'; }
                string g = '[{"type":"2d","shape":"rect","x":50,"y":50,"w":100,"h":100,"color":"#C0101820","layer":-1}';
                g = g + ',{"type":"2d","shape":"text","x":42,"y":16,"text":"HEIGHT","color":"#9FB8C8","scale":0.6}';
                g = g + ',{"type":"2d","shape":"text","x":42,"y":38,"text":"' + fixed(height, 0) + '","color":"#FFFFFF","scale":2}';
                g = g + ',{"type":"2d","shape":"text","x":42,"y":66,"text":"' + plus + fixed(climb, 1) + '","color":"' + color + '"}';
                g = g + ',{"type":"2d","shape":"text","x":42,"y":78,"text":"blocks/s","color":"#9FB8C8","scale":0.5}';
                g = g + ',{"type":"2d","shape":"rect","x":88,"y":50,"w":8,"h":82,"color":"#40FFFFFF"}';
                g = g + ',{"type":"2d","shape":"rect","x":88,"y":' + fixed(50 - bar / 2, 1) + ',"w":8,"h":' + fixed(abs(bar), 1) + ',"color":"' + color + '"}';
                gizmos = g + ',{"type":"2d","shape":"rect","x":88,"y":50,"w":12,"h":1,"color":"#FFFFFF","layer":1}]';
                """, "height", y, "climb", g.ref(measure, "climb"));
        screen(g, "height_screen", 0, g.ref(panel, "gizmos"));
        g.label("position", "Gyroscope 0 position")
                .label("measure", "Climb in blocks per second")
                .label("panel", "Altimeter panel")
                .label("height_screen", "Screen 0");
        return finish(g);
    }

    static GraphBuilder compass() {
        GraphBuilder g = new GraphBuilder();
        g.comment("about", "Compass: shows where the arrow of gyroscope 0 points. 0 is north, 90 east, 180 south, 270 west. Put the gyroscope on the craft with its arrow toward the nose.", 0, 0);
        g.gyro("gyro", 0, 0);
        String rose = g.custom("rose", List.of("yaw"), List.of("gizmos"), """
                double heading = round((yaw + 360) % 360) % 360;
                string side = part('N,NE,E,SE,S,SW,W,NW', ',', floor((heading + 22.5) / 45) % 8);
                double n = rad(-yaw);
                double e = rad(90 - yaw);
                string g = '[{"type":"2d","shape":"rect","x":50,"y":50,"w":100,"h":100,"color":"#C0101820","layer":-1}';
                g = g + ',{"type":"2d","shape":"circle","x":50,"y":54,"w":84,"h":84,"color":"#60FFFFFF","outline":1}';
                g = g + ',{"type":"2d","shape":"text","x":' + fixed(50 + sin(n) * 32, 1) + ',"y":' + fixed(54 - cos(n) * 32, 1) + ',"text":"N","color":"#FF6060"}';
                g = g + ',{"type":"2d","shape":"text","x":' + fixed(50 + sin(e) * 32, 1) + ',"y":' + fixed(54 - cos(e) * 32, 1) + ',"text":"E","color":"#FFFFFF"}';
                g = g + ',{"type":"2d","shape":"text","x":' + fixed(50 - sin(n) * 32, 1) + ',"y":' + fixed(54 + cos(n) * 32, 1) + ',"text":"S","color":"#FFFFFF"}';
                g = g + ',{"type":"2d","shape":"text","x":' + fixed(50 - sin(e) * 32, 1) + ',"y":' + fixed(54 + cos(e) * 32, 1) + ',"text":"W","color":"#FFFFFF"}';
                g = g + ',{"type":"2d","shape":"rect","x":50,"y":8,"w":2,"h":10,"color":"#FFD060"}';
                g = g + ',{"type":"2d","shape":"text","x":50,"y":50,"text":"' + fixed(heading, 0) + '","color":"#80FFFF","scale":1.3}';
                gizmos = g + ',{"type":"2d","shape":"text","x":50,"y":63,"text":"' + side + '","color":"#9FB8C8","scale":0.8}]';
                """, "yaw", g.ref("gyro", "Yaw"));
        screen(g, "compass_screen", 0, g.ref(rose, "gizmos"));
        g.label("gyro", "Gyroscope 0")
                .label("rose", "Compass rose")
                .label("compass_screen", "Screen 0");
        return finish(g);
    }

    static GraphBuilder artificialHorizon() {
        GraphBuilder g = new GraphBuilder();
        g.comment("about", "Artificial horizon: the blue line is the horizon, the yellow mark is your craft. The line drops when the nose goes up and tilts against the roll. Put gyroscope 0 on the craft with its arrow toward the nose.", 0, 0);
        g.gyro("gyro", 0, 0);
        String horizon = g.custom("horizon", List.of("pitch", "roll"), List.of("gizmos"), """
                double p = pitch;
                double r = roll;
                if (abs(pitch) > 90) {
                    p = sign(pitch) * 180 - pitch;
                    r = roll + 180;
                }
                double d = clamp(p, -28, 28);
                double sx = sin(rad(r));
                double sy = cos(rad(r));
                string turn = fixed(-r, 1);
                string g = '[{"type":"2d","shape":"rect","x":50,"y":50,"w":100,"h":100,"color":"#C0102848","layer":-1}';
                g = g + ',{"type":"2d","shape":"rect","x":' + fixed(50 + sx * (d + 6), 1) + ',"y":' + fixed(50 + sy * (d + 6), 1) + ',"w":70,"h":10,"rot":' + turn + ',"color":"#A0805030"}';
                g = g + ',{"type":"2d","shape":"rect","x":' + fixed(50 + sx * d, 1) + ',"y":' + fixed(50 + sy * d, 1) + ',"w":70,"h":2,"rot":' + turn + ',"color":"#60D0FF"}';
                g = g + ',{"type":"2d","shape":"rect","x":' + fixed(50 + sx * (d - 10), 1) + ',"y":' + fixed(50 + sy * (d - 10), 1) + ',"w":18,"h":1,"rot":' + turn + ',"color":"#A0FFFFFF"}';
                g = g + ',{"type":"2d","shape":"rect","x":' + fixed(50 + sx * (d + 10), 1) + ',"y":' + fixed(50 + sy * (d + 10), 1) + ',"w":18,"h":1,"rot":' + turn + ',"color":"#A0FFFFFF"}';
                g = g + ',{"type":"2d","shape":"rect","x":34,"y":50,"w":16,"h":2,"color":"#FFD060","layer":1}';
                g = g + ',{"type":"2d","shape":"rect","x":66,"y":50,"w":16,"h":2,"color":"#FFD060","layer":1}';
                g = g + ',{"type":"2d","shape":"rect","x":50,"y":50,"w":4,"h":4,"color":"#FFD060","layer":1}';
                g = g + ',{"type":"2d","shape":"text","x":26,"y":92,"text":"PITCH ' + fixed(pitch, 0) + '","color":"#FFFFFF","scale":0.6,"layer":1}';
                gizmos = g + ',{"type":"2d","shape":"text","x":74,"y":92,"text":"ROLL ' + fixed(roll, 0) + '","color":"#FFFFFF","scale":0.6,"layer":1}]';
                """, "pitch", g.ref("gyro", "Pitch"), "roll", g.ref("gyro", "Roll"));
        screen(g, "horizon_screen", 0, g.ref(horizon, "gizmos"));
        g.label("gyro", "Gyroscope 0")
                .label("horizon", "Horizon drawing")
                .label("horizon_screen", "Screen 0");
        return finish(g);
    }

    static GraphBuilder mouseFlight() {
        return mouseFlight(false);
    }

    static GraphBuilder mouseFlight(boolean scripted) {
        GraphBuilder g = new GraphBuilder();
        g.comment("about", "Mouse flight: the plane flies where you look. Wear the Pilot Helmet linked to this computer, take the seat and switch on the engage lever. Look up or down to climb or dive, look left or right and the plane banks into the turn.", 0, 0);
        g.comment("hardware", "Hardware: gyroscope 0 with its arrow to the nose. Servo bearing 0 = left elevator, 1 = right elevator, 2 = left aileron, 3 = right aileron, 4 = rudder. The bearings face out to the wingtips, so one angle moves the ailerons opposite ways, and the right elevator takes the angle with a minus. Engage lever on a Redstone Link tuned to lever + compass. If a surface moves the wrong way, set its sign to -1.", 0, 0);
        g.gyro("gyro", 0, 0);
        if (scripted) {
            g.getVar("look_pitch", "look_pitch", 0, 0);
            g.getVar("look_yaw", "look_yaw", 0, 0);
        } else {
            g.node("helmet_rotation", "look", 0, 0);
        }
        Ref lookPitch = scripted ? g.ref("look_pitch", "value") : g.ref("look", "pitch");
        Ref lookYaw = scripted ? g.ref("look_yaw", "value") : g.ref("look", "yaw");
        g.linkIn("engage", "minecraft:lever", "minecraft:compass", 0, 0);
        Ref engaged = on(g, "engage");
        Ref off = g.not("disengaged", engaged);
        Ref pitch = g.ref("gyro", "Pitch");
        Ref roll = g.ref("gyro", "Roll");
        Ref yaw = g.ref("gyro", "Yaw");

        Ref turnGain = g.param("turn_gain", 1.2);
        Ref elevatorSign = g.param("elevator_sign", 1);
        Ref aileronSign = g.param("aileron_sign", -1);
        Ref rudderSign = g.param("rudder_sign", 1);

        Ref climb = g.clamp("climb_target", lookPitch, -25, 25);
        g.node("degree_vector", "heading_error", 0, 0);
        g.connect(yaw, "heading_error", "a").connect(lookYaw, "heading_error", "b");
        Ref headingError = g.ref("heading_error", "result");
        Ref bank = g.clamp("bank_target", g.mul(null, headingError, turnGain), -40, 40);

        PidRef elevator = g.pid("pitch_pid", climb, pitch, g.k(1.2), g.k(0.2), g.k(0.3), g.k(-25), g.k(25), false, off);
        PidRef aileron = g.pid("roll_pid", bank, roll, g.k(0.8), g.k(0.03), g.k(0.2), g.k(-25), g.k(25), false, off);
        Ref rudder = g.clamp("rudder_cmd", g.mul(null, headingError, g.k(0.5)), -20, 20);
        Ref live = g.iff("live", engaged, g.k(1), g.k(0));

        Ref elevatorAngle = g.mul("elevator_angle", g.mul(null, elevator.output(), live), elevatorSign);
        surface(g, "elevator_left", 0, elevatorAngle);
        surface(g, "elevator_right", 1, g.mul("elevator_mirrored", elevatorAngle, g.k(-1)));
        Ref aileronAngle = g.mul("aileron_angle", g.mul(null, aileron.output(), live), aileronSign);
        surface(g, "aileron_left", 2, aileronAngle);
        surface(g, "aileron_right", 3, aileronAngle);
        surface(g, "rudder", 4, g.mul(null, g.mul(null, rudder, live), rudderSign));

        String hud = g.custom("hud", List.of("on", "climb", "bank"), List.of("gizmos"), """
                string state = 'OFF';
                string color = '#FF6060';
                if (on) {
                    state = 'ON';
                    color = '#60FF80';
                }
                gizmos = '[{"type":"2d","shape":"rect","x":72,"y":27,"w":128,"h":38,"color":"#A0081420","layer":-1},'
                    + '{"type":"2d","shape":"text","x":72,"y":18,"text":"MOUSE FLIGHT ' + state + '","color":"' + color + '"},'
                    + '{"type":"2d","shape":"text","x":40,"y":34,"text":"CLIMB ' + fixed(climb, 0) + '","color":"#FFFFFF"},'
                    + '{"type":"2d","shape":"text","x":104,"y":34,"text":"BANK ' + fixed(bank, 0) + '","color":"#FFFFFF"}]';
                """, "on", engaged, "climb", climb, "bank", bank);
        g.node("helmet_screen", "visor", 0, 0);
        g.connect(g.ref(hud, "gizmos"), "visor", "gizmos");

        if (!scripted) {
            g.label("look", "Where the pilot looks");
        }
        g.label("elevator_mirrored", "The right bearing faces the other way")
                .label("gyro", "Gyroscope 0: plane attitude")
                .label("engage", "Engage lever (lever + compass)")
                .label("climb_target", "Climb angle = look pitch")
                .label("heading_error", "Turn left/right to the look")
                .label("bank_target", "Bank angle for the turn")
                .label("pitch_pid", "Elevator holds the climb angle")
                .label("roll_pid", "Ailerons hold the bank angle")
                .label("rudder_cmd", "Rudder helps the turn")
                .label("hud", "Status on the visor");
        return finish(g);
    }

    static GraphBuilder waypointAutopilot() {
        GraphBuilder g = new GraphBuilder();
        g.comment("about", "Waypoint autopilot: the plane flies to the world X, Y, Z set here and circles over it. It banks towards the waypoint and climbs or descends to its height.", 0, 0);
        g.comment("hardware", "Hardware: gyroscope 0 with its arrow to the nose. Servo bearing 0 = rudder, 1 = left elevator, 2 = right elevator, 3 = left aileron, 4 = right aileron. Elevator and aileron bearings face out to the wingtips. If a surface moves the wrong way, put a minus on its angle.", 0, 0);
        g.number("number_wp_x", 0, 0, 0).number("number_wp_y", 100, 0, 0).number("number_wp_z", -300, 0, 0);
        g.gyroTarget("gyroscope_target_nav", 0, 0).gyro("gyroscope_att", 0, 0).gyroPosition("gyroscope_pos", 0, 0);
        g.link("number_wp_x", "value", "gyroscope_target_nav", "x")
                .link("number_wp_y", "value", "gyroscope_target_nav", "y")
                .link("number_wp_z", "value", "gyroscope_target_nav", "z");
        Ref turn = g.ref("gyroscope_target_nav", "yaw");
        Ref climb = g.pid("pid_height", g.ref("number_wp_y", "value"), g.ref("gyroscope_pos", "y"), g.k(2), g.k(0), g.k(2), g.k(-12), g.k(20), false, null).output();
        Ref bank = g.clamp("bank_target", g.mul(null, turn, g.param("turn_gain", 0.8)), -35, 35);
        Ref elevator = g.pid("pid_elevator", climb, g.ref("gyroscope_att", "Pitch"), g.k(1.2), g.k(0.4), g.k(0.3), g.k(-25), g.k(25), false, null).output();
        Ref aileron = g.pid("pid_aileron", bank, g.ref("gyroscope_att", "Roll"), g.k(0.8), g.k(0.03), g.k(0.2), g.k(-25), g.k(25), false, null).output();
        Ref rudder = g.clamp("rudder_cmd", g.mul(null, turn, g.param("rudder_gain", 0.4)), -20, 20);

        surface(g, "rudder", 0, rudder);
        surface(g, "elevator_left", 1, elevator);
        surface(g, "elevator_right", 2, g.mul("elevator_mirrored", elevator, g.k(-1)));
        Ref aileronAngle = g.mul("aileron_angle", aileron, g.k(-1));
        surface(g, "aileron_left", 3, aileronAngle);
        surface(g, "aileron_right", 4, aileronAngle);
        g.node("number_viewer", "number_viewer_distance", 0, 0);
        g.link("gyroscope_target_nav", "distance", "number_viewer_distance", "value");

        g.label("number_wp_x", "Waypoint X")
                .label("number_wp_y", "Waypoint Y: height to fly at")
                .label("number_wp_z", "Waypoint Z")
                .label("gyroscope_target_nav", "Direction and distance to the waypoint")
                .label("gyroscope_att", "Gyroscope 0: plane attitude")
                .label("gyroscope_pos", "Plane height")
                .label("pid_height", "Climb angle that reaches the height")
                .label("bank_target", "Bank angle towards the waypoint")
                .label("pid_elevator", "Elevators hold the climb angle")
                .label("pid_aileron", "Ailerons hold the bank angle")
                .label("rudder_cmd", "Rudder helps the turn")
                .label("elevator_mirrored", "The right bearing faces the other way")
                .label("aileron_angle", "Minus: a positive angle rolls left")
                .label("number_viewer_distance", "Blocks left to the waypoint");
        return finish(g);
    }

    private static void surface(GraphBuilder g, String id, int bearing, Ref angle) {
        g.servo(id, bearing, 0, 0);
        g.connect(angle, id, "angle");
        g.label(id, "Servo bearing " + bearing + ": " + id.replace('_', ' '));
    }

    static GraphBuilder stabilizer() {
        GraphBuilder g = new GraphBuilder();
        g.comment("about", "Self-levelling deck: two servo bearings keep a deck level while the ship rolls and pitches. Gyroscope 0 sits on the deck itself. Switch it on with a lever on a Redstone Link tuned to lever + slime ball; switched off, the deck returns to 0.", 0, 0);
        g.comment("hardware", "Servo bearing 0 tilts the deck forward and back, servo bearing 1 tilts it left and right. If the deck tilts further instead of levelling, set that axis sign to -1. A screen shows an artificial horizon.", 0, 0);
        g.gyro("deck_gyro", 0, 0);
        g.linkIn("enable", "minecraft:lever", "minecraft:slime_ball", 0, 0);
        Ref enabled = on(g, "enable");
        Ref gain = g.param("gain", 0.2);
        level(g, "pitch", 0, g.ref("deck_gyro", "Pitch"), g.param("pitch_sign", 1), gain, enabled);
        level(g, "roll", 1, g.ref("deck_gyro", "Roll"), g.param("roll_sign", 1), gain, enabled);

        String horizon = g.custom("horizon", List.of("pitch", "roll", "on"), List.of("gizmos"), """
                double y = clamp(50 + pitch * 2, 5, 95);
                string state = 'OFF';
                string color = '#FF6060';
                if (on) {
                    state = 'LEVELLING';
                    color = '#60FF80';
                }
                gizmos = '[{"type":"2d","shape":"rect","x":50,"y":50,"w":100,"h":100,"color":"#C0102030","layer":-1},'
                    + '{"type":"2d","shape":"rect","x":50,"y":' + fixed(y, 1) + ',"w":80,"h":2,"rot":' + fixed(-roll, 1) + ',"color":"#60D0FF"},'
                    + '{"type":"2d","shape":"rect","x":50,"y":50,"w":12,"h":1,"color":"#FFFFFF"},'
                    + '{"type":"2d","shape":"text","x":50,"y":10,"text":"' + state + '","color":"' + color + '","scale":0.5},'
                    + '{"type":"2d","shape":"text","x":50,"y":90,"text":"pitch ' + fixed(pitch, 1) + '  roll ' + fixed(roll, 1) + '","color":"#FFFFFF","scale":0.4}]';
                """, "pitch", g.ref("deck_gyro", "Pitch"), "roll", g.ref("deck_gyro", "Roll"), "on", enabled);
        screen(g, "horizon_screen", 0, g.ref(horizon, "gizmos"));

        g.label("deck_gyro", "Gyroscope 0 on the deck")
                .label("enable", "Enable lever (lever + slime ball)")
                .label("gain", "How fast the deck corrects")
                .label("horizon", "Artificial horizon")
                .label("horizon_screen", "Screen 0");
        return finish(g);
    }

    private static void level(GraphBuilder g, String axis, int bearing, Ref tilt, Ref sign, Ref gain, Ref enabled) {
        Ref previous = g.prev(axis + "_cmd", 0);
        Ref correction = g.mul(axis + "_step", g.mul(null, tilt, gain), sign);
        Ref next = g.clamp(axis + "_limited", g.sub(null, previous, correction), -45, 45);
        Ref command = g.iff(axis + "_command", enabled, next, g.k(0));
        g.store(axis + "_cmd", command);
        String id = axis + "_bearing";
        g.servo(id, bearing, 0, 0);
        g.connect(command, id, "angle");
        g.label("get_" + axis + "_cmd", "Last " + axis + " command")
                .label(axis + "_step", "Correction against the " + axis)
                .label(axis + "_limited", "New " + axis + " angle, max 45")
                .label(axis + "_command", "0 while switched off")
                .label("set_" + axis + "_cmd", "Remember the " + axis + " command")
                .label(id, "Servo bearing " + bearing + ": " + axis);
    }

    static GraphBuilder stockExchange() {
        GraphBuilder g = new GraphBuilder();
        g.comment("about", "Stock exchange: three goods change price every period. Prices drift at random, drift up with demand and slowly return to their base price (10, 25 and 80, set in the market script). The Display Board shows the price list, Screen 0 the chart.", 0, 0);
        g.comment("hardware", "Demand comes from Redstone Links tuned to emerald + iron ingot, gold ingot or diamond: use analog levers or Create's threshold switches, 0 = no demand, 15 = huge demand. Set the board position on the board node to a Create Display Board.", 0, 0);
        Ref t = g.prev("t", 0);
        Ref p1 = g.prev("p1", 10);
        Ref p2 = g.prev("p2", 25);
        Ref p3 = g.prev("p3", 80);
        Ref c1 = g.prev("c1", 0);
        Ref c2 = g.prev("c2", 0);
        Ref c3 = g.prev("c3", 0);
        Ref period = g.param("period", 100);
        Ref r1 = g.wire("random", "noise_1", "result", "min", -1, "max", 1);
        Ref r2 = g.wire("random", "noise_2", "result", "min", -1, "max", 1);
        Ref r3 = g.wire("random", "noise_3", "result", "min", -1, "max", 1);
        g.linkIn("demand_1", "minecraft:emerald", "minecraft:iron_ingot", 0, 0);
        g.linkIn("demand_2", "minecraft:emerald", "minecraft:gold_ingot", 0, 0);
        g.linkIn("demand_3", "minecraft:emerald", "minecraft:diamond", 0, 0);

        String market = g.custom("market",
                List.of("t", "period", "p1", "p2", "p3", "c1", "c2", "c3", "r1", "r2", "r3", "d1", "d2", "d3"),
                List.of("next_t", "next_p1", "next_p2", "next_p3", "next_c1", "next_c2", "next_c3"), """
                next_t = t + 1;
                next_p1 = p1;
                next_p2 = p2;
                next_p3 = p3;
                next_c1 = c1;
                next_c2 = c2;
                next_c3 = c3;
                if (next_t >= period) {
                    next_t = 0;
                    next_p1 = round(clamp(p1 + p1 * (r1 * 0.03 + d1 * 0.004) + (10 - p1) * 0.05, 1, 1000) * 100) / 100;
                    next_p2 = round(clamp(p2 + p2 * (r2 * 0.03 + d2 * 0.004) + (25 - p2) * 0.05, 1, 1000) * 100) / 100;
                    next_p3 = round(clamp(p3 + p3 * (r3 * 0.03 + d3 * 0.004) + (80 - p3) * 0.05, 1, 1000) * 100) / 100;
                    next_c1 = (next_p1 - p1) / p1 * 100;
                    next_c2 = (next_p2 - p2) / p2 * 100;
                    next_c3 = (next_p3 - p3) / p3 * 100;
                }
                """, "t", t, "period", period, "p1", p1, "p2", p2, "p3", p3, "c1", c1, "c2", c2, "c3", c3,
                "r1", r1, "r2", r2, "r3", r3,
                "d1", g.ref("demand_1", "value"), "d2", g.ref("demand_2", "value"), "d3", g.ref("demand_3", "value"));
        g.store("t", g.ref(market, "next_t"));
        for (String v : List.of("p1", "p2", "p3", "c1", "c2", "c3")) g.store(v, g.ref(market, "next_" + v));

        String board = g.custom("board_text", List.of("p1", "p2", "p3", "c1", "c2", "c3"), List.of("text"), """
                string a1 = '=';
                string a2 = '=';
                string a3 = '=';
                if (c1 > 0) { a1 = '+'; }
                if (c1 < 0) { a1 = '-'; }
                if (c2 > 0) { a2 = '+'; }
                if (c2 < 0) { a2 = '-'; }
                if (c3 > 0) { a3 = '+'; }
                if (c3 < 0) { a3 = '-'; }
                text = 'IRON    ' + fixed(p1, 2) + ' ' + a1 + '\\n' + 'GOLD    ' + fixed(p2, 2) + ' ' + a2 + '\\n' + 'DIAMOND ' + fixed(p3, 2) + ' ' + a3;
                """, "p1", p1, "p2", p2, "p3", p3, "c1", c1, "c2", c2, "c3", c3);
        g.node("display_board", "board", 0, 0);
        g.connect(g.ref(board, "text"), "board", "text");

        String chart = g.custom("chart", List.of("p1", "p2", "p3", "c1", "c2", "c3", "t", "period"), List.of("gizmos"), """
                double h1 = clamp(p1 / 10 * 40, 2, 70);
                double h2 = clamp(p2 / 25 * 40, 2, 70);
                double h3 = clamp(p3 / 80 * 40, 2, 70);
                string k1 = '#E05050';
                string k2 = '#E05050';
                string k3 = '#E05050';
                if (c1 >= 0) { k1 = '#50D070'; }
                if (c2 >= 0) { k2 = '#50D070'; }
                if (c3 >= 0) { k3 = '#50D070'; }
                string g = '[{"type":"2d","shape":"rect","x":50,"y":50,"w":100,"h":100,"color":"#C0101820","layer":-1}';
                g = g + ',{"type":"2d","shape":"rect","x":50,"y":48,"w":96,"h":1,"color":"#80FFFFFF"}';
                g = g + ',{"type":"2d","shape":"rect","x":20,"y":' + fixed(88 - h1 / 2, 1) + ',"w":18,"h":' + fixed(h1, 1) + ',"color":"' + k1 + '"}';
                g = g + ',{"type":"2d","shape":"rect","x":50,"y":' + fixed(88 - h2 / 2, 1) + ',"w":18,"h":' + fixed(h2, 1) + ',"color":"' + k2 + '"}';
                g = g + ',{"type":"2d","shape":"rect","x":80,"y":' + fixed(88 - h3 / 2, 1) + ',"w":18,"h":' + fixed(h3, 1) + ',"color":"' + k3 + '"}';
                g = g + ',{"type":"2d","shape":"text","x":20,"y":' + fixed(84 - h1, 1) + ',"text":"' + fixed(p1, 1) + '","color":"' + k1 + '","scale":0.45}';
                g = g + ',{"type":"2d","shape":"text","x":50,"y":' + fixed(84 - h2, 1) + ',"text":"' + fixed(p2, 1) + '","color":"' + k2 + '","scale":0.45}';
                g = g + ',{"type":"2d","shape":"text","x":80,"y":' + fixed(84 - h3, 1) + ',"text":"' + fixed(p3, 1) + '","color":"' + k3 + '","scale":0.45}';
                g = g + ',{"type":"2d","shape":"text","x":20,"y":93,"text":"IRON","color":"#FFFFFF","scale":0.4}';
                g = g + ',{"type":"2d","shape":"text","x":50,"y":93,"text":"GOLD","color":"#FFFFFF","scale":0.4}';
                g = g + ',{"type":"2d","shape":"text","x":80,"y":93,"text":"DIAMOND","color":"#FFFFFF","scale":0.4}';
                g = g + ',{"type":"2d","shape":"text","x":50,"y":6,"text":"MARKET","color":"#FFD060","scale":0.5}';
                g = g + ',{"type":"2d","shape":"rect","x":' + fixed(2 + t / period * 48, 1) + ',"y":98,"w":' + fixed(t / period * 96, 1) + ',"h":2,"color":"#FFD060"}]';
                gizmos = g;
                """, "p1", p1, "p2", p2, "p3", p3, "c1", c1, "c2", c2, "c3", c3, "t", t, "period", period);
        screen(g, "chart_screen", 0, g.ref(chart, "gizmos"));

        g.label("get_t", "Ticks since the last update")
                .label("period", "Ticks between price updates")
                .label("market", "Market: new prices")
                .label("board_text", "Price list text")
                .label("board", "Create Display Board")
                .label("chart", "Price chart")
                .label("chart_screen", "Screen 0")
                .label("demand_1", "Iron demand (emerald + iron)")
                .label("demand_2", "Gold demand (emerald + gold)")
                .label("demand_3", "Diamond demand (emerald + diamond)");
        return finish(g);
    }

    static GraphBuilder productionStats() {
        GraphBuilder g = new GraphBuilder();
        g.comment("about", "Production statistics: counts every item that passes a Create Smart Observer (or any redstone pulse) and shows the total, items per minute for the last five minutes and the best minute on Screen 0.", 0, 0);
        g.comment("hardware", "Put a Redstone Link tuned to observer + hopper next to the observer; a button on a link tuned to stone button + hopper resets the counters. The Memory Module keeps the numbers visible in the variables list.", 0, 0);
        g.linkIn("pulse", "minecraft:observer", "minecraft:hopper", 0, 0);
        g.linkIn("reset", "minecraft:stone_button", "minecraft:hopper", 0, 0);
        Ref period = g.param("period", 1200);
        Ref total = g.prev("total", 0);
        Ref window = g.prev("window", 0);
        Ref ticks = g.prev("ticks", 0);
        Ref wasOn = g.prev("was_on", 0);
        Ref record = g.prev("record", 0);
        Ref history = textVar(g, "history", "0,0,0,0,0");
        String counter = g.custom("counter",
                List.of("pulse", "reset", "was_on", "total", "window", "ticks", "record", "history", "period"),
                List.of("next_total", "next_window", "next_ticks", "next_was_on", "next_record", "next_history", "rate"), """
                next_was_on = 0;
                if (pulse > 0) { next_was_on = 1; }
                next_total = total;
                next_window = window;
                if (pulse > 0 && was_on < 0.5) {
                    next_total = total + 1;
                    next_window = window + 1;
                }
                next_ticks = ticks + 1;
                next_record = record;
                next_history = history;
                if (next_ticks >= period) {
                    next_ticks = 0;
                    next_history = str(next_window) + ',' + part(history, ',', 0) + ',' + part(history, ',', 1) + ',' + part(history, ',', 2) + ',' + part(history, ',', 3);
                    next_record = max(record, next_window);
                    next_window = 0;
                }
                if (reset > 0) {
                    next_total = 0;
                    next_window = 0;
                    next_ticks = 0;
                    next_record = 0;
                    next_history = '0,0,0,0,0';
                }
                rate = num(part(next_history, ',', 0));
                """, "pulse", g.ref("pulse", "value"), "reset", g.ref("reset", "value"), "was_on", wasOn, "total", total,
                "window", window, "ticks", ticks, "record", record, "history", history, "period", period);
        for (String v : List.of("total", "window", "ticks", "was_on", "record", "history")) g.store(v, g.ref(counter, "next_" + v));

        String stats = g.custom("stats", List.of("total", "window", "ticks", "period", "record", "history"), List.of("gizmos"), """
                double top = max(record, 1);
                double h1 = num(part(history, ',', 0)) / top * 26;
                double h2 = num(part(history, ',', 1)) / top * 26;
                double h3 = num(part(history, ',', 2)) / top * 26;
                double h4 = num(part(history, ',', 3)) / top * 26;
                double h5 = num(part(history, ',', 4)) / top * 26;
                string g = '[{"type":"2d","shape":"rect","x":50,"y":50,"w":100,"h":100,"color":"#C0182018","layer":-1}';
                g = g + ',{"type":"2d","shape":"text","x":50,"y":7,"text":"PRODUCTION","color":"#FFD060","scale":0.5}';
                g = g + ',{"type":"2d","shape":"text","x":50,"y":22,"text":"' + fixed(total, 0) + '","color":"#FFFFFF","scale":1.4}';
                g = g + ',{"type":"2d","shape":"text","x":50,"y":36,"text":"this minute ' + fixed(window, 0) + '   best ' + fixed(record, 0) + '/min","color":"#A0FFA0","scale":0.4}';
                g = g + ',{"type":"2d","shape":"rect","x":' + fixed(4 + ticks / period * 46, 1) + ',"y":43,"w":' + fixed(ticks / period * 92, 1) + ',"h":2,"color":"#60D0FF"}';
                g = g + ',{"type":"2d","shape":"rect","x":82,"y":' + fixed(88 - h1 / 2, 1) + ',"w":12,"h":' + fixed(max(h1, 1), 1) + ',"color":"#60FF80"}';
                g = g + ',{"type":"2d","shape":"rect","x":66,"y":' + fixed(88 - h2 / 2, 1) + ',"w":12,"h":' + fixed(max(h2, 1), 1) + ',"color":"#40C060"}';
                g = g + ',{"type":"2d","shape":"rect","x":50,"y":' + fixed(88 - h3 / 2, 1) + ',"w":12,"h":' + fixed(max(h3, 1), 1) + ',"color":"#40C060"}';
                g = g + ',{"type":"2d","shape":"rect","x":34,"y":' + fixed(88 - h4 / 2, 1) + ',"w":12,"h":' + fixed(max(h4, 1), 1) + ',"color":"#40C060"}';
                g = g + ',{"type":"2d","shape":"rect","x":18,"y":' + fixed(88 - h5 / 2, 1) + ',"w":12,"h":' + fixed(max(h5, 1), 1) + ',"color":"#40C060"}';
                g = g + ',{"type":"2d","shape":"text","x":50,"y":95,"text":"items per minute, newest right","color":"#C0C0C0","scale":0.35}]';
                gizmos = g;
                """, "total", total, "window", window, "ticks", ticks, "period", period, "record", record, "history", history);
        screen(g, "stats_screen", 0, g.ref(stats, "gizmos"));
        g.node("number_viewer", "rate_view", 0, 0);
        g.connect(g.ref(counter, "rate"), "rate_view", "value");

        g.label("pulse", "Item pulses (observer + hopper)")
                .label("reset", "Reset button (stone button + hopper)")
                .label("period", "Ticks in one minute")
                .label("counter", "Counts rising edges")
                .label("stats", "Statistics screen")
                .label("stats_screen", "Screen 0")
                .label("rate_view", "Items in the last minute");
        return finish(g);
    }

    static GraphBuilder radioGateReceiver() {
        GraphBuilder g = new GraphBuilder();
        g.comment("about", "Radio gate, receiver: opens the gate when it hears the password on its channel and keeps it open for 'hold ticks' after the last time it heard it (100 ticks = 5 seconds). Link an Antenna to this computer. The gate (door, piston, Create gantry...) takes power from the computer side chosen on the gate node.", 0, 0);
        Ref channel = g.param("channel", 7);
        Ref password = g.text("password", "OPEN");
        g.node("signal", "radio", 0, 0);
        g.connect(channel, "radio", "channel");
        Ref heard = g.ref("radio", "value");
        Ref match = g.wire("equal", "is_password", "result", "a", heard, "b", password);
        Ref hold = g.param("hold_ticks", 100);
        Ref left = g.prev("left", 0);
        String timer = g.custom("timer", List.of("heard", "left", "hold"), List.of("open", "next_left"), """
                next_left = left - 1;
                if (heard) { next_left = hold; }
                if (next_left < 0) { next_left = 0; }
                open = next_left > 0;
                """, "heard", match, "left", left, "hold", hold);
        g.store("left", g.ref(timer, "next_left"));
        Ref open = g.ref(timer, "open");
        g.redstoneOut("gate", "north", 0, 0);
        g.connect(open, "gate", "power");
        g.node("text_viewer", "last_message", 0, 0);
        g.connect(heard, "last_message", "value");
        g.node("bool_viewer", "gate_open", 0, 0);
        g.connect(open, "gate_open", "value");
        g.label("channel", "Radio channel 0..255")
                .label("password", "Password")
                .label("radio", "Antenna: what is on the channel")
                .label("is_password", "Heard the password?")
                .label("hold_ticks", "Keep open after the password (ticks)")
                .label("timer", "Hold the gate open")
                .label("gate", "Gate power (pick the side)")
                .label("last_message", "Last message")
                .label("gate_open", "Gate open");
        return finish(g);
    }

    static GraphBuilder radioGateSender() {
        GraphBuilder g = new GraphBuilder();
        g.comment("about", "Radio gate, sender: while the button on a Redstone Link tuned to stone button + ender pearl is held, this computer broadcasts the password on channel 7 through its Antenna. A Radio Transmitter block with the same channel and message does the same job without a computer.", 0, 0);
        g.linkIn("button", "minecraft:stone_button", "minecraft:ender_pearl", 0, 0);
        Ref pressed = on(g, "button");
        g.node("antenna_output", "transmit", 0, 0);
        g.feed("transmit", "channel", g.param("channel", 7), "message", g.text("password", "OPEN"), "event", pressed);
        g.label("button", "Button (stone button + ender pearl)")
                .label("channel", "Radio channel 0..255")
                .label("password", "Password")
                .label("transmit", "Antenna: broadcast while held");
        return finish(g);
    }

    static GraphBuilder radioJammer() {
        GraphBuilder g = new GraphBuilder();
        g.comment("about", "Radio jammer: while the lever on a Redstone Link tuned to lever + redstone is on, the Jammer linked to this computer silences channels 0 to 24 around it, so radio gates in range stop opening. Other Redstone Links in range stop too, except the ones linked to this computer. One jammer covers up to 25 channels; link more jammers for a wider band.", 0, 0);
        g.linkIn("switch", "minecraft:lever", "minecraft:redstone", 0, 0);
        Ref active = on(g, "switch");
        Ref start = g.param("first_channel", 0);
        Ref end = g.param("last_channel", 24);
        g.node("jammer", "jam", 0, 0);
        g.feed("jam", "start", start, "end", end, "event", active);
        String status = g.custom("status", List.of("on", "start", "end"), List.of("gizmos"), """
                string text = 'IDLE';
                string color = '#60FF80';
                if (on) {
                    text = 'JAMMING';
                    color = '#FF5050';
                }
                gizmos = '[{"type":"2d","shape":"rect","x":50,"y":50,"w":100,"h":100,"color":"#C0201010","layer":-1},'
                    + '{"type":"2d","shape":"circle","x":50,"y":42,"w":44,"h":44,"color":"' + color + '","outline":8},'
                    + '{"type":"2d","shape":"text","x":50,"y":42,"text":"' + text + '","color":"' + color + '","scale":0.6},'
                    + '{"type":"2d","shape":"text","x":50,"y":82,"text":"channels ' + fixed(start, 0) + ' - ' + fixed(end, 0) + '","color":"#FFFFFF","scale":0.45}]';
                """, "on", active, "start", start, "end", end);
        screen(g, "status_screen", 0, g.ref(status, "gizmos"));
        g.label("switch", "Lever (lever + redstone)")
                .label("jam", "Jammer: block the channels")
                .label("status", "Jammer status")
                .label("status_screen", "Screen 0");
        return finish(g);
    }

    static GraphBuilder greeter() {
        GraphBuilder g = new GraphBuilder();
        g.comment("about", "Greeter: the Smart Optical Sensor watches the doorway and tells this computer who stands there. Guests get the door and a spoken welcome from the Audio Module, everyone else hears that access is denied. Screen 0 shows the visitor.", 0, 0);
        g.comment("hardware", "Write guest names in 'guests', separated by commas. 'ignore' is the block the sensor sees when the doorway is empty (for example Stone Bricks); leave it empty if it sees nothing. The computer powers the door from its west side; pick another side on the door node.", 0, 0);
        ((DisplayLinkNode) g.node("display_link", "sensor", 0, 0)).setLinkIndex(0);
        Ref guests = g.text("guests", "Steve, Alex");
        Ref ignore = g.text("ignore", "");
        String check = g.custom("check", List.of("seen", "guests", "ignore"), List.of("who", "someone", "known", "door", "speech", "status"), """
                who = trim(part(seen, ';', 0));
                someone = len(who) > 0 && lower(who) != lower(trim(ignore));
                string list = ',' + lower(replace(guests, ' ', '')) + ',';
                known = someone && contains(list, ',' + lower(who) + ',');
                door = 0;
                if (known) { door = 15; }
                speech = '';
                status = 'WAITING';
                if (someone) {
                    speech = 'Access denied';
                    status = 'DENIED';
                }
                if (known) {
                    speech = 'Welcome home, ' + who;
                    status = 'WELCOME';
                }
                """, "seen", g.ref("sensor", "value"), "guests", guests, "ignore", ignore);
        g.redstoneOut("door", "west", 0, 0);
        g.connect(g.ref(check, "door"), "door", "power");
        Ref voice = g.wire("text_speak", "voice", "stream", "text", g.ref(check, "speech"), "volume", 1, "pitch", 1);
        g.node("audio_play", "speaker", 0, 0);
        g.feed("speaker", "event", g.ref(check, "someone"), "stream", voice, "loop", false);
        String card = g.custom("card", List.of("who", "status"), List.of("gizmos"), """
                string color = '#A0A0A0';
                if (status == 'WELCOME') { color = '#60FF80'; }
                if (status == 'DENIED') { color = '#FF5050'; }
                gizmos = '[{"type":"2d","shape":"rect","x":50,"y":50,"w":100,"h":100,"color":"#C0101010","layer":-1},'
                    + '{"type":"2d","shape":"rect","x":50,"y":76,"w":90,"h":16,"color":"' + color + '"},'
                    + '{"type":"2d","shape":"text","x":50,"y":76,"text":"' + status + '","color":"#000000","scale":0.7},'
                    + '{"type":"2d","shape":"text","x":50,"y":36,"text":"' + who + '","color":"#FFFFFF","scale":0.7}]';
                """, "who", g.ref(check, "who"), "status", g.ref(check, "status"));
        screen(g, "card_screen", 0, g.ref(card, "gizmos"));
        g.label("sensor", "Optical sensor (display link 0)")
                .label("guests", "Guest list")
                .label("ignore", "Name to ignore")
                .label("check", "Who is it, a guest?")
                .label("door", "Door power (pick the side)")
                .label("voice", "Speech")
                .label("speaker", "Audio Module, once per visitor")
                .label("card", "Visitor card")
                .label("card_screen", "Screen 0");
        return finish(g);
    }

    static GraphBuilder pilotHud() {
        GraphBuilder g = new GraphBuilder();
        g.comment("about", "Pilot HUD: draws altitude, speed, heading and the way home on the Pilot Helmet visor and says 'Pull up' in the headset when you fly fast below the floor height. Link the helmet by right-clicking this computer with it. Set home with the home x / y / z nodes.", 0, 0);
        g.node("helmet_pos", "pos", 0, 0);
        g.node("helmet_rotation", "look", 0, 0);
        Ref x = g.ref("pos", "x");
        Ref y = g.ref("pos", "y");
        Ref z = g.ref("pos", "z");
        Ref homeX = g.param("home_x", 0);
        Ref homeY = g.param("home_y", 64);
        Ref homeZ = g.param("home_z", 0);
        Ref floor = g.param("floor", 70);

        String speedometer = g.custom("speedometer", List.of("x", "y", "z", "px", "py", "pz", "ps"), List.of("speed"), """
                double raw = hypot(hypot(x - px, y - py), z - pz) * 20;
                speed = ps + (raw - ps) * 0.2;
                if (raw > 200) { speed = ps; }
                """, "x", x, "y", y, "z", z, "px", g.prev("px", 0), "py", g.prev("py", 0), "pz", g.prev("pz", 0), "ps", g.prev("ps", 0));
        Ref speed = g.ref(speedometer, "speed");
        g.store("px", x);
        g.store("py", y);
        g.store("pz", z);
        g.store("ps", speed);

        g.node("pos_to_rot", "to_home", 0, 0);
        g.feed("to_home", "x", x, "y", y, "z", z, "x_end", homeX, "y_end", homeY, "z_end", homeZ);
        Ref homeDistance = g.wire("distance", "home_distance", "distance", "x1", x, "y1", y, "z1", z, "x2", homeX, "y2", homeY, "z2", homeZ);
        Ref homeTurn = g.wire("degree_vector", "home_turn", "result", "a", g.ref("look", "yaw"), "b", g.ref("to_home", "yaw"));

        String hud = g.custom("hud", List.of("alt", "speed", "heading", "home", "turn", "floor"), List.of("gizmos", "low"), """
                low = alt < floor && speed > 3;
                double hx = 30 + sin(rad(turn)) * 12;
                double hy = 60 - cos(rad(turn)) * 12;
                string g = '[{"type":"2d","shape":"rect","x":72,"y":44,"w":128,"h":72,"color":"#A0081420","layer":-1}';
                g = g + ',{"type":"2d","shape":"text","x":30,"y":18,"text":"ALT","color":"#9FB8C8"}';
                g = g + ',{"type":"2d","shape":"text","x":72,"y":18,"text":"SPD","color":"#9FB8C8"}';
                g = g + ',{"type":"2d","shape":"text","x":114,"y":18,"text":"HDG","color":"#9FB8C8"}';
                g = g + ',{"type":"2d","shape":"text","x":30,"y":30,"text":"' + fixed(alt, 0) + '","color":"#80FFFF"}';
                g = g + ',{"type":"2d","shape":"text","x":72,"y":30,"text":"' + fixed(speed, 0) + '","color":"#80FFFF"}';
                g = g + ',{"type":"2d","shape":"text","x":114,"y":30,"text":"' + fixed((heading + 360) % 360, 0) + '","color":"#80FFFF"}';
                g = g + ',{"type":"2d","shape":"circle","x":30,"y":60,"w":32,"h":32,"color":"#80FFFF","outline":2}';
                g = g + ',{"type":"2d","shape":"line","x":30,"y":60,"x2":' + fixed(hx, 0) + ',"y2":' + fixed(hy, 0) + ',"color":"#FFD060"}';
                g = g + ',{"type":"2d","shape":"circle","x":' + fixed(hx, 0) + ',"y":' + fixed(hy, 0) + ',"w":4,"h":4,"color":"#FFD060"}';
                g = g + ',{"type":"2d","shape":"text","x":93,"y":54,"text":"HOME","color":"#9FB8C8"}';
                g = g + ',{"type":"2d","shape":"text","x":93,"y":66,"text":"' + fixed(home, 0) + ' m","color":"#FFD060"}';
                if (low) {
                    g = g + ',{"type":"2d","shape":"rect","x":72,"y":94,"w":128,"h":22,"color":"#C0701010"}';
                    g = g + ',{"type":"2d","shape":"text","x":72,"y":95,"text":"PULL UP","color":"#FFFFFF","scale":2}';
                }
                gizmos = g + ']';
                """, "alt", y, "speed", speed, "heading", g.ref("look", "yaw"), "home", homeDistance, "turn", homeTurn, "floor", floor);

        Ref ring = g.wire("gizmos_2d", "marker_ring", "gizmos", "shape", "circle:15", "w", 300, "h", 300, "color", "#FFD060");
        Ref label = g.wire("gizmos_2d", "marker_label", "gizmos", "shape", "text:8", "y", -220, "text", "HOME", "color", "#FFD060");
        Ref parts = g.wire("gizmos_combine", "marker_parts", "gizmos", "g1", ring, "g2", label);
        Ref marker = g.wire("gizmos_3d", "home_marker", "gizmos", "x", homeX, "y", homeY, "z", homeZ, "gizmos", parts);
        Ref all = g.wire("gizmos_combine", "visor_parts", "gizmos", "g1", g.ref(hud, "gizmos"), "g2", marker);
        g.node("helmet_screen", "visor", 0, 0);
        g.connect(all, "visor", "gizmos");

        Ref warning = g.wire("text_speak", "pull_up", "stream", "text", "Pull up", "volume", 1, "pitch", 1.2);
        g.node("helmet_audioset", "headset", 0, 0);
        g.feed("headset", "event", g.ref(hud, "low"), "stream", warning, "loop", true);

        g.label("pos", "Helmet position")
                .label("look", "Helmet look direction")
                .label("floor", "Warn below this height")
                .label("speedometer", "Speed in blocks per second")
                .label("to_home", "Compass bearing to home")
                .label("home_distance", "Distance to home")
                .label("home_turn", "Home is this far right")
                .label("hud", "HUD drawing")
                .label("home_marker", "HOME marker in the world")
                .label("visor", "Helmet visor")
                .label("headset", "Helmet headset, repeats while low");
        return finish(g);
    }

    static GraphBuilder stationAnnouncer() {
        GraphBuilder g = new GraphBuilder();
        g.comment("about", "Station announcer: a Create Display Link reads a train station (or any display source) and writes it into this computer. Every new text is read out once through the Audio Module, shown on a Create Display Board and counted.", 0, 0);
        g.comment("hardware", "Point the Display Link's target at this computer and its source at the station. Set the board position on the board node.", 0, 0);
        ((DisplayLinkNode) g.node("display_link", "station", 0, 0)).setLinkIndex(0);
        Ref last = textVar(g, "last_text", "");
        Ref count = g.prev("count", 0);
        String announce = g.custom("announce", List.of("text", "last", "count"), List.of("now", "has_text", "changed", "next_count", "speech", "board"), """
                now = trim(replace(text, '\\n', ' '));
                has_text = len(now) > 0;
                changed = has_text && now != last;
                next_count = count;
                if (changed) { next_count = count + 1; }
                speech = '';
                if (has_text) { speech = 'Attention please. ' + now; }
                board = 'STATION' + '\\n' + now + '\\n' + 'Announcements ' + fixed(next_count, 0);
                """, "text", g.ref("station", "value"), "last", last, "count", count);
        g.store("last_text", g.ref(announce, "now"));
        g.store("count", g.ref(announce, "next_count"));
        Ref voice = g.wire("text_speak", "voice", "stream", "text", g.ref(announce, "speech"), "volume", 1, "pitch", 1);
        g.node("audio_play", "speaker", 0, 0);
        g.feed("speaker", "event", g.ref(announce, "has_text"), "stream", voice, "loop", false);
        g.node("display_board", "board", 0, 0);
        g.connect(g.ref(announce, "board"), "board", "text");
        g.label("station", "Display Link text")
                .label("announce", "New announcement?")
                .label("voice", "Speech")
                .label("speaker", "Audio Module, once per text")
                .label("board", "Create Display Board");
        return finish(g);
    }

    static GraphBuilder searchlight() {
        GraphBuilder g = new GraphBuilder();
        g.comment("about", "Searchlight: Servo Motor 0 turns a lamp to wherever the pilot looks. Link the Pilot Helmet to this computer and set 'zero heading' to the compass heading the lamp points at angle 0 (0 north, 90 east). A lever on a Redstone Link tuned to lever + glowstone dust switches tracking on; switched off, the lamp turns back to angle 0. A Servo Motor turns counterclockwise (seen from above) for positive angles, so the motor angle is the zero heading minus the look heading.", 0, 0);
        g.node("helmet_rotation", "look", 0, 0);
        Ref zero = g.param("zero_heading", 0);
        g.linkIn("tracking", "minecraft:lever", "minecraft:glowstone_dust", 0, 0);
        String aim = g.custom("aim", List.of("on", "yaw", "zero"), List.of("angle"), """
                angle = 0;
                if (on) { angle = (zero - yaw + 720) % 360; }
                """, "on", on(g, "tracking"), "yaw", g.ref("look", "yaw"), "zero", zero);
        ((ServoAngleNode) g.node("servo_angle", "lamp_motor", 0, 0)).setServoIndex(0);
        g.connect(g.ref(aim, "angle"), "lamp_motor", "angle");
        g.node("number_viewer", "motor_angle", 0, 0);
        g.connect(g.ref("lamp_motor", "angle"), "motor_angle", "value");
        g.label("look", "Where the pilot looks")
                .label("zero_heading", "Lamp heading at angle 0")
                .label("aim", "Motor angle 0..360")
                .label("lamp_motor", "Servo Motor 0")
                .label("tracking", "Tracking lever (lever + glowstone)")
                .label("motor_angle", "Motor angle now");
        return finish(g);
    }
}
