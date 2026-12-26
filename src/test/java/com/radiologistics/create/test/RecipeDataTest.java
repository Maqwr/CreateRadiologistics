package com.radiologistics.create.test;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class RecipeDataTest {
    private static final String NS = "radiologistics:";
    private static final Path RES = Paths.get("src/main/resources");
    private static final Path ASSETS = RES.resolve("assets/radiologistics");
    private static final Path RECIPES = RES.resolve("data/radiologistics/recipe");
    private static final List<String> PARTS = List.of(
            "signal_alloy", "signal_alloy_sheet", "circuit_board", "vacuum_tube", "quartz_resonator", "servo_actuator");
    private static final List<String> TRANSITIONAL = List.of(
            "incomplete_circuit_board", "incomplete_vacuum_tube", "incomplete_servo_actuator");
    private static final List<String> MODULES = List.of(
            "main_computer", "radio_transmitter", "redstone_link_module", "memory_module", "gyroscope_sensor", "antenna",
            "jammer", "audio_module", "transparent_screen", "servo_motor", "smart_optical_sensor", "servo_bearing");
    private static final List<String> CRAFTER_MODULES = List.of(
            "main_computer", "jammer", "radio_transmitter", "servo_motor", "servo_bearing", "smart_optical_sensor");
    private static final List<String> TABLE_ITEMS = List.of(
            "antenna", "cable_mount", "transparent_screen", "tuning_fork", "memory_module", "gyroscope_sensor",
            "gyroscope_sensor_without_simulated", "audio_module", "redstone_link_module", "wired_inertia_fuze");
    private static final List<String> LANGS = List.of("en_us", "uk_ua", "ru_ru", "de_de", "pl_pl");
    private static final Set<String> OPTIONAL_NAMESPACES = Set.of("simulated", "createbigcannons");

    private static JsonObject read(Path p) throws IOException {
        return JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static Map<String, JsonObject> recipes() throws IOException {
        Map<String, JsonObject> out = new TreeMap<>();
        try (Stream<Path> files = Files.walk(RECIPES)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".json")).toList()) {
                String rel = RECIPES.relativize(p).toString().replace('\\', '/');
                out.put(rel.substring(0, rel.length() - 5), read(p));
            }
        }
        assertFalse(out.isEmpty());
        return out;
    }

    private static Set<String> registeredItems() throws IOException {
        String src = Files.readString(Paths.get("src/main/java/com/radiologistics/create/registry/ModItems.java"));
        Matcher m = Pattern.compile("ITEMS\\.register\\(\"([a-z0-9_]+)\"").matcher(src);
        Set<String> out = new HashSet<>();
        while (m.find()) {
            out.add(NS + m.group(1));
        }
        return out;
    }

    private static void collect(JsonElement e, String field, Set<String> out) {
        if (e == null || e.isJsonNull() || e.isJsonPrimitive()) {
            return;
        }
        if (e.isJsonArray()) {
            for (JsonElement c : e.getAsJsonArray()) {
                collect(c, field, out);
            }
            return;
        }
        JsonObject o = e.getAsJsonObject();
        for (Map.Entry<String, JsonElement> en : o.entrySet()) {
            if (en.getKey().equals(field) && en.getValue().isJsonPrimitive()) {
                out.add(en.getValue().getAsString());
            } else {
                collect(en.getValue(), field, out);
            }
        }
    }

    private static Set<String> produced(Map<String, JsonObject> all) {
        Set<String> out = new HashSet<>();
        for (JsonObject r : all.values()) {
            collect(r.get("result"), "id", out);
            collect(r.get("results"), "id", out);
            collect(r.get("sequence"), "id", out);
        }
        return out;
    }

    private static Set<String> consumed(JsonObject r) {
        Set<String> out = new HashSet<>();
        collect(r.get("key"), "item", out);
        collect(r.get("ingredient"), "item", out);
        collect(r.get("ingredients"), "item", out);
        collect(r.get("sequence"), "item", out);
        return out;
    }

    private static Set<String> tags(JsonObject r) {
        Set<String> out = new HashSet<>();
        collect(r.get("key"), "tag", out);
        collect(r.get("ingredient"), "tag", out);
        collect(r.get("ingredients"), "tag", out);
        collect(r.get("sequence"), "tag", out);
        return out;
    }

    @Test
    public void everyPartHasModelTextureAndNames() throws IOException {
        Set<String> registered = registeredItems();
        Map<String, JsonObject> lang = new TreeMap<>();
        for (String l : LANGS) {
            lang.put(l, read(ASSETS.resolve("lang/" + l + ".json")));
        }
        for (String id : Stream.concat(PARTS.stream(), TRANSITIONAL.stream()).toList()) {
            assertTrue(registered.contains(NS + id), id + " is registered");
            JsonObject model = read(ASSETS.resolve("models/item/" + id + ".json"));
            assertEquals("radiologistics:item/" + id, model.getAsJsonObject("textures").get("layer0").getAsString());
            BufferedImage img = ImageIO.read(ASSETS.resolve("textures/item/" + id + ".png").toFile());
            assertNotNull(img, id + " texture");
            assertEquals(16, img.getWidth(), id + " texture width");
            assertEquals(16, img.getHeight(), id + " texture height");
            for (Map.Entry<String, JsonObject> l : lang.entrySet()) {
                assertTrue(l.getValue().has("item.radiologistics." + id), id + " name in " + l.getKey());
            }
        }
    }

    @Test
    public void everyRadiologisticsItemInRecipesIsRegistered() throws IOException {
        Set<String> registered = registeredItems();
        for (Map.Entry<String, JsonObject> r : recipes().entrySet()) {
            Set<String> ids = consumed(r.getValue());
            ids.addAll(produced(Map.of(r.getKey(), r.getValue())));
            for (String id : ids) {
                if (id.startsWith(NS)) {
                    assertTrue(registered.contains(id), r.getKey() + " uses unregistered " + id);
                }
            }
        }
    }

    @Test
    public void partsAndModulesFormAClosedCraftingChain() throws IOException {
        Map<String, JsonObject> all = recipes();
        Set<String> made = produced(all);
        for (String id : Stream.concat(PARTS.stream(), MODULES.stream()).toList()) {
            assertTrue(made.contains(NS + id), id + " has a recipe");
        }
        for (Map.Entry<String, JsonObject> r : all.entrySet()) {
            for (String id : consumed(r.getValue())) {
                if (id.startsWith(NS)) {
                    assertTrue(made.contains(id), r.getKey() + " needs " + id + " which nothing makes");
                }
            }
        }
    }

    @Test
    public void onlyComplexModulesNeedTheMechanicalCrafter() throws IOException {
        Set<String> crafter = new HashSet<>();
        Set<String> table = new HashSet<>();
        for (Map.Entry<String, JsonObject> r : recipes().entrySet()) {
            String type = r.getValue().get("type").getAsString();
            if (type.equals("create:mechanical_crafting")) {
                crafter.add(r.getKey());
            } else if (type.equals("minecraft:crafting_shaped")) {
                table.add(r.getKey());
            }
        }
        assertEquals(new HashSet<>(CRAFTER_MODULES), crafter);
        assertEquals(new HashSet<>(TABLE_ITEMS), table);
    }

    @Test
    public void shapedRecipesAreWellFormed() throws IOException {
        Map<String, JsonObject> all = recipes();
        for (String module : Stream.concat(CRAFTER_MODULES.stream(), TABLE_ITEMS.stream()).toList()) {
            JsonObject r = all.get(module);
            assertNotNull(r, module + " recipe");
            int limit = TABLE_ITEMS.contains(module) ? 3 : 9;
            assertEquals(NS + module.replace("_without_simulated", ""), r.getAsJsonObject("result").get("id").getAsString());
            JsonArray pattern = r.getAsJsonArray("pattern");
            assertTrue(pattern.size() >= 1 && pattern.size() <= limit, module + " rows");
            int width = pattern.get(0).getAsString().length();
            Set<String> used = new HashSet<>();
            for (JsonElement row : pattern) {
                String s = row.getAsString();
                assertEquals(width, s.length(), module + " rows have equal width");
                for (char c : s.toCharArray()) {
                    if (c != ' ') {
                        used.add(String.valueOf(c));
                    }
                }
            }
            assertTrue(width <= limit, module + " width");
            assertEquals(used, r.getAsJsonObject("key").keySet(), module + " pattern symbols match the key");
        }
    }

    @Test
    public void optionalModRecipesAreGated() throws IOException {
        for (Map.Entry<String, JsonObject> r : recipes().entrySet()) {
            Set<String> refs = consumed(r.getValue());
            refs.addAll(tags(r.getValue()));
            for (String ref : refs) {
                String ns = ref.substring(0, ref.indexOf(':'));
                if (!OPTIONAL_NAMESPACES.contains(ns)) {
                    continue;
                }
                JsonArray conditions = r.getValue().getAsJsonArray("neoforge:conditions");
                assertNotNull(conditions, r.getKey() + " uses " + ref + " without a mod_loaded condition");
                boolean gated = false;
                for (JsonElement c : conditions) {
                    JsonObject o = c.getAsJsonObject();
                    gated |= o.get("type").getAsString().equals("neoforge:mod_loaded") && o.get("modid").getAsString().equals(ns);
                }
                assertTrue(gated, r.getKey() + " is gated on " + ns);
            }
        }
    }

    @Test
    public void sequencedAssembliesStepThroughTheirTransitionalItem() throws IOException {
        int count = 0;
        for (Map.Entry<String, JsonObject> r : recipes().entrySet()) {
            JsonObject recipe = r.getValue();
            if (!recipe.get("type").getAsString().equals("create:sequenced_assembly")) {
                continue;
            }
            count++;
            String trans = recipe.getAsJsonObject("transitional_item").get("id").getAsString();
            assertTrue(trans.startsWith(NS + "incomplete_"), r.getKey() + " transitional item");
            assertTrue(recipe.get("loops").getAsInt() >= 1, r.getKey() + " loops");
            JsonArray sequence = recipe.getAsJsonArray("sequence");
            assertFalse(sequence.isEmpty(), r.getKey() + " has steps");
            for (JsonElement step : sequence) {
                JsonObject s = step.getAsJsonObject();
                assertEquals(trans, s.getAsJsonArray("ingredients").get(0).getAsJsonObject().get("item").getAsString(), r.getKey());
                assertEquals(trans, s.getAsJsonArray("results").get(0).getAsJsonObject().get("id").getAsString(), r.getKey());
            }
        }
        assertEquals(5, count);
    }

    @Test
    public void modulesUseAtMostOneVacuumTube() throws IOException {
        Map<String, JsonObject> all = recipes();
        for (String module : MODULES) {
            JsonObject r = all.get(module);
            JsonObject key = r.getAsJsonObject("key");
            int tubes = 0;
            for (JsonElement row : r.getAsJsonArray("pattern")) {
                for (char c : row.getAsString().toCharArray()) {
                    JsonObject ing = key.getAsJsonObject(String.valueOf(c));
                    if (ing != null && ing.has("item") && ing.get("item").getAsString().equals(NS + "vacuum_tube")) {
                        tubes++;
                    }
                }
            }
            assertTrue(tubes <= 1, module + " uses " + tubes + " vacuum tubes");
        }
        JsonObject sensor = all.get("smart_optical_sensor");
        char centre = sensor.getAsJsonArray("pattern").get(1).getAsString().charAt(1);
        assertEquals(NS + "vacuum_tube", sensor.getAsJsonObject("key").getAsJsonObject(String.valueOf(centre)).get("item").getAsString());
    }

    @Test
    public void simulatedPartsHaveFallbacksWithoutSimulated() throws IOException {
        Map<String, JsonObject> all = recipes();
        Map<String, Set<String>> gatedOn = new TreeMap<>();
        Set<String> withoutSimulated = new HashSet<>();
        for (Map.Entry<String, JsonObject> r : all.entrySet()) {
            JsonArray conditions = r.getValue().getAsJsonArray("neoforge:conditions");
            if (conditions == null) {
                continue;
            }
            Set<String> results = produced(Map.of(r.getKey(), r.getValue()));
            results.removeIf(id -> id.contains("incomplete_"));
            JsonObject c = conditions.get(0).getAsJsonObject();
            if (c.get("type").getAsString().equals("neoforge:mod_loaded") && c.get("modid").getAsString().equals("simulated")) {
                gatedOn.put(r.getKey(), results);
            } else if (c.get("type").getAsString().equals("neoforge:not")
                    && c.getAsJsonObject("value").get("modid").getAsString().equals("simulated")) {
                withoutSimulated.addAll(results);
            }
        }
        assertFalse(gatedOn.isEmpty());
        for (Map.Entry<String, Set<String>> g : gatedOn.entrySet()) {
            for (String id : g.getValue()) {
                if (id.equals(NS + "servo_bearing")) {
                    continue;
                }
                assertTrue(withoutSimulated.contains(id), id + " from " + g.getKey() + " has no recipe without Simulated");
            }
        }
    }

    @Test
    public void partRecipesUseTheAgreedIngredients() throws IOException {
        Map<String, JsonObject> all = recipes();
        Set<String> board = tags(all.get("sequenced_assembly/circuit_board"));
        assertTrue(board.contains("c:nuggets/zinc"));
        assertFalse(board.contains("c:nuggets/copper"));
        assertTrue(consumed(all.get("sequenced_assembly/vacuum_tube")).contains("create:transmitter"));
        assertTrue(consumed(all.get("sequenced_assembly/servo_actuator")).contains("simulated:directional_gearshift"));
        assertTrue(consumed(all.get("sequenced_assembly/servo_actuator_without_simulated")).contains("create:gearshift"));
        assertTrue(consumed(all.get("gyroscope_sensor")).contains("simulated:gyroscopic_mechanism"));
        assertFalse(consumed(all.get("gyroscope_sensor")).contains(NS + "servo_actuator"));
    }

    @Test
    public void signalAlloyTagsPointAtTheParts() throws IOException {
        Path tags = RES.resolve("data/c/tags/item");
        assertEquals(List.of(NS + "signal_alloy"),
                read(tags.resolve("ingots/signal_alloy.json")).getAsJsonArray("values").asList().stream().map(JsonElement::getAsString).toList());
        assertEquals(List.of(NS + "signal_alloy_sheet"),
                read(tags.resolve("plates/signal_alloy.json")).getAsJsonArray("values").asList().stream().map(JsonElement::getAsString).toList());
        assertTrue(read(tags.resolve("ingots.json")).toString().contains("#c:ingots/signal_alloy"));
        assertTrue(read(tags.resolve("plates.json")).toString().contains("#c:plates/signal_alloy"));
    }
}
