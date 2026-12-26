package com.radiologistics.create.test;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.radiologistics.create.gui.BannerClock;
import com.radiologistics.create.link.LinkPorts;
import com.radiologistics.create.link.PortSocket;
import com.radiologistics.create.registry.ModCreativeModeTabs;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class PortSocketTest {
    @BeforeAll
    public static void bootstrap() {
        GraphLogicTest.initBootstrap();
    }

    private static final Path ASSETS = Paths.get("src/main/resources/assets/radiologistics");
    private static final Path LOOT = Paths.get("src/main/resources/data/radiologistics/loot_table/blocks");
    private static final Map<String, String> SOCKET_MODELS = Map.ofEntries(
        Map.entry("main_computer", "main_computer"),
        Map.entry("redstone_link_module", "redstone_link_module"),
        Map.entry("memory_module", "memory_module"),
        Map.entry("jammer", "jammer"),
        Map.entry("audio_module", "audio_module"),
        Map.entry("antenna_base", "antenna"),
        Map.entry("gyroscope_sensor", "gyroscope_sensor"),
        Map.entry("servo_motor", "servo_motor"),
        Map.entry("servo_motor_cog", "servo_motor_cog"),
        Map.entry("smart_optical_sensor", "smart_optical_sensor"),
        Map.entry("smart_optical_sensor_powered", "smart_optical_sensor"),
        Map.entry("servo_bearing/block", "servo_bearing"),
        Map.entry("servo_bearing/block_assembled", "servo_bearing"),
        Map.entry("transparent_screen", "transparent_screen"),
        Map.entry("transparent_screen/joined_u", "transparent_screen"),
        Map.entry("transparent_screen/joined_l", "transparent_screen"),
        Map.entry("transparent_screen/joined_ul", "transparent_screen")
    );
    private static final Map<String, String> TUBE_MODELS = Map.of(
        "slab", "memory_module",
        "servo_motor", "servo_motor",
        "smart_optical_sensor", "smart_optical_sensor",
        "servo_bearing", "servo_bearing",
        "transparent_screen", "transparent_screen"
    );
    private static final List<String> TUBE_BLOCKS = List.of("main_computer", "redstone_link_module", "memory_module", "jammer", "audio_module",
        "gyroscope_sensor", "antenna", "servo_motor", "servo_motor_cog", "smart_optical_sensor", "servo_bearing", "transparent_screen");

    private static JsonObject read(Path path) throws IOException {
        String text = Files.readString(path, StandardCharsets.UTF_8);
        if (text.startsWith("\uFEFF")) {
            text = text.substring(1);
        }
        return JsonParser.parseString(text).getAsJsonObject();
    }

    private static JsonObject model(String name) throws IOException {
        return read(ASSETS.resolve("models/block/" + name + ".json"));
    }

    private static JsonObject element(JsonObject model, String name) {
        for (JsonElement e : model.getAsJsonArray("elements")) {
            JsonObject element = e.getAsJsonObject();
            if (element.has("name") && element.get("name").getAsString().equals(name)) {
                return element;
            }
        }
        return null;
    }

    private static double[] vec(JsonObject element, String key) {
        JsonArray a = element.getAsJsonArray(key);
        return new double[] {a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble()};
    }

    private static Vec3 outerFace(JsonObject element, Vec3 normal) {
        double[] from = vec(element, "from");
        double[] to = vec(element, "to");
        double[] c = new double[3];
        double[] n = {normal.x, normal.y, normal.z};
        for (int i = 0; i < 3; i++) {
            c[i] = n[i] > 0 ? to[i] : n[i] < 0 ? from[i] : (from[i] + to[i]) / 2.0;
        }
        return new Vec3(c[0], c[1], c[2]);
    }

    private static Vec3 center(JsonObject element) {
        double[] from = vec(element, "from");
        double[] to = vec(element, "to");
        return new Vec3((from[0] + to[0]) / 2.0, (from[1] + to[1]) / 2.0, (from[2] + to[2]) / 2.0);
    }

    private static void assertVec(Vec3 expected, Vec3 actual, String what) {
        assertEquals(expected.x, actual.x, 1.0E-6, what + " x");
        assertEquals(expected.y, actual.y, 1.0E-6, what + " y");
        assertEquals(expected.z, actual.z, 1.0E-6, what + " z");
    }

    @Test
    public void modelsHaveSlotsWhereLinksEnd() throws IOException {
        for (Map.Entry<String, String> entry : SOCKET_MODELS.entrySet()) {
            JsonObject model = model(entry.getKey());
            for (JsonElement e : model.getAsJsonArray("elements")) {
                JsonObject element = e.getAsJsonObject();
                String name = element.has("name") ? element.get("name").getAsString() : "";
                assertFalse(name.equals("port_collar") || name.equals("port_crystal"), entry.getKey() + " still has a nub");
            }
            JsonObject textures = model.getAsJsonObject("textures");
            assertFalse(textures.has("rl_port_crystal"), entry.getKey());
            String socketTexture = entry.getValue().equals("transparent_screen") ? "transparent_screen_base" : "port_socket";
            assertEquals("radiologistics:block/" + socketTexture, textures.get("rl_socket").getAsString(), entry.getKey());
            JsonObject socket = element(model, "port_socket");
            assertNotNull(socket, entry.getKey() + " has no slot");
            LinkPorts.Port port = LinkPorts.portOf(entry.getValue());
            assertVec(port.pixels(), outerFace(socket, port.normal()), entry.getKey());
        }
    }

    @Test
    public void onlyTheMainScreenHasASlotAndItStaysOnTheStand() throws IOException {
        for (int i = 0; i < 16; i++) {
            StringBuilder sides = new StringBuilder();
            for (int side = 0; side < 4; side++) {
                if ((i >> side & 1) != 0) {
                    sides.append("udlr".charAt(side));
                }
            }
            String name = sides.isEmpty() ? "transparent_screen" : "transparent_screen/joined_" + sides;
            JsonObject model = model(name);
            boolean down = sides.indexOf("d") >= 0;
            boolean main = !down && sides.indexOf("r") < 0;
            JsonObject slot = element(model, "port_socket");
            JsonObject stand = element(model, "stand");
            assertEquals(down, stand == null, name + " stand");
            assertEquals(main, slot != null, name + " slot");
            if (main) {
                assertTrue(vec(slot, "to")[1] <= vec(stand, "to")[1], name + ": the slot climbs onto the glass");
                assertEquals(vec(stand, "to")[2], vec(slot, "from")[2], 1.0E-9, name + ": the slot is not on the stand");
            }
            JsonObject faces = element(model, "glass").getAsJsonObject("faces");
            assertEquals(sides.indexOf("u") < 0, faces.has("up"), name);
            assertEquals(sides.indexOf("l") < 0, faces.has("west"), name);
            assertEquals(sides.indexOf("r") < 0, faces.has("east"), name);
        }
    }

    @Test
    public void joinedScreensDrawTheFrameOnlyAroundThePicture() throws IOException {
        BufferedImage frame = ImageIO.read(ASSETS.resolve("textures/block/transparent_screen_frame.png").toFile());
        for (int i = 0; i < 16; i++) {
            boolean up = (i & 1) != 0;
            boolean down = (i & 2) != 0;
            boolean first = (i & 4) != 0;
            boolean last = (i & 8) != 0;
            int x = i % 4 * 16;
            int y = i / 4 * 16;
            assertEquals(!up, frame.getRGB(x + 8, y) >>> 24 != 0, "top edge of " + i);
            assertEquals(!first, frame.getRGB(x, y + 8) >>> 24 != 0, "first edge of " + i);
            assertEquals(!last, frame.getRGB(x + 15, y + 8) >>> 24 != 0, "last edge of " + i);
            assertEquals(down && !first, frame.getRGB(x, y + 15) >>> 24 != 0, "bottom of " + i);
            assertEquals(0, frame.getRGB(x + 8, y + 8) >>> 24, "the glass of " + i + " must stay clear");
        }
    }

    @Test
    public void tubeModelsGlowAtTheRadioPort() throws IOException {
        for (Map.Entry<String, String> entry : TUBE_MODELS.entrySet()) {
            JsonObject model = model("radio_tube/" + entry.getKey());
            JsonObject glass = model("radio_tube/" + entry.getKey() + "_glass");
            assertEquals("minecraft:cutout", model.get("render_type").getAsString());
            assertEquals("minecraft:translucent", glass.get("render_type").getAsString());
            assertNotNull(element(glass, "tube_bulb"));
            assertNotNull(element(glass, "tube_dome"));
            JsonObject core = element(model, "tube_core");
            assertNotNull(core, entry.getKey());
            assertEquals(15, core.getAsJsonObject("neoforge_data").get("block_light").getAsInt());
            LinkPorts.Port port = LinkPorts.portOf(entry.getValue());
            assertVec(port.tubePixels(), center(core), entry.getKey());
            assertNoTouchingFaces(model, glass, entry.getKey());
            JsonObject pin = element(model, "tube_pin");
            Vec3 normal = port.normal();
            Vec3 pinBase = outerFace(pin, normal.scale(-1));
            assertVec(port.pixels(), pinBase, entry.getKey() + " pin");
        }
    }

    @Test
    public void blockstatesShowATubeForEveryVariant() throws IOException {
        for (String block : TUBE_BLOCKS) {
            JsonObject state = read(ASSETS.resolve("blockstates/" + block + ".json"));
            JsonArray parts = state.getAsJsonArray("multipart");
            assertNotNull(parts, block + " must be multipart");
            Set<String> base = new HashSet<>();
            Set<String> tubes = new HashSet<>();
            for (JsonElement e : parts) {
                JsonObject part = e.getAsJsonObject();
                JsonObject when = part.getAsJsonObject("when").deepCopy();
                JsonObject apply = part.getAsJsonObject("apply");
                String model = apply.get("model").getAsString();
                assertTrue(Files.exists(ASSETS.resolve("models/" + model.substring(model.indexOf(':') + 1) + ".json")), model);
                boolean tube = when.has("tube");
                if (tube) {
                    assertEquals("true", when.get("tube").getAsString());
                    assertTrue(model.startsWith("radiologistics:block/radio_tube/"), block + " " + model);
                    when.remove("tube");
                    withoutJoints(when);
                    tubes.add(when + "|" + apply.get("x") + "|" + apply.get("y"));
                } else {
                    assertFalse(model.contains("radio_tube"), block);
                    withoutJoints(when);
                    if (!model.endsWith("antenna_middle") && !model.endsWith("antenna_top") && !model.endsWith("antenna_stem")) {
                        base.add(when + "|" + apply.get("x") + "|" + apply.get("y"));
                    }
                }
            }
            assertFalse(tubes.isEmpty(), block);
            assertEquals(base, tubes, block);
            assertEquals(glassParts(parts), solidTubeParts(parts), block + " glass parts");
        }
    }

    private static void withoutJoints(JsonObject when) {
        for (String side : List.of("up", "down", "left", "right")) {
            when.remove(side);
        }
    }

    private static int glassParts(JsonArray parts) {
        int count = 0;
        for (JsonElement e : parts) {
            if (e.getAsJsonObject().getAsJsonObject("apply").get("model").getAsString().endsWith("_glass")) {
                count++;
            }
        }
        return count;
    }

    private static int solidTubeParts(JsonArray parts) {
        int count = 0;
        for (JsonElement e : parts) {
            String model = e.getAsJsonObject().getAsJsonObject("apply").get("model").getAsString();
            if (model.contains("radio_tube/") && !model.endsWith("_glass")) {
                count++;
            }
        }
        return count;
    }

    private static Vec3 normal(LinkPorts.Port port) {
        return port.normal();
    }

    private static void assertNoTouchingFaces(JsonObject solid, JsonObject glass, String what) {
        List<JsonObject> all = new java.util.ArrayList<>();
        for (JsonObject model : List.of(solid, glass)) {
            for (JsonElement e : model.getAsJsonArray("elements")) {
                all.add(e.getAsJsonObject());
            }
        }
        String[] faces = {"west", "down", "north", "east", "up", "south"};
        for (JsonObject a : all) {
            for (JsonObject b : all) {
                if (a == b) {
                    continue;
                }
                double[] af = vec(a, "from");
                double[] at = vec(a, "to");
                double[] bf = vec(b, "from");
                double[] bt = vec(b, "to");
                for (int axis = 0; axis < 3; axis++) {
                    for (int side = 0; side < 2; side++) {
                        double plane = side == 0 ? af[axis] : at[axis];
                        String faceA = faces[axis + side * 3];
                        if (!a.getAsJsonObject("faces").has(faceA)) {
                            continue;
                        }
                        for (int sideB = 0; sideB < 2; sideB++) {
                            double planeB = sideB == 0 ? bf[axis] : bt[axis];
                            String faceB = faces[axis + sideB * 3];
                            if (Math.abs(plane - planeB) > 1.0E-6 || !b.getAsJsonObject("faces").has(faceB)) {
                                continue;
                            }
                            boolean overlap = true;
                            for (int o = 0; o < 3; o++) {
                                if (o != axis && (Math.min(at[o], bt[o]) - Math.max(af[o], bf[o]) <= 1.0E-6)) {
                                    overlap = false;
                                }
                            }
                            assertFalse(overlap, what + ": " + a.get("name") + " " + faceA + " flickers against " + b.get("name") + " " + faceB);
                        }
                    }
                }
            }
        }
    }

    @Test
    public void brokenModulesGiveTheTubeBack() throws IOException {
        for (String block : TUBE_BLOCKS) {
            JsonObject table = read(LOOT.resolve(block + ".json"));
            boolean found = false;
            for (JsonElement e : table.getAsJsonArray("pools")) {
                JsonObject pool = e.getAsJsonObject();
                if (!pool.toString().contains("radiologistics:vacuum_tube")) {
                    continue;
                }
                for (JsonElement c : pool.getAsJsonArray("conditions")) {
                    JsonObject condition = c.getAsJsonObject();
                    if (condition.get("condition").getAsString().equals("minecraft:block_state_property")) {
                        assertEquals("radiologistics:" + block, condition.get("block").getAsString());
                        assertEquals("true", condition.getAsJsonObject("properties").get("tube").getAsString());
                        found = true;
                    }
                }
            }
            assertTrue(found, block + " does not drop its tube");
        }
    }

    private static BlockState slot(boolean tube) {
        BlockState state = mock(BlockState.class);
        when(state.hasProperty(PortSocket.TUBE)).thenReturn(true);
        when(state.getValue(PortSocket.TUBE)).thenReturn(tube);
        return state;
    }

    @Test
    public void aSlotHoldsEitherATubeOrCables() {
        assertFalse(PortSocket.canUseCable(slot(true)), "a cable must not go into a slot that holds a tube");
        assertTrue(PortSocket.canUseCable(slot(false)));
        assertTrue(PortSocket.canUseRadio(slot(true)));
        BlockState foreign = mock(BlockState.class);
        when(foreign.hasProperty(PortSocket.TUBE)).thenReturn(false);
        assertTrue(PortSocket.canUseCable(foreign));
    }

    @Test
    public void bannerAnimatesOnlyWhileHovered() {
        BannerClock clock = new BannerClock(16, 100);
        assertEquals(0, clock.advance(false, 5000));
        assertEquals(3, clock.advance(true, 350));
        assertEquals(5, clock.advance(true, 200));
        assertEquals(5, clock.advance(false, 1000));
        assertEquals(5, clock.advance(false, 30));
        assertEquals(6, clock.advance(true, 100));
        assertEquals(2, clock.advance(true, 1200));
    }

    @Test
    public void bannerRowIsReservedAndTextureMatchesTheSlotGrid() throws IOException {
        List<String> items = ModCreativeModeTabs.withBannerRow(List.of("computer", "cable"), "");
        assertEquals(ModCreativeModeTabs.BANNER_ROW_WIDTH + 2, items.size());
        for (int i = 0; i < ModCreativeModeTabs.BANNER_ROW_WIDTH; i++) {
            assertEquals("", items.get(i));
        }
        assertEquals(List.of("computer", "cable"), items.subList(ModCreativeModeTabs.BANNER_ROW_WIDTH, items.size()));
        BufferedImage banner = ImageIO.read(ASSETS.resolve("textures/gui/creative_banner.png").toFile());
        assertEquals(162, banner.getWidth());
        assertEquals(18 * 16, banner.getHeight());
        for (int frame = 0; frame < 16; frame++) {
            int top = frame * 18;
            assertEquals(0xFF373737, banner.getRGB(0, top));
            assertEquals(0xFF373737, banner.getRGB(80, top));
            assertEquals(0xFF8B8B8B, banner.getRGB(161, top));
            assertEquals(0xFF8B8B8B, banner.getRGB(0, top + 17));
            assertEquals(0xFFFFFFFF, banner.getRGB(80, top + 17));
            assertEquals(0xFFFFFFFF, banner.getRGB(161, top + 9));
        }
        String mixins = Files.readString(Paths.get("src/main/resources/radiologistics.mixins.json"), StandardCharsets.UTF_8);
        JsonArray client = JsonParser.parseString(mixins).getAsJsonObject().getAsJsonArray("client");
        assertTrue(client.toString().contains("CreativeModeTabMixin"));
        assertFalse(Files.exists(ASSETS.resolve("textures/gui/sprites/creative_banner.png")));
    }
}
