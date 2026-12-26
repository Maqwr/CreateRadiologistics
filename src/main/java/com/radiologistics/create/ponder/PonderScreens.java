package com.radiologistics.create.ponder;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.radiologistics.create.Radiologistics;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public final class PonderScreens {
    public static final String PATH = "/assets/" + Radiologistics.MODID + "/ponder/screens.json";
    private static Map<String, String> frames;

    private PonderScreens() {
    }

    public static String frame(String name) {
        return frames().getOrDefault(name, "[]");
    }

    public static synchronized Map<String, String> frames() {
        if (frames == null) {
            Map<String, String> loaded = new HashMap<>();
            try (InputStream in = PonderScreens.class.getResourceAsStream(PATH)) {
                if (in != null) {
                    JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                    for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
                        loaded.put(entry.getKey(), entry.getValue().getAsString());
                    }
                }
            } catch (Exception e) {
                Radiologistics.LOGGER.warn("Could not read Ponder screen frames", e);
            }
            frames = loaded;
        }
        return frames;
    }
}
