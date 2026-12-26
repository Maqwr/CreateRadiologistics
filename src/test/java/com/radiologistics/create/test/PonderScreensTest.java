package com.radiologistics.create.test;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.radiologistics.create.ponder.PonderScheme;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PonderScreensTest {
    static final Path FRAMES = Path.of("src", "main", "resources", "assets", "radiologistics", "ponder", "screens.json");
    static final Path SCENES = Path.of("src", "main", "java", "com", "radiologistics", "create", "ponder");
    static final Pattern USE = Pattern.compile("\\.(?:screen|boardFrame)\\([^\"]*\"([a-z0-9_]+)\"\\)");

    static Map<String, String> build() throws Exception {
        Map<String, String> frames = new LinkedHashMap<>();
        ExampleSchemesTest.Run deck = new ExampleSchemesTest.Run("stabilizer")
                .stub("deck_gyro", "Pitch", 6, "Roll", -9, "Yaw", 0).stub("enable", "value", 0).ticks(1);
        frames.put("stabilizer_off", deck.text("horizon_screen", "gizmos"));
        deck.stub("enable", "value", 15).ticks(1);
        frames.put("stabilizer_tilted", deck.text("horizon_screen", "gizmos"));
        deck.stub("deck_gyro", "Pitch", 0.4, "Roll", -0.6, "Yaw", 0).ticks(1);
        frames.put("stabilizer_level", deck.text("horizon_screen", "gizmos"));

        ExampleSchemesTest.Run stock = new ExampleSchemesTest.Run("stock_exchange")
                .stub("noise_1", "result", 0).stub("noise_2", "result", 0).stub("noise_3", "result", 0)
                .stub("demand_1", "value", 15).stub("demand_2", "value", 4).stub("demand_3", "value", 0).ticks(101);
        frames.put("stock_chart_1", stock.text("chart_screen", "gizmos"));
        frames.put("stock_board_1", stock.text("board", "text"));
        stock.stub("demand_1", "value", 0).stub("demand_2", "value", 0).stub("demand_3", "value", 12).ticks(300);
        frames.put("stock_chart_2", stock.text("chart_screen", "gizmos"));
        frames.put("stock_board_2", stock.text("board", "text"));

        ExampleSchemesTest.Run stats = new ExampleSchemesTest.Run("production_stats").stub("period", "value", 40).stub("reset", "value", 0);
        int[] perBar = {6, 9, 12, 8, 14};
        for (int bar = 0; bar < perBar.length; bar++) {
            for (int tick = 0; tick < 40; tick++) {
                boolean on = tick % 2 == 1 && tick / 2 < perBar[bar];
                stats.stub("pulse", "value", on ? 15 : 0).ticks(1);
            }
        }
        for (int tick = 0; tick < 14; tick++) {
            stats.stub("pulse", "value", tick % 2 == 1 ? 15 : 0).ticks(1);
        }
        frames.put("production_stats", stats.text("stats_screen", "gizmos"));

        ExampleSchemesTest.Run jammer = new ExampleSchemesTest.Run("radio_jammer").stub("switch", "value", 0).ticks(1);
        frames.put("jammer_idle", jammer.text("status_screen", "gizmos"));
        jammer.stub("switch", "value", 15).ticks(1);
        frames.put("jammer_on", jammer.text("status_screen", "gizmos"));

        ExampleSchemesTest.Run greeter = new ExampleSchemesTest.Run("greeter").stub("sensor", "value", "Steve;10;64;5").ticks(1);
        frames.put("greeter_welcome", greeter.text("card_screen", "gizmos"));
        greeter.stub("sensor", "value", "Zombie;1;2;3").ticks(1);
        frames.put("greeter_denied", greeter.text("card_screen", "gizmos"));

        ExampleSchemesTest.Run station = new ExampleSchemesTest.Run("station_announcer").stub("station", "value", "Express to Mesa in 30s").ticks(1);
        frames.put("station_board_1", station.text("board", "text"));
        station.stub("station", "value", "Express to Mesa arriving").ticks(2);
        frames.put("station_board_2", station.text("board", "text"));
        return frames;
    }

    static String json(Map<String, String> frames) {
        JsonObject root = new JsonObject();
        frames.forEach(root::addProperty);
        return new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(root).replace("\n", "\r\n") + "\r\n";
    }

    @Test
    void shippedFramesComeFromTheRealSchemes() throws Exception {
        String built = json(build());
        String target = System.getProperty("radiologistics.writeExamples");
        if (target != null && !target.isBlank()) {
            Path file = Path.of(target).resolveSibling("ponder").resolve("screens.json");
            Files.writeString(file, built, StandardCharsets.UTF_8);
        }
        assertTrue(Files.exists(FRAMES), "run the tests with -PwriteExamples");
        assertEquals(JsonParser.parseString(built), JsonParser.parseString(Files.readString(FRAMES, StandardCharsets.UTF_8)),
                "screens.json is out of date, run the tests with -PwriteExamples");
    }

    @Test
    void framesShowWhatTheScenesTell() throws Exception {
        Map<String, String> frames = build();
        assertTrue(frames.get("stabilizer_tilted").contains("LEVELLING"));
        assertTrue(frames.get("jammer_on").contains("JAMMING"));
        assertTrue(frames.get("jammer_idle").contains("IDLE"));
        assertTrue(frames.get("greeter_welcome").contains("WELCOME"));
        assertTrue(frames.get("greeter_denied").contains("DENIED"));
        assertTrue(frames.get("station_board_1").startsWith("STATION"));
        assertTrue(frames.get("stock_board_1").startsWith("IRON"));
    }

    private static String visor(PonderScheme scheme) {
        scheme.tick();
        return scheme.text("visor", "gizmos");
    }

    @Test
    void theVisorShowsWhatThePlaneInTheSceneDoes() {
        PonderScheme hud = PonderScheme.load("pilot_hud");
        hud.number("home_x", 0);
        hud.number("home_z", -100);
        hud.set("look", "pitch", 0.0);
        hud.set("look", "yaw", 0.0);
        hud.set("pos", "x", 0.0);
        hud.set("pos", "y", 96.0);
        String visor = "";
        for (int tick = 0; tick < 60; tick++) {
            hud.set("pos", "z", tick * -0.75);
            visor = visor(hud);
        }
        assertTrue(visor.contains("\"text\":\"96\"") && visor.contains("\"text\":\"15\"") && visor.contains("\"text\":\"0\""), visor);
        assertTrue(visor.contains("\"x2\":30,\"y2\":48"), "home is ahead: " + visor);
        assertTrue(!visor.contains("PULL UP"), visor);
        for (int tick = 60; tick < 200; tick++) {
            hud.set("pos", "z", tick * -0.75);
            hud.set("pos", "y", 66.0);
            visor = visor(hud);
        }
        assertTrue(visor.contains("PULL UP"), visor);
        assertTrue(visor.contains("\"x2\":30,\"y2\":72"), "home is behind: " + visor);

        PonderScheme flight = PonderScheme.load("mouse_flight");
        for (String port : new String[]{"Pitch", "Roll", "Yaw"}) {
            flight.set("gyro", port, 0.0);
        }
        flight.set("look", "pitch", 20.0);
        flight.set("look", "yaw", 20.0);
        flight.set("engage", "value", 0.0);
        assertTrue(visor(flight).contains("MOUSE FLIGHT OFF"));
        flight.set("engage", "value", 15.0);
        String on = visor(flight);
        assertTrue(on.contains("MOUSE FLIGHT ON") && on.contains("CLIMB 20") && on.contains("BANK 24"), on);
    }

    @Test
    void theInstrumentsRunInTheScene() {
        PonderScheme speed = PonderScheme.load("speedometer");
        PonderScheme height = PonderScheme.load("altimeter");
        for (int tick = 0; tick < 80; tick++) {
            for (PonderScheme scheme : new PonderScheme[]{speed, height}) {
                scheme.set("position", "x", tick * -0.75);
                scheme.set("position", "y", 63.0);
                scheme.set("position", "z", 0.0);
                scheme.tick();
            }
        }
        assertTrue(speed.text("speed_screen", "gizmos").contains("\"text\":\"15.0\""), speed.text("speed_screen", "gizmos"));
        assertTrue(height.text("height_screen", "gizmos").contains("\"text\":\"63\""), height.text("height_screen", "gizmos"));
        PonderScheme compass = PonderScheme.load("compass");
        compass.set("gyro", "Yaw", -90.0);
        compass.tick();
        assertTrue(compass.text("compass_screen", "gizmos").contains("\"text\":\"270\""));
        PonderScheme horizon = PonderScheme.load("artificial_horizon");
        horizon.set("gyro", "Pitch", 4.0);
        horizon.set("gyro", "Roll", -7.0);
        horizon.tick();
        assertTrue(horizon.text("horizon_screen", "gizmos").contains("ROLL -7"));
    }

    @Test
    void everyFrameAScenePicksExists() throws Exception {
        Map<String, String> frames = build();
        int used = 0;
        try (var files = Files.list(SCENES)) {
            for (Path file : files.toList()) {
                Matcher m = USE.matcher(Files.readString(file, StandardCharsets.UTF_8));
                while (m.find()) {
                    used++;
                    assertTrue(frames.containsKey(m.group(1)), file.getFileName() + " shows a missing frame " + m.group(1));
                }
            }
        }
        assertTrue(used > 0, "no scene shows a screen frame");
    }
}
