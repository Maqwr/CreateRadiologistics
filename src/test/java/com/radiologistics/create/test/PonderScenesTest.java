package com.radiologistics.create.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.radiologistics.create.node.SchemeExamples;
import com.radiologistics.create.ponder.RigEuler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PonderScenesTest {
    static final Path PONDER = Path.of("src", "main", "java", "com", "radiologistics", "create", "ponder");
    static final Path ASSETS = Path.of("src", "main", "resources", "assets", "radiologistics");
    static final Pattern TITLE = Pattern.compile("(?:scene\\.title\\(|PonderSteps\\.start(?:Open)?\\(scene, util, )\"([a-z_]+)\", \"([^\"]*)\"");
    static final Pattern TEXT = Pattern.compile("(?:\\.text\\(|\\.(?:say|tell)\\([^\"]*?|\\.(?:note|notice)\\()\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");
    static final List<String> LANGS = List.of("en_us", "uk_ua", "ru_ru");

    static Map<String, List<String>> scenes() throws Exception {
        Map<String, List<String>> scenes = new LinkedHashMap<>();
        for (String file : List.of("RadiologisticsPonderScenes.java", "ExampleScenes.java")) {
            String source = Files.readString(PONDER.resolve(file), StandardCharsets.UTF_8);
            for (String body : source.split("\n    public static void ")) {
                Matcher title = TITLE.matcher(body);
                if (!title.find()) continue;
                List<String> texts = new ArrayList<>();
                texts.add(title.group(2));
                Matcher text = TEXT.matcher(body);
                while (text.find()) texts.add(text.group(1).replace("\\\"", "\""));
                assertFalse(scenes.containsKey(title.group(1)), "scene id used twice: " + title.group(1));
                scenes.put(title.group(1), texts);
            }
        }
        return scenes;
    }

    static JsonObject lang(String code) throws Exception {
        return JsonParser.parseString(Files.readString(ASSETS.resolve("lang/" + code + ".json"), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    static String key(String scene, int index) {
        return "radiologistics.ponder." + scene + "." + (index == 0 ? "header" : "text_" + index);
    }

    @Test
    void everySceneIsTranslated() throws Exception {
        Map<String, List<String>> scenes = scenes();
        assertTrue(scenes.size() >= 6 + SchemeExamples.ALL.size());
        for (String code : LANGS) {
            JsonObject lang = lang(code);
            for (Map.Entry<String, List<String>> scene : scenes.entrySet()) {
                for (int i = 0; i < scene.getValue().size(); i++) {
                    assertTrue(lang.has(key(scene.getKey(), i)), code + " misses " + key(scene.getKey(), i));
                }
                assertFalse(lang.has(key(scene.getKey(), scene.getValue().size())), code + " has an extra " + key(scene.getKey(), scene.getValue().size()));
            }
            for (String langKey : lang.keySet()) {
                if (!langKey.startsWith("radiologistics.ponder.")) continue;
                String scene = langKey.substring("radiologistics.ponder.".length(), langKey.lastIndexOf('.'));
                assertTrue(scenes.containsKey(scene), code + " has a key for a scene that does not exist: " + langKey);
            }
        }
    }

    @Test
    void englishMatchesTheSceneCode() throws Exception {
        JsonObject en = lang("en_us");
        for (Map.Entry<String, List<String>> scene : scenes().entrySet()) {
            for (int i = 0; i < scene.getValue().size(); i++) {
                assertEquals(scene.getValue().get(i), en.get(key(scene.getKey(), i)).getAsString(), key(scene.getKey(), i));
            }
        }
    }

    @Test
    void everyExampleHasItsOwnScene() throws Exception {
        String examples = Files.readString(PONDER.resolve("ExampleScenes.java"), StandardCharsets.UTF_8);
        String plugin = Files.readString(PONDER.resolve("RadiologisticsPonderPlugin.java"), StandardCharsets.UTF_8);
        Map<String, List<String>> scenes = scenes();
        assertTrue(plugin.contains("SchemeExamples.ALL") && plugin.contains("ExampleScenes.SCENES.get(example.id())"));
        assertTrue(plugin.contains("components.add(ModItems.MAIN_COMPUTER.getId())"), "every example is shown on the computer");
        assertTrue(Files.isRegularFile(ASSETS.resolve("ponder/example.nbt")));
        for (SchemeExamples.Example example : SchemeExamples.ALL) {
            assertTrue(examples.contains("SCENES.put(\"" + example.id() + "\""), example.id());
            assertTrue(scenes.containsKey(example.ponderScene()), example.ponderScene());
            for (String code : LANGS) {
                JsonObject lang = lang(code);
                StringBuilder all = new StringBuilder();
                for (int i = 1; i < scenes.get(example.ponderScene()).size(); i++) {
                    all.append(lang.get(key(example.ponderScene(), i)).getAsString()).append('\n');
                }
                for (String scheme : example.schemes()) {
                    String title = lang.get(SchemeExamples.titleKey(scheme)).getAsString();
                    String shown = example.schemes().size() == 1 ? title.split(":")[0] : title;
                    assertTrue(all.toString().contains("★ " + shown), code + ": the " + example.ponderScene() + " scene does not say how to import " + scheme);
                }
            }
        }
    }

    @Test
    void examplePlateLeavesRoomForTheSceneBlocks() throws Exception {
        CompoundTag root;
        try (InputStream in = Files.newInputStream(ASSETS.resolve("ponder/example.nbt"))) {
            root = NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap());
        }
        ListTag size = root.getList("size", Tag.TAG_INT);
        assertTrue(size.getInt(1) >= 5);
        Set<String> positions = new HashSet<>();
        for (Tag entry : root.getList("blocks", Tag.TAG_COMPOUND)) {
            ListTag pos = ((CompoundTag) entry).getList("pos", Tag.TAG_INT);
            positions.add(pos.getInt(0) + "," + pos.getInt(1) + "," + pos.getInt(2));
        }
        for (int x = 0; x < size.getInt(0); x++) {
            for (int y = 0; y < size.getInt(1); y++) {
                for (int z = 0; z < size.getInt(2); z++) {
                    assertTrue(positions.contains(x + "," + y + "," + z), "Ponder only places blocks inside the template, so it must list air at " + x + "," + y + "," + z);
                }
            }
        }
    }

    @Test
    void scenesDoNotTeachTheRemovedPairing() throws Exception {
        for (String code : LANGS) {
            JsonObject lang = lang(code);
            for (String langKey : lang.keySet()) {
                if (!langKey.startsWith("radiologistics.ponder.")) continue;
                String text = lang.get(langKey).getAsString().toLowerCase();
                assertFalse(text.contains("set it as a target") || text.contains("assign the link target") || text.contains("use a wire"), langKey);
            }
        }
    }

    @Test
    void rigAnglesRebuildTheSameRotationInBothSectionOrders() {
        Random random = new Random(7);
        for (int i = 0; i < 500; i++) {
            Quaternionf rotation = new Quaternionf()
                .rotateY((float) Math.toRadians(random.nextFloat() * 360 - 180))
                .rotateX((float) Math.toRadians(random.nextFloat() * 120 - 60))
                .rotateZ((float) Math.toRadians(random.nextFloat() * 360 - 180));
            for (boolean swapped : new boolean[]{false, true}) {
                Vector3f angles = RigEuler.degrees(rotation, swapped);
                Quaternionf rebuilt = RigEuler.rebuild(angles, swapped);
                for (Vector3f axis : new Vector3f[]{new Vector3f(1, 0, 0), new Vector3f(0, 1, 0), new Vector3f(0, 0, 1)}) {
                    Vector3f expected = rotation.transform(new Vector3f(axis));
                    Vector3f actual = rebuilt.transform(new Vector3f(axis));
                    assertTrue(expected.distance(actual) < 1.0e-3f, "order swapped=" + swapped + " sample " + i + ": " + expected + " vs " + actual);
                }
            }
        }
    }

    @Test
    void propellerSpinOnATurnedPlaneKeepsItsAxis() {
        Quaternionf plane = new Quaternionf().rotateY((float) Math.toRadians(-40)).rotateX((float) Math.toRadians(8)).rotateZ((float) Math.toRadians(-22));
        Vector3f nose = plane.transform(new Vector3f(0, 0, -1));
        for (boolean swapped : new boolean[]{false, true}) {
            for (int step = 0; step < 36; step++) {
                Quaternionf spun = new Quaternionf(plane).rotateAxis((float) Math.toRadians(step * 40), 0, 0, 1);
                Quaternionf rebuilt = RigEuler.rebuild(RigEuler.degrees(spun, swapped), swapped);
                Vector3f axis = rebuilt.transform(new Vector3f(0, 0, -1));
                assertTrue(axis.distance(nose) < 1.0e-3f, "swapped=" + swapped + " step " + step);
            }
        }
    }
}
