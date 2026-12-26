package com.radiologistics.create.node;

import java.util.ArrayList;
import java.util.List;

public final class SchemeExamples {
    public record Example(String id, List<String> schemes, List<String> modules) {
        public String ponderScene() {
            return "example_" + id;
        }
    }

    public static final List<Example> ALL = List.of(
            new Example("instruments", List.of("speedometer", "altimeter", "compass", "artificial_horizon"), List.of("gyroscope_sensor", "transparent_screen")),
            new Example("mouse_flight", List.of("mouse_flight"), List.of("pilot_helmet", "gyroscope_sensor", "servo_bearing", "redstone_link_module")),
            new Example("waypoint_autopilot", List.of("waypoint_autopilot"), List.of("gyroscope_sensor", "servo_bearing")),
            new Example("stabilizer", List.of("stabilizer"), List.of("gyroscope_sensor", "servo_bearing", "redstone_link_module", "transparent_screen")),
            new Example("stock_exchange", List.of("stock_exchange"), List.of("memory_module", "redstone_link_module", "transparent_screen")),
            new Example("production_stats", List.of("production_stats"), List.of("memory_module", "redstone_link_module", "transparent_screen")),
            new Example("radio_gate", List.of("radio_gate_receiver", "radio_gate_sender"), List.of("antenna", "radio_transmitter", "redstone_link_module")),
            new Example("radio_jammer", List.of("radio_jammer"), List.of("jammer", "redstone_link_module", "transparent_screen")),
            new Example("greeter", List.of("greeter"), List.of("smart_optical_sensor", "audio_module", "transparent_screen")),
            new Example("pilot_hud", List.of("pilot_hud"), List.of("pilot_helmet")),
            new Example("station_announcer", List.of("station_announcer"), List.of("audio_module")),
            new Example("searchlight", List.of("searchlight"), List.of("servo_motor", "pilot_helmet", "redstone_link_module")));

    private SchemeExamples() {
    }

    public static List<String> schemes() {
        List<String> list = new ArrayList<>();
        for (Example example : ALL) list.addAll(example.schemes());
        return list;
    }

    public static String resourcePath(String scheme) {
        return "schemes/" + scheme + ".snbt";
    }

    public static String titleKey(String scheme) {
        return "scheme.radiologistics." + scheme;
    }
}
