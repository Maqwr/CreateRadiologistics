package com.radiologistics.create.test;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.radiologistics.create.block.MainComputerBlockEntity;
import com.radiologistics.create.devtest.ExampleSchemes;
import com.radiologistics.create.node.AlgoNode;
import com.radiologistics.create.node.EvaluationContext;
import com.radiologistics.create.node.NodeGraph;
import com.radiologistics.create.node.SchemeExamples;
import com.radiologistics.create.node.nodes.CustomNode;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ExampleSchemesTest {
    static final Path SCHEMES = Path.of("src", "main", "resources", "assets", "radiologistics", "schemes");
    static final Path LANG = Path.of("src", "main", "resources", "assets", "radiologistics", "lang");

    @BeforeAll
    static void writeWhenAsked() throws Exception {
        String target = System.getProperty("radiologistics.writeExamples");
        if (target != null && !target.isBlank()) ExampleSchemes.writeAll(Path.of(target));
    }

    static CompoundTag read(String scheme) throws Exception {
        return TagParser.parseTag(Files.readString(SCHEMES.resolve(scheme + ".snbt"), StandardCharsets.UTF_8));
    }

    static final class Run {
        final NodeGraph graph = new NodeGraph();
        final AtomicLong time = new AtomicLong(1000);
        final EvaluationContext context;
        final String suffix;

        Run(String scheme) throws Exception {
            graph.mergeNBT(read(scheme));
            String any = graph.getNodes().keySet().iterator().next();
            suffix = any.substring(any.lastIndexOf('_'));
            Level level = mock(Level.class);
            when(level.isClientSide()).thenReturn(false);
            when(level.getGameTime()).thenAnswer(invocation -> time.get());
            MainComputerBlockEntity computer = mock(MainComputerBlockEntity.class);
            when(computer.getBlockPos()).thenReturn(BlockPos.ZERO);
            when(computer.getGraph()).thenReturn(graph);
            context = new EvaluationContext(level, BlockPos.ZERO, computer, graph);
        }

        String id(String name) {
            String id = name + suffix;
            assertTrue(graph.getNodes().containsKey(id), "no node " + name);
            return id;
        }

        Run stub(String name, Object... outputs) {
            String id = id(name);
            AlgoNode old = graph.getNodes().get(id);
            Map<String, Object> values = new LinkedHashMap<>();
            for (int i = 0; i + 1 < outputs.length; i += 2) values.put((String) outputs[i], outputs[i + 1]);
            StringBuilder script = new StringBuilder();
            for (Map.Entry<String, Object> e : values.entrySet()) {
                Object v = e.getValue();
                String literal = v instanceof String s ? "'" + s + "'" : String.valueOf(v);
                script.append(e.getKey()).append(" = ").append(literal).append(";\n");
            }
            CustomNode stub = new CustomNode(id, old.getX(), old.getY());
            stub.setSchema(new ArrayList<>(old.getInputPorts()), new ArrayList<>(values.keySet()), script.toString());
            graph.getNodes().put(id, stub);
            return this;
        }

        Run ticks(int count) {
            for (int i = 0; i < count; i++) {
                time.incrementAndGet();
                graph.evaluate(context);
            }
            return this;
        }

        Object input(String node, String port) {
            return graph.evaluateInput(id(node), port, context);
        }

        double number(String node, String port) {
            return num(input(node, port));
        }

        String text(String node, String port) {
            return String.valueOf(input(node, port));
        }

        double variable(String name) {
            return num(graph.getVariables().get(name));
        }

        Run variable(String name, Object value) {
            graph.getVariables().put(name, value);
            return this;
        }
    }

    static double num(Object value) {
        if (value instanceof Number n) return n.doubleValue();
        if (value instanceof Boolean b) return b ? 1 : 0;
        String s = String.valueOf(value).trim();
        if (s.equalsIgnoreCase("true")) return 1;
        if (s.isEmpty() || s.equalsIgnoreCase("false")) return 0;
        return Double.parseDouble(s);
    }

    static boolean truthy(Object value) {
        return num(value) != 0;
    }

    static JsonArray gizmos(Object value) {
        JsonElement element = JsonParser.parseString(String.valueOf(value));
        assertTrue(element.isJsonArray(), "gizmos are not a JSON array: " + value);
        for (JsonElement item : element.getAsJsonArray()) assertTrue(item.isJsonObject());
        return element.getAsJsonArray();
    }

    static String lang(String code) throws Exception {
        return Files.readString(LANG.resolve(code + ".json"), StandardCharsets.UTF_8);
    }

    @Test
    void everyExampleSchemeIsShippedWithATitle() throws Exception {
        for (String code : List.of("en_us", "uk_ua", "ru_ru")) {
            String lang = lang(code);
            for (String scheme : SchemeExamples.schemes()) {
                assertTrue(Files.isRegularFile(SCHEMES.resolve(scheme + ".snbt")), scheme);
                assertTrue(lang.contains("\"" + SchemeExamples.titleKey(scheme) + "\""), code + " misses the title of " + scheme);
            }
        }
        assertTrue(SchemeExamples.schemes().containsAll(ExampleSchemes.GENERATED.keySet()));
    }

    @Test
    void generatedSchemesMatchTheShippedFiles() throws Exception {
        for (String id : ExampleSchemes.GENERATED.keySet()) {
            assertEquals(ExampleSchemes.build(id), read(id), id + " is out of date, run the tests with -PwriteExamples");
        }
    }

    @Test
    void importMenuOffersEveryExample() throws Exception {
        String editor = Files.readString(Path.of("src", "main", "java", "com", "radiologistics", "create", "gui", "NodeEditorScreen.java"));
        assertTrue(editor.contains("SchemeExamples.schemes()"), "the import list is filled from SchemeExamples");
        assertTrue(editor.contains("SchemeExamples.resourcePath(scheme)"), "examples load from the mod resources");
        assertTrue(editor.split("schemeListArea\\(\\)", -1).length - 1 >= 4, "drawing, clicks, dragging and the method itself share one list area");
        assertFalse(editor.contains("y + 172"), "dialog buttons are clicked where they are drawn");
    }

    @Test
    void everyExampleModuleIsAnItem() throws Exception {
        String items = Files.readString(Path.of("src", "main", "java", "com", "radiologistics", "create", "registry", "ModItems.java"));
        for (SchemeExamples.Example example : SchemeExamples.ALL) {
            assertFalse(example.modules().isEmpty(), example.id());
            for (String module : example.modules()) {
                assertTrue(items.contains("ITEMS.register(\"" + module + "\""), module);
            }
        }
    }

    @Test
    void everyExampleListsTheModulesItsSchemesUse() throws Exception {
        Map<String, String> needs = new LinkedHashMap<>();
        for (String type : List.of("gyroscope", "gyroscope_target", "gyroscope_position")) needs.put(type, "gyroscope_sensor");
        for (String type : List.of("servo_angle", "servo_rotation", "servo_control")) needs.put(type, "servo_motor");
        for (String type : List.of("link_input", "link_output")) needs.put(type, "redstone_link_module");
        for (String type : List.of("helmet_screen", "helmet_rotation", "helmet_pos", "helmet_audioset", "helmet_audio")) needs.put(type, "pilot_helmet");
        for (String type : List.of("antenna_output", "signal")) needs.put(type, "antenna");
        needs.put("servo_bearing", "servo_bearing");
        needs.put("screen", "transparent_screen");
        needs.put("jammer", "jammer");
        needs.put("audio_play", "audio_module");
        for (SchemeExamples.Example example : SchemeExamples.ALL) {
            java.util.Set<String> types = new java.util.HashSet<>();
            for (String scheme : example.schemes()) {
                NodeGraph graph = new NodeGraph();
                graph.mergeNBT(read(scheme));
                for (AlgoNode node : graph.getNodes().values()) types.add(node.getType());
            }
            java.util.Set<String> used = new java.util.HashSet<>();
            for (String type : types) {
                if (needs.containsKey(type)) used.add(needs.get(type));
            }
            if (types.contains("set_variable")) used.add("memory_module");
            if (types.contains("signal")) used.add("radio_transmitter");
            if (types.contains("display_link")) used.add("smart_optical_sensor");
            for (String type : types) {
                if (needs.containsKey(type)) {
                    assertTrue(example.modules().contains(needs.get(type)), example.id() + " uses " + type + " but does not list " + needs.get(type));
                }
            }
            for (String module : example.modules()) {
                assertTrue(used.contains(module), example.id() + " lists " + module + " but none of its nodes needs it");
            }
        }
    }

    @Test
    void everySchemeLinksRealPorts() throws Exception {
        for (String scheme : SchemeExamples.schemes()) {
            NodeGraph graph = new NodeGraph();
            graph.mergeNBT(read(scheme));
            assertFalse(graph.getNodes().isEmpty(), scheme);
            for (NodeGraph.NodeLink link : graph.getLinks()) {
                AlgoNode from = graph.getNodes().get(link.fromNode());
                AlgoNode to = graph.getNodes().get(link.toNode());
                assertTrue(from != null && to != null, scheme + " links a missing node: " + link);
                assertTrue(hasPort(from.getOutputPorts(), link.fromPort()), scheme + ": " + from.getType() + " has no output " + link.fromPort());
                assertTrue(hasPort(to.getInputPorts(), link.toPort()), scheme + ": " + to.getType() + " has no input " + link.toPort());
            }
            for (AlgoNode node : graph.getNodes().values()) {
                for (String port : node.getDefaultPortValues().keySet()) {
                    assertTrue(hasPort(node.getInputPorts(), port), scheme + ": " + node.getType() + " has no input " + port);
                }
            }
        }
    }

    static boolean hasPort(List<String> ports, String port) {
        for (String p : ports) if (p.equalsIgnoreCase(port)) return true;
        return false;
    }

    @Test
    void everySchemeRunsWithNothingLinked() throws Exception {
        for (String scheme : SchemeExamples.schemes()) {
            new Run(scheme).ticks(3);
        }
    }

    static String shown(Run run, String screen) {
        return gizmos(run.input(screen, "gizmos")).toString();
    }

    @Test
    void speedometerShowsBlocksPerSecond() throws Exception {
        Run run = new Run("speedometer").stub("position", "x", 1000, "y", 80, "z", -2000).ticks(1);
        assertEquals(0, run.variable("speed_now"), 1e-9, "the first position is not a jump");
        assertTrue(shown(run, "speed_screen").contains("\"text\":\"0.0\""));
        assertTrue(shown(run, "speed_screen").contains("\"rot\":-120.0"), "the needle rests at the start of the scale");
        for (int tick = 1; tick <= 60; tick++) {
            run.stub("position", "x", 1000 + tick * 0.6, "y", 80, "z", -2000 - tick * 0.8).ticks(1);
        }
        assertEquals(20, run.variable("speed_now"), 0.01, "one block per tick is 20 blocks per second");
        String dial = shown(run, "speed_screen");
        assertTrue(dial.contains("\"text\":\"20.0\"") && dial.contains("\"x\":50.00,\"y\":37.00,\"w\":2,\"h\":26") && dial.contains("\"text\":\"40\""), dial);
        run.stub("max_speed", "value", 10).ticks(1);
        assertTrue(shown(run, "speed_screen").contains("\"rot\":120.0"), "past the end of the scale the needle stops");
        double before = run.variable("speed_now");
        run.stub("position", "x", 9000, "y", 80, "z", 0).ticks(1);
        assertEquals(before, run.variable("speed_now"), 1e-9, "a teleport is not a speed");
    }

    @Test
    void altimeterShowsHeightAndClimb() throws Exception {
        Run run = new Run("altimeter").stub("position", "x", 0, "y", 120, "z", 0).ticks(60);
        assertTrue(shown(run, "height_screen").contains("\"text\":\"120\""));
        for (int tick = 1; tick <= 60; tick++) run.stub("position", "x", 0, "y", 120 + tick * 0.25, "z", 0).ticks(1);
        String up = shown(run, "height_screen");
        assertTrue(up.contains("\"text\":\"135\"") && up.contains("\"text\":\"+5.0\"") && up.contains("\"y\":40.0,\"w\":8,\"h\":20.0"), up);
        for (int tick = 1; tick <= 60; tick++) run.stub("position", "x", 0, "y", 135 - tick * 0.25, "z", 0).ticks(1);
        String down = shown(run, "height_screen");
        assertTrue(down.contains("\"text\":\"-5.0\"") && down.contains("\"y\":60.0,\"w\":8,\"h\":20.0"), down);
    }

    @Test
    void compassTurnsTheRoseUnderTheNeedle() throws Exception {
        Object[][] cases = {{0, "0", "N"}, {90, "90", "E"}, {180, "180", "S"}, {-90, "270", "W"}, {-45, "315", "NW"}, {22, "22", "N"}, {23, "23", "NE"}, {-0.3, "0", "N"}};
        for (Object[] c : cases) {
            String rose = shown(new Run("compass").stub("gyro", "Pitch", 0, "Roll", 0, "Yaw", c[0]).ticks(1), "compass_screen");
            assertTrue(rose.contains("\"text\":\"" + c[1] + "\",\"color\":\"#80FFFF\""), c[0] + ": " + rose);
            assertTrue(rose.contains("\"text\":\"" + c[2] + "\",\"color\":\"#9FB8C8\""), c[0] + ": " + rose);
        }
        String east = shown(new Run("compass").stub("gyro", "Pitch", 0, "Roll", 0, "Yaw", 90).ticks(1), "compass_screen");
        assertTrue(east.contains("\"x\":50.0,\"y\":22.0,\"text\":\"E\"") && east.contains("\"x\":18.0,\"y\":54.0,\"text\":\"N\""), "facing east, E is on top and N on the left: " + east);
    }

    @Test
    void artificialHorizonMovesAgainstTheCraft() throws Exception {
        String line = "\"w\":70,\"h\":2,\"rot\":";
        String up = shown(new Run("artificial_horizon").stub("gyro", "Pitch", 20, "Roll", 0, "Yaw", 0).ticks(1), "horizon_screen");
        assertTrue(up.contains("\"x\":50.0,\"y\":70.0," + line), "nose up, the horizon drops: " + up);
        String right = shown(new Run("artificial_horizon").stub("gyro", "Pitch", 0, "Roll", 30, "Yaw", 0).ticks(1), "horizon_screen");
        assertTrue(right.contains(line + "-30.0") && right.contains("ROLL 30"), "right wing down, the horizon turns left: " + right);
        String over = shown(new Run("artificial_horizon").stub("gyro", "Pitch", 170, "Roll", 0, "Yaw", 0).ticks(1), "horizon_screen");
        assertTrue(over.contains("\"x\":50.0,\"y\":40.0," + line + "-180.0"), "upside down in a loop: " + over);
    }

    @Test
    void mouseFlightFliesWhereThePilotLooks() throws Exception {
        Run run = new Run("mouse_flight")
                .stub("gyro", "Pitch", 0, "Roll", 0, "Yaw", 0)
                .stub("look", "pitch", 20, "yaw", 30)
                .stub("engage", "value", 15)
                .ticks(1);
        assertTrue(run.number("elevator_left", "angle") > 0, "look up, the elevators pull up");
        assertEquals(-run.number("elevator_left", "angle"), run.number("elevator_right", "angle"), 1e-9, "the elevator bearings face each other, so they take opposite angles");
        assertTrue(run.number("aileron_left", "angle") < 0, "look right, the plane banks right");
        assertEquals(run.number("aileron_left", "angle"), run.number("aileron_right", "angle"), 1e-9, "mirrored bearings take the same angle");
        assertTrue(run.number("rudder", "angle") > 0);
        assertTrue(gizmos(run.input("visor", "gizmos")).toString().contains("MOUSE FLIGHT ON"));

        run.stub("look", "pitch", -10, "yaw", -30).ticks(1);
        assertTrue(run.number("elevator_left", "angle") < 0);
        assertTrue(run.number("aileron_left", "angle") > 0);

        run.stub("gyro", "Pitch", 0, "Roll", 0, "Yaw", 170).stub("look", "pitch", 0, "yaw", -170).ticks(1);
        assertTrue(run.number("bank_target", "target") > 0);
        assertTrue(run.number("aileron_left", "angle") < 0, "across south the shortest turn is still to the right");

        run.stub("engage", "value", 0).ticks(1);
        for (String surface : List.of("elevator_left", "elevator_right", "aileron_left", "aileron_right", "rudder")) {
            assertEquals(0, run.number(surface, "angle"), 1e-9, surface);
        }
        assertTrue(gizmos(run.input("visor", "gizmos")).toString().contains("MOUSE FLIGHT OFF"));
    }

    @Test
    void stabilizerTurnsTheDeckAgainstTheTilt() throws Exception {
        Run run = new Run("stabilizer")
                .stub("deck_gyro", "Pitch", 10, "Roll", -5, "Yaw", 0)
                .stub("enable", "value", 15)
                .ticks(1);
        assertEquals(-2, run.number("pitch_bearing", "angle"), 1e-9);
        assertEquals(1, run.number("roll_bearing", "angle"), 1e-9);
        run.ticks(1);
        assertEquals(-4, run.number("pitch_bearing", "angle"), 1e-9);
        run.ticks(100);
        assertEquals(-45, run.number("pitch_bearing", "angle"), 1e-9);
        assertEquals(45, run.variable("roll_cmd"), 1e-9);
        assertTrue(gizmos(run.input("horizon_screen", "gizmos")).toString().contains("LEVELLING"));

        run.stub("enable", "value", 0).ticks(1);
        assertEquals(0, run.number("pitch_bearing", "angle"), 1e-9);
        assertEquals(0, run.variable("pitch_cmd"), 1e-9);
    }

    @Test
    void stockPricesMoveOncePerPeriodWithDemand() throws Exception {
        Run run = new Run("stock_exchange")
                .stub("noise_1", "result", 0).stub("noise_2", "result", 0).stub("noise_3", "result", 0)
                .stub("demand_1", "value", 15).stub("demand_2", "value", 0).stub("demand_3", "value", 0)
                .ticks(99);
        assertEquals(10, run.variable("p1"), 1e-9);
        run.ticks(1);
        assertEquals(10.6, run.variable("p1"), 1e-9);
        assertEquals(25, run.variable("p2"), 1e-9);
        assertEquals(80, run.variable("p3"), 1e-9);
        assertEquals(6, run.variable("c1"), 1e-9);
        assertEquals(0, run.variable("t"), 1e-9);
        run.ticks(1);
        assertEquals("IRON    10.60 +\nGOLD    25.00 =\nDIAMOND 80.00 =", run.text("board", "text"));
        JsonArray chart = gizmos(run.input("chart_screen", "gizmos"));
        assertEquals(13, chart.size());
        assertTrue(chart.toString().contains("10.6"));

        run.variable("p1", 20.0).stub("demand_1", "value", 0).ticks(100);
        assertEquals(19.5, run.variable("p1"), 1e-9, "prices drift back to the base price");
        assertTrue(run.text("board", "text").startsWith("IRON    19.50 -"));
    }

    @Test
    void productionStatsCountItemsPerMinute() throws Exception {
        Run run = new Run("production_stats").stub("period", "value", 20).stub("reset", "value", 0);
        for (int tick = 1; tick <= 20; tick++) {
            run.stub("pulse", "value", tick % 2 == 1 ? 15 : 0).ticks(1);
        }
        assertEquals(10, run.variable("total"), 1e-9);
        assertEquals(0, run.variable("window"), 1e-9);
        assertEquals(10, run.variable("record"), 1e-9);
        assertEquals("10,0,0,0,0", String.valueOf(run.graph.getVariables().get("history")));
        assertEquals(10, run.number("rate_view", "value"), 1e-9);

        run.stub("pulse", "value", 15).ticks(5);
        assertEquals(11, run.variable("total"), 1e-9, "a held signal counts once");
        JsonArray screen = gizmos(run.input("stats_screen", "gizmos"));
        assertTrue(screen.toString().contains("\"11\""));

        run.stub("reset", "value", 15).ticks(1);
        assertEquals(0, run.variable("total"), 1e-9);
        assertEquals(0, run.variable("record"), 1e-9);
        assertEquals("0,0,0,0,0", String.valueOf(run.graph.getVariables().get("history")));
    }

    @Test
    void radioGateOpensOnlyForThePassword() throws Exception {
        Run receiver = new Run("radio_gate_receiver").stub("radio", "value", "OPEN").ticks(1);
        assertEquals(7, receiver.number("radio", "channel"), 1e-9);
        assertTrue(truthy(receiver.input("gate", "power")));
        receiver.stub("radio", "value", "HELLO").ticks(1);
        assertTrue(truthy(receiver.input("gate", "power")), "the gate stays open for a while after the password");
        assertEquals("HELLO", receiver.text("last_message", "value"));
        receiver.ticks(100);
        assertFalse(truthy(receiver.input("gate", "power")), "the gate closes 100 ticks after the last password");

        Run stranger = new Run("radio_gate_receiver").stub("radio", "value", "HELLO").ticks(5);
        assertFalse(truthy(stranger.input("gate", "power")), "a wrong password never opens the gate");

        Run sender = new Run("radio_gate_sender").stub("button", "value", 15).ticks(1);
        assertTrue(truthy(sender.input("transmit", "event")));
        assertEquals("OPEN", sender.text("transmit", "message"));
        assertEquals(7, sender.number("transmit", "channel"), 1e-9);
        sender.stub("button", "value", 0).ticks(1);
        assertFalse(truthy(sender.input("transmit", "event")));
    }

    @Test
    void jammerFollowsTheLever() throws Exception {
        Run run = new Run("radio_jammer").stub("switch", "value", 15).ticks(1);
        assertTrue(truthy(run.input("jam", "event")));
        assertEquals(0, run.number("jam", "start"), 1e-9);
        assertEquals(24, run.number("jam", "end"), 1e-9);
        assertTrue(gizmos(run.input("status_screen", "gizmos")).toString().contains("JAMMING"));
        run.stub("switch", "value", 0).ticks(1);
        assertFalse(truthy(run.input("jam", "event")));
        assertTrue(gizmos(run.input("status_screen", "gizmos")).toString().contains("IDLE"));
    }

    @Test
    void greeterLetsGuestsIn() throws Exception {
        Run run = new Run("greeter").stub("sensor", "value", "Steve;10;64;5").ticks(1);
        assertEquals(15, run.number("door", "power"), 1e-9);
        assertEquals("Welcome home, Steve", run.text("voice", "text"));
        assertTrue(truthy(run.input("speaker", "event")));
        assertFalse(truthy(run.input("speaker", "loop")), "the greeting is said once");
        assertTrue(gizmos(run.input("card_screen", "gizmos")).toString().contains("WELCOME"));

        run.stub("sensor", "value", "alex;1;2;3").ticks(1);
        assertEquals(15, run.number("door", "power"), 1e-9, "names on the list match whatever the case and spaces");

        run.stub("sensor", "value", "Zombie;1;2;3").ticks(1);
        assertEquals(0, run.number("door", "power"), 1e-9);
        assertEquals("Access denied", run.text("voice", "text"));
        assertTrue(gizmos(run.input("card_screen", "gizmos")).toString().contains("DENIED"));

        run.stub("sensor", "value", "").ticks(1);
        assertFalse(truthy(run.input("speaker", "event")));

        run.stub("ignore", "value", "Stone Bricks").stub("sensor", "value", "Stone Bricks;4;64;4").ticks(1);
        assertFalse(truthy(run.input("speaker", "event")), "the empty doorway is nobody");
    }

    @Test
    void pilotHudShowsTheWayHomeAndWarnsLow() throws Exception {
        Run run = new Run("pilot_hud").stub("look", "pitch", 0, "yaw", 0).stub("home_x", "value", 100);
        for (int tick = 0; tick < 15; tick++) {
            run.stub("pos", "x", 0, "y", 60, "z", tick - 14).ticks(1);
        }
        assertTrue(run.variable("ps") > 15, "about 20 blocks per second");
        assertEquals(90, run.number("hud", "turn"), 1e-6, "home is to the east, on the right");
        assertTrue(truthy(run.input("headset", "event")));
        JsonArray visor = gizmos(run.input("visor", "gizmos"));
        assertTrue(visor.toString().contains("PULL UP"));
        assertTrue(visor.toString().contains("\"type\":\"3d\""));

        run.stub("pos", "x", 0, "y", 120, "z", 1).ticks(1);
        assertFalse(truthy(run.input("headset", "event")));
        assertFalse(gizmos(run.input("visor", "gizmos")).toString().contains("PULL UP"));
    }

    @Test
    void stationAnnouncerReadsEachTextOnce() throws Exception {
        Run run = new Run("station_announcer").stub("station", "value", "Train to Mesa in 30s").ticks(1);
        assertEquals("Attention please. Train to Mesa in 30s", run.text("voice", "text"));
        assertTrue(truthy(run.input("speaker", "event")));
        assertFalse(truthy(run.input("speaker", "loop")));
        assertEquals("STATION\nTrain to Mesa in 30s\nAnnouncements 1", run.text("board", "text"));
        run.ticks(20);
        assertEquals(1, run.variable("count"), 1e-9);
        run.stub("station", "value", "Train to Mesa departed").ticks(1);
        assertEquals(2, run.variable("count"), 1e-9);
        run.stub("station", "value", "").ticks(1);
        assertFalse(truthy(run.input("speaker", "event")));
    }

    @Test
    void searchlightFollowsTheLook() throws Exception {
        Run run = new Run("searchlight").stub("look", "pitch", 0, "yaw", -90).stub("tracking", "value", 15).ticks(1);
        assertEquals(90, run.number("lamp_motor", "angle"), 1e-9, "looking west turns the motor a quarter turn counterclockwise");
        run.stub("zero_heading", "value", 90).stub("look", "pitch", 0, "yaw", 45).ticks(1);
        assertEquals(45, run.number("lamp_motor", "angle"), 1e-9);
        run.stub("look", "pitch", 0, "yaw", 180).ticks(1);
        assertEquals(270, run.number("lamp_motor", "angle"), 1e-9);
        run.stub("tracking", "value", 0).ticks(1);
        assertEquals(0, run.number("lamp_motor", "angle"), 1e-9, "tracking off turns the lamp back to angle 0");
    }

    @Test
    void eventInputsTakeRedstoneStrength() {
        Level level = mock(Level.class);
        when(level.isClientSide()).thenReturn(false);
        MainComputerBlockEntity computer = mock(MainComputerBlockEntity.class);
        when(computer.getJammers()).thenReturn(List.of(BlockPos.ZERO));
        EvaluationContext context = new EvaluationContext(level, BlockPos.ZERO, computer, new NodeGraph());
        AlgoNode jammer = AlgoNode.createNode("jammer", "j", 0, 0);
        jammer.evaluate("", Map.of("start", 0L, "end", 24L, "event", 0L), context);
        org.mockito.Mockito.verify(computer, org.mockito.Mockito.never()).addActiveJammedRange(org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.anyInt());
        jammer.evaluate("", Map.of("start", 0L, "end", 24L, "event", 15L), context);
        jammer.evaluate("", Map.of("start", 0L, "end", 24L, "event", 1.0), context);
        org.mockito.Mockito.verify(computer, org.mockito.Mockito.times(2)).addActiveJammedRange(0, 24);
    }

    @Test
    void scriptTextFunctions() throws Exception {
        CustomNode node = new CustomNode("f", 0, 0);
        node.setSchema(new ArrayList<>(List.of("a")), new ArrayList<>(List.of("c", "p", "f", "r", "n")), """
                c = contains('Hello World', 'WORLD');
                p = part('x;y;z', ';', 2);
                f = fixed(3.14159, 2);
                r = replace('a, b, c', ' ', '');
                n = part('x;y', ';', 5);
                """);
        Map<String, Object> none = Map.of();
        assertTrue(truthy(node.evaluate("c", none, null)));
        assertEquals("z", node.evaluate("p", none, null));
        assertEquals("3.14", String.valueOf(node.evaluate("f", none, null)).toLowerCase(Locale.ROOT));
        assertEquals("a,b,c", node.evaluate("r", none, null));
        assertEquals("", node.evaluate("n", none, null));
    }
}
