package com.radiologistics.create.test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.radiologistics.create.link.CableRope;
import com.radiologistics.create.link.LinkGeometry;
import com.radiologistics.create.link.LinkPorts;
import com.radiologistics.create.link.LinkRequests;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class CableRopeTest {
    private static final Path ASSETS = Paths.get("src/main/resources/assets/radiologistics");
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private static double lowest(CableRope rope) {
        double min = Double.MAX_VALUE;
        for (int i = 0; i < rope.size(); i++) {
            min = Math.min(min, rope.point(i).y);
        }
        return min;
    }

    private static void assertFinite(CableRope rope) {
        for (int i = 0; i < rope.size(); i++) {
            Vec3 p = rope.point(i);
            assertTrue(Double.isFinite(p.x) && Double.isFinite(p.y) && Double.isFinite(p.z), "point " + i);
        }
    }

    @Test
    public void cableLeavesTheSlotStraightAndBendsSmoothly() {
        Vec3 a = new Vec3(0, 1, 0);
        Vec3 b = new Vec3(4, 1, 0);
        CableRope rope = CableRope.create(a, UP, b, UP);
        rope.settle(240, null);
        assertFinite(rope);
        assertEquals(0.0, rope.point(0).distanceTo(a), 1.0E-9);
        assertEquals(0.0, rope.point(1).distanceTo(a.add(UP.scale(CableRope.STUB))), 1.0E-9);
        assertEquals(0.0, rope.point(rope.size() - 1).distanceTo(b), 1.0E-9);
        Vec3 exit = rope.point(2).subtract(rope.point(1)).normalize();
        assertTrue(exit.dot(UP) > 0.3, "cable should keep rising out of an upward slot, got " + exit);
        for (int i = 1; i + 2 < rope.size(); i++) {
            Vec3 d0 = rope.point(i + 1).subtract(rope.point(i)).normalize();
            Vec3 d1 = rope.point(i + 2).subtract(rope.point(i + 1)).normalize();
            assertTrue(d0.dot(d1) > 0.55, "kink at " + i + ": " + d0 + " -> " + d1);
        }
    }

    @Test
    public void longSpansSagButStayNearTheirLength() {
        Vec3 a = new Vec3(1, 5.5, 0);
        Vec3 b = new Vec3(13, 5.5, 0);
        CableRope rope = CableRope.create(a, null, b, null);
        rope.settle(300, null);
        assertFinite(rope);
        double sag = 5.5 - lowest(rope);
        assertTrue(sag > 0.4 && sag < 2.2, "sag " + sag);
        double length = 0.0;
        for (int i = 0; i + 1 < rope.size(); i++) {
            length += rope.point(i).distanceTo(rope.point(i + 1));
        }
        assertTrue(length < CableRope.restLength(a, b) * 1.06, "length " + length);
    }

    @Test
    public void cableLiesOnTheFloorInsteadOfSinkingIntoIt() {
        CableRope.Solid floor = (x, y, z) -> y < 1;
        CableRope rope = CableRope.create(new Vec3(0.5, 1.3, 0.5), UP, new Vec3(3.5, 1.3, 0.5), UP);
        rope.update(new Vec3(0.5, 1.3, 0.5), UP, new Vec3(3.5, 1.3, 0.5), UP);
        for (int i = 0; i < 400; i++) {
            rope.step(floor);
        }
        assertTrue(lowest(rope) >= 1.0 + CableRope.RADIUS - 1.0E-6, "lowest " + lowest(rope));
    }

    @Test
    public void movingEndsResampleAndStayStable() {
        Random random = new Random(7);
        Vec3 a = new Vec3(0, 3, 0);
        CableRope rope = CableRope.create(a, UP, new Vec3(1.5, 3, 0), null);
        int before = rope.freeSegments();
        for (int i = 0; i < 600; i++) {
            Vec3 hand = new Vec3(1.5 + i * 0.02, 3 + Math.sin(i * 0.1), random.nextDouble() * 0.2);
            rope.update(a, UP, hand, null);
            rope.advance(1.0 / 60.0, null);
            assertEquals(0.0, rope.point(rope.size() - 1).distanceTo(hand), 1.0E-9);
        }
        assertFinite(rope);
        assertTrue(rope.freeSegments() > before, "segments " + before + " -> " + rope.freeSegments());
        assertTrue(rope.freeSegments() <= CableRope.MAX_FREE_SEGMENTS);
    }

    @Test
    public void swappedEndsKeepTheRopeOrientedWithTheCaller() {
        Vec3 a = new Vec3(0, 2, 0);
        Vec3 b = new Vec3(5, 2, 0);
        CableRope rope = CableRope.create(a, UP, b, null);
        rope.settle(60, null);
        rope.update(b, null, a, UP);
        assertEquals(0.0, rope.point(0).distanceTo(b), 1.0E-9);
        assertEquals(0.0, rope.point(rope.size() - 1).distanceTo(a), 1.0E-9);
        assertTrue(rope.isPinned(rope.size() - 2));
        assertFalse(rope.isPinned(1));
    }

    @Test
    public void smoothingKeepsEndpointsAndAddsPoints() {
        List<Vec3> points = new ArrayList<>(List.of(new Vec3(0, 0, 0), new Vec3(1, -0.5, 0), new Vec3(2, -0.6, 0), new Vec3(3, 0, 0)));
        List<Vec3> smooth = CableRope.smooth(points, 3);
        assertEquals(10, smooth.size());
        assertEquals(points.get(0), smooth.get(0));
        assertEquals(points.get(3), smooth.get(smooth.size() - 1));
        assertEquals(points.get(1).y, smooth.get(3).y, 1.0E-9);
    }

    @Test
    public void portNormalsPointOutOfTheSlotForEveryFacing() {
        for (String block : List.of("main_computer", "jammer", "servo_motor", "smart_optical_sensor", "servo_bearing", "transparent_screen", "gyroscope_sensor")) {
            LinkPorts.Port port = LinkPorts.portOf(block);
            for (Direction facing : Direction.values()) {
                Vec3 slot = LinkPorts.place(port, facing, false);
                Vec3 tube = LinkPorts.place(port, facing, true);
                Vec3 expected = tube.subtract(slot).normalize();
                Vec3 normal = LinkPorts.normal(port, facing);
                assertEquals(0.0, normal.distanceTo(expected), 1.0E-9, block + " " + facing);
            }
        }
        assertEquals(new Vec3(0, 0, -1), LinkPorts.normal(LinkPorts.portOf("jammer"), Direction.NORTH));
    }

    @Test
    public void rayPicksTheNearestPointOnACableSegment() {
        Vec3 eye = new Vec3(0, 1.6, 0);
        double[] hit = LinkGeometry.rayToSegment(eye, new Vec3(1, 0, 0), new Vec3(3, 1.6, -1), new Vec3(3, 1.6, 1));
        assertEquals(3.0, hit[0], 1.0E-9);
        assertEquals(0.0, hit[1], 1.0E-9);
        double[] miss = LinkGeometry.rayToSegment(eye, new Vec3(1, 0, 0), new Vec3(3, 2.6, -1), new Vec3(3, 2.6, 1));
        assertEquals(1.0, miss[1], 1.0E-9);
        Vec3 closest = LinkRequests.closestPoint(List.of(new Vec3(0, 0, 0), new Vec3(10, 0, 0), new Vec3(10, 0, 10)), new Vec3(11, 0, 5));
        assertEquals(0.0, closest.distanceTo(new Vec3(10, 0, 5)), 1.0E-9);
    }

    @Test
    public void rayHitsTheNearFaceOfAnOrientedBox() {
        Vec3 eye = new Vec3(0.5, 2.0, -3.0);
        Vec3 corner = new Vec3(0, 0, 0);
        double t = LinkGeometry.rayToBox(eye, new Vec3(0, 0, 1), corner, new Vec3(1, 0, 0), new Vec3(0, 3, 0), new Vec3(0, 0, 1));
        assertEquals(3.0, t, 1.0E-9);
        assertEquals(-1.0, LinkGeometry.rayToBox(eye, new Vec3(0, 0, -1), corner, new Vec3(1, 0, 0), new Vec3(0, 3, 0), new Vec3(0, 0, 1)), 1.0E-9);
        assertEquals(-1.0, LinkGeometry.rayToBox(new Vec3(2, 2, -3), new Vec3(0, 0, 1), corner, new Vec3(1, 0, 0), new Vec3(0, 3, 0), new Vec3(0, 0, 1)), 1.0E-9);
        double c = Math.sqrt(0.5);
        Vec3 ex = new Vec3(c, 0, c);
        Vec3 ez = new Vec3(-c, 0, c);
        double diagonal = LinkGeometry.rayToBox(new Vec3(0, 0.5, -2), new Vec3(0, 0, 1), corner, ex, new Vec3(0, 1, 0), ez);
        assertEquals(2.0, diagonal, 1.0E-9);
        assertEquals(0.0, LinkGeometry.rayToBox(new Vec3(0.5, 1, 0.5), new Vec3(1, 0, 0), corner, new Vec3(1, 0, 0), new Vec3(0, 3, 0), new Vec3(0, 0, 1)), 1.0E-9);
    }

    @Test
    public void socketShellsMatchTheSlotAndTubeModels() throws IOException {
        Map<String, String> slotModels = Map.of(
            "main_computer", "main_computer",
            "jammer", "jammer",
            "antenna", "antenna_base",
            "servo_motor", "servo_motor",
            "smart_optical_sensor", "smart_optical_sensor",
            "transparent_screen", "transparent_screen",
            "servo_bearing", "servo_bearing/block");
        for (Map.Entry<String, String> entry : slotModels.entrySet()) {
            LinkPorts.Port port = LinkPorts.portOf(entry.getKey());
            assertBox(elementBounds("models/block/" + entry.getValue() + ".json", "port_socket"), LinkPorts.socketBox(port, null, false), entry.getKey() + " slot");
        }
        Map<String, String> tubeModels = Map.of(
            "jammer", "slab",
            "servo_motor", "servo_motor",
            "smart_optical_sensor", "smart_optical_sensor",
            "transparent_screen", "transparent_screen",
            "servo_bearing", "servo_bearing");
        for (Map.Entry<String, String> entry : tubeModels.entrySet()) {
            AABB solid = elementBounds("models/block/radio_tube/" + entry.getValue() + ".json", null);
            AABB glass = elementBounds("models/block/radio_tube/" + entry.getValue() + "_glass.json", null);
            assertBox(solid.minmax(glass), LinkPorts.socketBox(LinkPorts.portOf(entry.getKey()), null, true), entry.getKey() + " tube");
        }
        LinkPorts.Port jammer = LinkPorts.portOf("jammer");
        for (Direction facing : Direction.values()) {
            AABB slot = LinkPorts.socketBox(jammer, facing, false);
            AABB tube = LinkPorts.socketBox(jammer, facing, true);
            Vec3 port = LinkPorts.place(jammer, facing, false);
            assertTrue(slot.inflate(1.0E-9).contains(port) && tube.inflate(1.0E-9).contains(port), facing.toString());
            Vec3 normal = LinkPorts.normal(jammer, facing);
            assertTrue(tube.getCenter().subtract(slot.getCenter()).normalize().dot(normal) > 0.999, facing.toString());
        }
    }

    @Test
    public void radioLinesAreWorldGeometryNotScreenSpaceLines() throws IOException {
        String source = Files.readString(Paths.get("src/main/java/com/radiologistics/create/gui/ModuleLinkRenderer.java"), StandardCharsets.UTF_8)
            + Files.readString(Paths.get("src/main/java/com/radiologistics/create/gui/LinkVisuals.java"), StandardCharsets.UTF_8);
        assertFalse(source.contains("RENDERTYPE_LINES_SHADER"), "the lines shader keeps a fixed pixel width, so far links look thicker");
        assertFalse(source.contains("VertexFormat.Mode.LINES"), "the lines shader keeps a fixed pixel width, so far links look thicker");
    }

    @Test
    public void servoMotorPlatesLeaveRoomForTheShafts() throws IOException {
        AABB output = new AABB(6.0 / 16, 14.0 / 16, 6.0 / 16, 10.0 / 16, 1.0, 10.0 / 16).deflate(1.0E-6);
        AABB input = new AABB(6.0 / 16, 0.0, 6.0 / 16, 10.0 / 16, 2.0 / 16, 10.0 / 16).deflate(1.0E-6);
        for (String model : List.of("servo_motor", "servo_motor_cog")) {
            JsonObject json = JsonParser.parseString(Files.readString(ASSETS.resolve("models/block/" + model + ".json"), StandardCharsets.UTF_8)).getAsJsonObject();
            for (JsonElement element : json.getAsJsonArray("elements")) {
                var from = element.getAsJsonObject().getAsJsonArray("from");
                var to = element.getAsJsonObject().getAsJsonArray("to");
                AABB box = new AABB(from.get(0).getAsDouble() / 16.0, from.get(1).getAsDouble() / 16.0, from.get(2).getAsDouble() / 16.0,
                    to.get(0).getAsDouble() / 16.0, to.get(1).getAsDouble() / 16.0, to.get(2).getAsDouble() / 16.0);
                assertFalse(box.intersects(output), model + " covers the output shaft: " + box);
                if (model.equals("servo_motor")) {
                    assertFalse(box.intersects(input), model + " covers the input shaft: " + box);
                }
            }
        }
    }

    private static AABB elementBounds(String model, String name) throws IOException {
        JsonObject json = JsonParser.parseString(Files.readString(ASSETS.resolve(model), StandardCharsets.UTF_8)).getAsJsonObject();
        AABB box = null;
        for (JsonElement element : json.getAsJsonArray("elements")) {
            JsonObject e = element.getAsJsonObject();
            if (name != null && (!e.has("name") || !name.equals(e.get("name").getAsString()))) {
                continue;
            }
            var from = e.getAsJsonArray("from");
            var to = e.getAsJsonArray("to");
            AABB part = new AABB(from.get(0).getAsDouble() / 16.0, from.get(1).getAsDouble() / 16.0, from.get(2).getAsDouble() / 16.0,
                to.get(0).getAsDouble() / 16.0, to.get(1).getAsDouble() / 16.0, to.get(2).getAsDouble() / 16.0);
            box = box == null ? part : box.minmax(part);
        }
        assertTrue(box != null, model + " " + name);
        return box;
    }

    private static void assertBox(AABB expected, AABB actual, String label) {
        assertEquals(expected.minX, actual.minX, 1.0E-9, label);
        assertEquals(expected.minY, actual.minY, 1.0E-9, label);
        assertEquals(expected.minZ, actual.minZ, 1.0E-9, label);
        assertEquals(expected.maxX, actual.maxX, 1.0E-9, label);
        assertEquals(expected.maxY, actual.maxY, 1.0E-9, label);
        assertEquals(expected.maxZ, actual.maxZ, 1.0E-9, label);
    }

    @Test
    public void everySoundPointsAtAnExistingVanillaOrCreateEvent() throws Exception {
        String source = Files.readString(Paths.get("src/main/java/com/radiologistics/create/registry/ModSounds.java"), StandardCharsets.UTF_8);
        Matcher matcher = Pattern.compile("register\\(\"([a-z_]+)\"\\)").matcher(source);
        List<String> names = new ArrayList<>();
        while (matcher.find()) {
            names.add(matcher.group(1));
        }
        assertTrue(names.size() >= 10, "sounds " + names);
        JsonObject sounds = JsonParser.parseString(Files.readString(ASSETS.resolve("sounds.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        assertEquals(names.size(), sounds.size());
        var createSounds = CableRopeTest.class.getClassLoader().getResource("assets/create/sounds.json");
        assertTrue(createSounds != null, "Create assets are not on the test classpath");
        JsonObject createEvents;
        try (var in = createSounds.openStream()) {
            createEvents = JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        }
        Class<?> vanilla = Class.forName("net.minecraft.sounds.SoundEvents", false, CableRopeTest.class.getClassLoader());
        for (String name : names) {
            assertTrue(sounds.has(name), name);
            JsonObject event = sounds.getAsJsonObject(name);
            for (JsonElement entry : event.getAsJsonArray("sounds")) {
                JsonObject sound = entry.getAsJsonObject();
                assertEquals("event", sound.get("type").getAsString(), name);
                String target = sound.get("name").getAsString();
                String namespace = target.substring(0, target.indexOf(':'));
                String path = target.substring(target.indexOf(':') + 1);
                if (namespace.equals("create")) {
                    assertTrue(createEvents.has(path), target);
                } else {
                    assertEquals("minecraft", namespace, target);
                    assertTrue(hasField(vanilla, path.toUpperCase(java.util.Locale.ROOT).replace('.', '_'))
                        || hasField(vanilla, path.substring(path.indexOf('.') + 1).toUpperCase(java.util.Locale.ROOT).replace('.', '_')), target);
                }
            }
            if (event.has("subtitle")) {
                String key = event.get("subtitle").getAsString();
                for (String lang : List.of("en_us", "uk_ua", "ru_ru", "de_de", "pl_pl")) {
                    JsonObject table = JsonParser.parseString(Files.readString(ASSETS.resolve("lang/" + lang + ".json"), StandardCharsets.UTF_8)).getAsJsonObject();
                    assertTrue(table.has(key), lang + " " + key);
                }
            }
        }
    }

    @Test
    public void theCableDoesNotRingLikeAmethyst() throws Exception {
        JsonObject sounds = JsonParser.parseString(Files.readString(ASSETS.resolve("sounds.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        int checked = 0;
        for (String name : sounds.keySet()) {
            if (name.startsWith("cable_") || name.startsWith("mount_")) {
                assertFalse(sounds.get(name).toString().contains("amethyst"), name);
                checked++;
            }
        }
        assertEquals(7, checked);
        String placement = Files.readString(Paths.get("src/main/java/com/radiologistics/create/gui/CablePlacement.java"), StandardCharsets.UTF_8);
        Matcher used = Pattern.compile("ModSounds\\.([A-Z_]+)").matcher(placement);
        while (used.find()) {
            assertTrue(used.group(1).startsWith("CABLE_") || used.group(1).startsWith("MOUNT_"), used.group(1));
        }
    }

    private static boolean hasField(Class<?> type, String field) {
        try {
            type.getDeclaredField(field);
            return true;
        } catch (NoSuchFieldException e) {
            return false;
        }
    }
}
