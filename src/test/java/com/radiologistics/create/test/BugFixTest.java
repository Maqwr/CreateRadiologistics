package com.radiologistics.create.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.radiologistics.create.block.MainComputerBlockEntity;
import com.radiologistics.create.block.BlockstateRotation;
import com.radiologistics.create.block.SmartOpticalSensorBlockEntity;
import com.radiologistics.create.node.CanvasPlacement;
import com.radiologistics.create.node.EvaluationContext;
import com.radiologistics.create.node.NodeGraph;
import com.radiologistics.create.node.NodePortDocs;
import com.radiologistics.create.node.nodes.JammerNode;
import com.radiologistics.create.node.nodes.NumberViewerNode;
import com.radiologistics.create.node.nodes.SetVariableNode;
import com.radiologistics.create.node.nodes.VariableNode;
import com.radiologistics.create.radio.RadioNetworkManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class BugFixTest {

    @Test
    public void radioTransmitterKeyUsesSameRotationAsBlockModel() throws Exception {
        JsonObject variants;
        try (InputStreamReader reader = new InputStreamReader(
                BugFixTest.class.getResourceAsStream("/assets/radiologistics/blockstates/radio_transmitter.json"), StandardCharsets.UTF_8)) {
            variants = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("variants");
        }
        for (Direction facing : Direction.values()) {
            JsonObject variant = variants.getAsJsonObject("facing=" + facing.getSerializedName());
            int x = variant.has("x") ? variant.get("x").getAsInt() : 0;
            int y = variant.has("y") ? variant.get("y").getAsInt() : 0;
            int[] rot = BlockstateRotation.ofFacing(facing);
            assertEquals(x, rot[0], "x rotation for " + facing);
            assertEquals(y, rot[1], "y rotation for " + facing);

            Quaternionf q = new Quaternionf()
                    .rotateY((float) Math.toRadians(-rot[1]))
                    .rotateX((float) Math.toRadians(-rot[0]));
            Vector3f up = q.transform(new Vector3f(0, 1, 0));
            assertEquals(facing.getStepX(), up.x, 1e-5, "top of key points along facing for " + facing);
            assertEquals(facing.getStepY(), up.y, 1e-5, "top of key points along facing for " + facing);
            assertEquals(facing.getStepZ(), up.z, 1e-5, "top of key points along facing for " + facing);
        }
    }

    @Test
    public void computerDoesNotHijackOutgoingDisplayLinks() {
        BlockPos computer = new BlockPos(0, 64, 0);
        BlockPos link = new BlockPos(1, 64, 0);
        BlockPos tank = new BlockPos(2, 64, 0);
        BlockPos nixie = new BlockPos(40, 64, 40);
        java.util.function.Predicate<BlockPos> nixieIsTarget = pos -> pos.equals(nixie);

        assertTrue(MainComputerBlockEntity.isOutputDisplayLink(computer, computer));
        assertFalse(MainComputerBlockEntity.isOutputDisplayLink(computer, tank));
        assertFalse(MainComputerBlockEntity.isOutputDisplayLink(computer, null));

        assertFalse(MainComputerBlockEntity.shouldClaimDisplayLink(computer, link, computer, nixie, nixieIsTarget));
        assertFalse(MainComputerBlockEntity.shouldClaimDisplayLink(computer, link, computer, link, nixieIsTarget));
        assertFalse(MainComputerBlockEntity.shouldClaimDisplayLink(computer, link, computer, computer, nixieIsTarget));
        assertTrue(MainComputerBlockEntity.shouldClaimDisplayLink(computer, link, tank, computer, nixieIsTarget));
        assertTrue(MainComputerBlockEntity.shouldClaimDisplayLink(computer, link, tank, link, nixieIsTarget));
        assertTrue(MainComputerBlockEntity.shouldClaimDisplayLink(computer, link, tank, null, nixieIsTarget));
        assertFalse(MainComputerBlockEntity.shouldClaimDisplayLink(computer, link, tank, nixie, nixieIsTarget));
        assertTrue(MainComputerBlockEntity.shouldClaimDisplayLink(computer, link, tank, new BlockPos(9, 9, 9), nixieIsTarget));
    }

    private static NumberViewerNode buildVariablePair(NodeGraph graph, String setId, String getId, String viewId, String var) {
        SetVariableNode set = new SetVariableNode(setId, 0, 0);
        set.setVariableName(var);
        graph.addNode(set);
        VariableNode get = new VariableNode(getId, 0, 0);
        get.setVariableName(var);
        graph.addNode(get);
        NumberViewerNode view = new NumberViewerNode(viewId, 0, 0);
        graph.addNode(view);
        graph.addLink(getId, "value", viewId, "value");
        graph.getVariables().put(var, "0");
        return view;
    }

    @Test
    public void getVariableAlwaysReturnsPreviousTickValueRegardlessOfNodeOrder() {
        String[][] ids = {
            {"set_x", "get_x", "view_x"}, {"a", "zz", "m"}, {"zy", "b", "c"}, {"n1", "n2", "n3"},
            {"q", "p", "r"}, {"y_set", "y_get", "y_view"}, {"0", "9", "5"}, {"set", "get", "view"}
        };
        java.util.Set<String> unique = new java.util.HashSet<>();
        for (String[] row : ids) for (String id : row) assertTrue(unique.add(id), "duplicate id " + id);
        NodeGraph graph = new NodeGraph();
        NumberViewerNode[] views = new NumberViewerNode[ids.length];
        SetVariableNode[] sets = new SetVariableNode[ids.length];
        for (int i = 0; i < ids.length; i++) {
            views[i] = buildVariablePair(graph, ids[i][0], ids[i][1], ids[i][2], "v" + i);
            sets[i] = (SetVariableNode) graph.getNodes().get(ids[i][0]);
        }

        Level level = mock(Level.class);
        EvaluationContext ctx = new EvaluationContext(level, BlockPos.ZERO, null, graph);

        when(level.getGameTime()).thenReturn(1L);
        for (SetVariableNode s : sets) s.getDefaultPortValues().put("value", "5");
        graph.evaluate(ctx);
        for (NumberViewerNode v : views) assertEquals(0.0, v.getLastValue(), 1e-12);

        for (SetVariableNode s : sets) s.getDefaultPortValues().put("value", "6");
        graph.evaluate(ctx);
        for (NumberViewerNode v : views) assertEquals(0.0, v.getLastValue(), 1e-12);

        when(level.getGameTime()).thenReturn(2L);
        for (SetVariableNode s : sets) s.getDefaultPortValues().put("value", "7");
        graph.evaluate(ctx);
        for (NumberViewerNode v : views) assertEquals(6.0, v.getLastValue(), 1e-12);
        for (int i = 0; i < ids.length; i++) assertEquals(7L, graph.getVariables().get("v" + i));

        when(level.getGameTime()).thenReturn(3L);
        graph.evaluate(ctx);
        for (NumberViewerNode v : views) assertEquals(7.0, v.getLastValue(), 1e-12);
    }

    @Test
    public void getVariableWithoutLevelSeesPreviousPass() {
        NodeGraph graph = new NodeGraph();
        NumberViewerNode view = buildVariablePair(graph, "s", "g", "v", "speed");
        SetVariableNode set = (SetVariableNode) graph.getNodes().get("s");
        EvaluationContext ctx = new EvaluationContext(null, null, null, graph);
        set.getDefaultPortValues().put("value", "5");
        graph.evaluate(ctx);
        assertEquals(0.0, view.getLastValue(), 1e-12);
        assertEquals(5L, graph.getVariables().get("speed"));
        graph.evaluate(ctx);
        assertEquals(5.0, view.getLastValue(), 1e-12);
    }

    private static LevelReader loadedSquare(int radius) {
        LevelReader level = mock(LevelReader.class);
        when(level.hasChunk(anyInt(), anyInt())).thenAnswer(inv -> {
            int cx = inv.getArgument(0);
            int cz = inv.getArgument(1);
            return Math.abs(cx) <= radius && Math.abs(cz) <= radius;
        });
        return level;
    }

    @Test
    public void opticalSensorRayStopsAtUnloadedChunks() {
        LevelReader level = loadedSquare(2);
        Vec3 start = new Vec3(8.5, 64, 8.5);
        assertEquals(48 - 8.5 - 0.01, SmartOpticalSensorBlockEntity.loadedRayLength(level, start, start.add(500, 0, 0)), 1e-9);
        assertEquals(8.5 + 32 - 0.01, SmartOpticalSensorBlockEntity.loadedRayLength(level, start, start.add(-500, 0, 0)), 1e-9);
        Vec3 inside = new Vec3(30, 64, 10);
        assertEquals(start.distanceTo(inside), SmartOpticalSensorBlockEntity.loadedRayLength(level, start, inside), 1e-9);
        assertEquals(500.0, SmartOpticalSensorBlockEntity.loadedRayLength(level, start, start.add(0, 500, 0)), 1e-9);
        double diagonal = SmartOpticalSensorBlockEntity.loadedRayLength(level, new Vec3(8, 64, 8), new Vec3(8 + 400, 64, 8 + 400));
        assertEquals(40 * Math.sqrt(2) - 0.01, diagonal, 1e-6);
        assertEquals(0.0, SmartOpticalSensorBlockEntity.loadedRayLength(level, new Vec3(100, 64, 0), new Vec3(200, 64, 0)), 1e-12);
        assertEquals(0.0, SmartOpticalSensorBlockEntity.loadedRayLength(null, start, inside), 1e-12);

        LevelReader nothing = mock(LevelReader.class);
        when(nothing.hasChunk(anyInt(), anyInt())).thenReturn(true);
        assertEquals(500.0, SmartOpticalSensorBlockEntity.loadedRayLength(nothing, start, start.add(300, 0, 400)), 1e-9);
    }

    public static class OldVideoSource {
        public String getVideoFrameBuilder(float partial, CharSequence buffer, int light) { return "old " + partial + " " + buffer + " " + light; }
    }

    public static class NewVideoSource {
        public String getVideoFrameBuilder(Object tv, float partial, CharSequence buffer, int light) { return "new " + (tv == null) + " " + partial + " " + buffer + " " + light; }
    }

    public static class PrimitiveLeadSource {
        public String getVideoFrameBuilder(int tv, float partial, CharSequence buffer, int light) { return "bad"; }
    }

    public static class Pose {
        public String getGlobalPosition(float partial) { return "tick " + partial; }
        public String getZoomLevel() { return "plain"; }
    }

    @Test
    public void vistaFrameBuilderWorksWithOldAndNewSignatures() throws Exception {
        java.lang.reflect.Method old = com.radiologistics.create.compat.ReflectionCompat.findMethodWithOptionalLeadingParam(
                OldVideoSource.class, "getVideoFrameBuilder", float.class, String.class, int.class);
        assertNotNull(old);
        assertEquals("old 0.5 buf 7", com.radiologistics.create.compat.ReflectionCompat.invokeWithOptionalLeadingParam(old, new OldVideoSource(), 0.5f, "buf", 7));

        java.lang.reflect.Method neu = com.radiologistics.create.compat.ReflectionCompat.findMethodWithOptionalLeadingParam(
                NewVideoSource.class, "getVideoFrameBuilder", float.class, String.class, int.class);
        assertNotNull(neu);
        assertEquals(4, neu.getParameterCount());
        assertEquals("new true 0.5 buf 7", com.radiologistics.create.compat.ReflectionCompat.invokeWithOptionalLeadingParam(neu, new NewVideoSource(), 0.5f, "buf", 7));

        assertNull(com.radiologistics.create.compat.ReflectionCompat.findMethodWithOptionalLeadingParam(
                PrimitiveLeadSource.class, "getVideoFrameBuilder", float.class, String.class, int.class));
        assertNull(com.radiologistics.create.compat.ReflectionCompat.findMethodWithOptionalLeadingParam(
                OldVideoSource.class, "getVideoFrameBuilder", float.class, int.class));
        assertNull(com.radiologistics.create.compat.ReflectionCompat.findMethodWithOptionalLeadingParam(
                null, "getVideoFrameBuilder", float.class));

        assertEquals("tick 0.25", com.radiologistics.create.compat.ReflectionCompat.invokePartialTickGetter(new Pose(), "getGlobalPosition", 0.25f));
        assertEquals("plain", com.radiologistics.create.compat.ReflectionCompat.invokePartialTickGetter(new Pose(), "getZoomLevel", 0.25f));
    }

    @Test
    public void bundledVistaVideoSourceSignatureIsFound() throws Exception {
        Class<?> videoSource;
        Class<?> vec2i;
        Class<?> anim;
        try {
            ClassLoader loader = BugFixTest.class.getClassLoader();
            videoSource = Class.forName("net.mehvahdjukaar.vista.client.video_source.IVideoSource", false, loader);
            vec2i = Class.forName("net.mehvahdjukaar.moonlight.api.util.math.Vec2i", false, loader);
            anim = Class.forName("net.mehvahdjukaar.vista.common.tv.IntAnimationState", false, loader);
        } catch (Throwable t) {
            org.junit.jupiter.api.Assumptions.assumeTrue(false, "Vista is not on the test classpath");
            return;
        }
        java.lang.reflect.Method m = com.radiologistics.create.compat.ReflectionCompat.findMethodWithOptionalLeadingParam(
                videoSource, "getVideoFrameBuilder",
                float.class, net.minecraft.client.renderer.MultiBufferSource.class, boolean.class, vec2i, vec2i,
                int.class, boolean.class, anim, anim, boolean.class);
        assertNotNull(m);
    }

    private static net.minecraft.nbt.CompoundTag blockEntity(String id) {
        net.minecraft.nbt.CompoundTag be = new net.minecraft.nbt.CompoundTag();
        be.putString("id", id);
        be.putInt("x", id.length());
        return be;
    }

    @Test
    public void toolgunSeesServoBearingAsSwivelBearingOnlyDuringRemap() {
        net.minecraft.nbt.CompoundTag plot = new net.minecraft.nbt.CompoundTag();
        net.minecraft.nbt.CompoundTag chunks = new net.minecraft.nbt.CompoundTag();
        net.minecraft.nbt.ListTag first = new net.minecraft.nbt.ListTag();
        first.add(blockEntity("radiologistics:servo_bearing"));
        first.add(blockEntity("simulated:swivel_bearing"));
        first.add(blockEntity("create:belt"));
        net.minecraft.nbt.ListTag second = new net.minecraft.nbt.ListTag();
        second.add(blockEntity("radiologistics:servo_bearing_plate"));
        net.minecraft.nbt.CompoundTag c1 = new net.minecraft.nbt.CompoundTag();
        c1.put("block_entities", first);
        net.minecraft.nbt.CompoundTag c2 = new net.minecraft.nbt.CompoundTag();
        c2.put("block_entities", second);
        chunks.put("0,0", c1);
        chunks.put("1,0", c2);
        plot.put("chunks", chunks);
        net.minecraft.nbt.CompoundTag original = plot.copy();

        assertSame(plot, com.radiologistics.create.compat.ToolgunBlueprintCompat.disguise(plot));
        assertEquals("simulated:swivel_bearing", first.getCompound(0).getString("id"));
        assertEquals("simulated:swivel_bearing", first.getCompound(1).getString("id"));
        assertEquals("create:belt", first.getCompound(2).getString("id"));
        assertEquals("simulated:swivel_bearing_link_block", second.getCompound(0).getString("id"));
        assertFalse(first.getCompound(1).contains(com.radiologistics.create.compat.ToolgunBlueprintCompat.ORIGINAL_ID_TAG));

        com.radiologistics.create.compat.ToolgunBlueprintCompat.disguise(plot);
        assertEquals("radiologistics:servo_bearing", first.getCompound(0).getString(com.radiologistics.create.compat.ToolgunBlueprintCompat.ORIGINAL_ID_TAG));

        assertSame(plot, com.radiologistics.create.compat.ToolgunBlueprintCompat.restore(plot));
        assertEquals(original, plot);

        assertNull(com.radiologistics.create.compat.ToolgunBlueprintCompat.disguise(null));
        net.minecraft.nbt.CompoundTag empty = new net.minecraft.nbt.CompoundTag();
        assertEquals(new net.minecraft.nbt.CompoundTag(), com.radiologistics.create.compat.ToolgunBlueprintCompat.restore(empty));

        assertTrue(com.radiologistics.create.compat.ToolgunBlueprintCompat.idEquals("radiologistics:servo_bearing_plate", "simulated:swivel_bearing_link_block"));
        assertTrue(com.radiologistics.create.compat.ToolgunBlueprintCompat.idEquals("simulated:swivel_bearing_link_block", "simulated:swivel_bearing_link_block"));
        assertTrue(com.radiologistics.create.compat.ToolgunBlueprintCompat.idEquals("offroad:wheel_mount", "offroad:wheel_mount"));
        assertFalse(com.radiologistics.create.compat.ToolgunBlueprintCompat.idEquals("radiologistics:servo_bearing_plate", "offroad:wheel_mount"));
        assertFalse(com.radiologistics.create.compat.ToolgunBlueprintCompat.idEquals("radiologistics:servo_bearing", "simulated:swivel_bearing_link_block"));
        assertFalse(com.radiologistics.create.compat.ToolgunBlueprintCompat.idEquals(null, "simulated:swivel_bearing"));
    }

    @Test
    public void servoBearingHasRecipeOnlyWithSimulated() throws Exception {
        var stream = BugFixTest.class.getResourceAsStream("/data/radiologistics/recipe/servo_bearing.json");
        assertNotNull(stream, "servo_bearing recipe exists");
        JsonObject recipe;
        try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            recipe = JsonParser.parseReader(reader).getAsJsonObject();
        }
        assertEquals("radiologistics:servo_bearing", recipe.getAsJsonObject("result").get("id").getAsString());
        JsonObject condition = recipe.getAsJsonArray("neoforge:conditions").get(0).getAsJsonObject();
        assertEquals("neoforge:mod_loaded", condition.get("type").getAsString());
        assertEquals("simulated", condition.get("modid").getAsString());

        String pattern = String.join("", recipe.getAsJsonArray("pattern").asList().stream().map(e -> e.getAsString()).toList());
        JsonObject key = recipe.getAsJsonObject("key");
        for (char c : pattern.replace(" ", "").toCharArray()) {
            assertTrue(key.has(String.valueOf(c)), "pattern symbol " + c + " has an ingredient");
        }
        assertEquals("simulated:swivel_bearing", key.getAsJsonObject("S").get("item").getAsString());
    }

    @Test
    public void radarNameFilterPicksNamedContacts() {
        com.radiologistics.create.node.nodes.DetectedObjectsNode node =
                new com.radiologistics.create.node.nodes.DetectedObjectsNode("radar", 0, 0);
        assertEquals(java.util.List.of("index", "name"), node.getInputPorts());
        assertEquals(java.util.List.of("x", "y", "z", "name", "count"), node.getOutputPorts());

        assertTrue(com.radiologistics.create.compat.RadarIntegration.isShipType("Sable:ship"));
        assertFalse(com.radiologistics.create.compat.RadarIntegration.isShipType("minecraft:pig"));
        assertEquals("Ship", com.radiologistics.create.compat.RadarIntegration.prettyTypeName("Sable:ship"));
        assertEquals("Iron Golem", com.radiologistics.create.compat.RadarIntegration.prettyTypeName("minecraft:iron_golem"));

        assertTrue(com.radiologistics.create.compat.RadarIntegration.matchesName("Ship", ""));
        assertTrue(com.radiologistics.create.compat.RadarIntegration.matchesName("Ship", null));
        assertTrue(com.radiologistics.create.compat.RadarIntegration.matchesName("Sky Base", " sky base "));
        assertFalse(com.radiologistics.create.compat.RadarIntegration.matchesName("Sky Base 2", "Sky Base"));
        assertFalse(com.radiologistics.create.compat.RadarIntegration.matchesName(null, "Sky Base"));

        java.util.List<com.radiologistics.create.compat.RadarIntegration.TargetInfo> contacts = java.util.List.of(
                new com.radiologistics.create.compat.RadarIntegration.TargetInfo(1, 2, 3, "Ship"),
                new com.radiologistics.create.compat.RadarIntegration.TargetInfo(4, 5, 6, "Sky Base"),
                new com.radiologistics.create.compat.RadarIntegration.TargetInfo(7, 8, 9, "Pig"),
                new com.radiologistics.create.compat.RadarIntegration.TargetInfo(10, 11, 12, "SKY BASE"));
        java.util.List<com.radiologistics.create.compat.RadarIntegration.TargetInfo> named =
                com.radiologistics.create.compat.RadarIntegration.filterByName(contacts, "Sky Base");
        assertEquals(2, named.size());
        assertEquals(4.0, named.get(0).x(), 1e-9);
        assertEquals(10.0, named.get(1).x(), 1e-9);
        assertSame(contacts, com.radiologistics.create.compat.RadarIntegration.filterByName(contacts, " "));
        assertTrue(com.radiologistics.create.compat.RadarIntegration.filterByName(contacts, "Carrier").isEmpty());
    }

    @Test
    public void radioChannelsAreWholeNumbersFrom0To255() {
        String[][] cases = {{"7", "7"}, {"7.0", "7"}, {"8.9", "8"}, {" 12 ", "12"}, {"255", "255"}, {"256", "255"}, {"99999999999", "255"},
                {"-3", "0"}, {"", "0"}, {"NaN", "0"}, {"channel 7", "7"}, {"alarm", "0"}};
        for (String[] c : cases) {
            assertEquals(c[1], RadioNetworkManager.sanitizeChannel(c[0]), "channel '" + c[0] + "'");
        }
        assertEquals("0", RadioNetworkManager.sanitizeChannel(null));
    }

    private static int[] jammed(int jammers, Object start, Object end) {
        Level level = mock(Level.class);
        MainComputerBlockEntity computer = mock(MainComputerBlockEntity.class);
        when(computer.getJammers()).thenReturn(java.util.Collections.nCopies(jammers, BlockPos.ZERO));
        int[] range = new int[2];
        org.mockito.Mockito.doAnswer(call -> {
            range[0] = call.getArgument(0);
            range[1] = call.getArgument(1);
            return null;
        }).when(computer).addActiveJammedRange(anyInt(), anyInt());
        new JammerNode("jam", 0, 0).evaluate("", java.util.Map.of("start", start, "end", end, "event", true),
                new EvaluationContext(level, BlockPos.ZERO, computer, new NodeGraph()));
        return range;
    }

    @Test
    public void jammerCountsChannelsLikeTheReceivers() {
        assertArrayEquals(new int[]{0, 24}, jammed(1, 0.0, 24.0));
        assertArrayEquals(new int[]{5, 9}, jammed(1, "9.0", "5.0"));
        assertArrayEquals(new int[]{0, 24}, jammed(1, 0, 255));
        assertArrayEquals(new int[]{0, 49}, jammed(2, 0, 255));
        assertArrayEquals(new int[]{7, 8}, jammed(1, "7.9", 8.4));
    }

    @Test
    public void channelInputsShowTheirRange() {
        for (String[] port : new String[][]{{"signal", "channel"}, {"antenna_output", "channel"}, {"jammer", "start"}, {"jammer", "end"}}) {
            assertEquals("0-255", NodePortDocs.inputRange(port[0], port[1]));
            for (String lang : new String[]{"en_us", "uk_ua", "ru_ru"}) {
                assertTrue(NodePortDocs.getDoc(port[0], port[1], false, lang).dataType().contains("0 .. 255"), port[0] + " " + port[1] + " " + lang);
            }
        }
        assertEquals("", NodePortDocs.inputRange("antenna_output", "message"));
        assertEquals("", NodePortDocs.inputRange("jammer", "event"));
    }

    @Test
    public void importedSchemesDoNotCoverEachOther() {
        java.util.List<CanvasPlacement.Box> occupied = new java.util.ArrayList<>();
        CanvasPlacement.Box wanted = new CanvasPlacement.Box(2560, 1600, 1090, 400);
        assertEquals(wanted, CanvasPlacement.place(wanted, occupied), "the first scheme lands in the middle");
        for (int i = 0; i < 12; i++) {
            CanvasPlacement.Box placed = CanvasPlacement.place(wanted, occupied);
            for (CanvasPlacement.Box other : occupied) {
                assertTrue(placed.x() >= other.x() + other.w() || other.x() >= placed.x() + placed.w()
                        || placed.y() >= other.y() + other.h() || other.y() >= placed.y() + placed.h(), "scheme " + i + " covers another one");
            }
            assertTrue(placed.x() >= 0 && placed.y() >= 0 && placed.x() + placed.w() <= CanvasPlacement.CANVAS_W
                    && placed.y() + placed.h() <= CanvasPlacement.CANVAS_H, "scheme " + i + " stays on the canvas");
            occupied.add(placed);
        }
        assertEquals(new CanvasPlacement.Box(10, 20, 330, 90), CanvasPlacement.bounds(java.util.List.of(
                new CanvasPlacement.Box(10, 60, 130, 50), new CanvasPlacement.Box(210, 20, 130, 60))));
    }

    @Test
    public void nodeCaptionSurvivesSaveAndLoad() {
        NodeGraph graph = new NodeGraph();
        com.radiologistics.create.node.AlgoNode add = com.radiologistics.create.node.AlgoNode.createNode("add", "sum", 10, 20);
        add.setLabel("  Distance to target  ");
        graph.addNode(add);
        graph.addNode(com.radiologistics.create.node.AlgoNode.createNode("number", "plain", 0, 0));

        net.minecraft.nbt.CompoundTag saved = graph.toNBT();
        NodeGraph loaded = new NodeGraph();
        loaded.loadNBT(saved);

        assertEquals("Distance to target", loaded.getNodes().get("sum").getLabel());
        assertEquals("", loaded.getNodes().get("plain").getLabel());
        net.minecraft.nbt.ListTag nodes = saved.getList("nodes", 10);
        for (int i = 0; i < nodes.size(); i++) {
            net.minecraft.nbt.CompoundTag tag = nodes.getCompound(i);
            assertEquals(tag.getString("id").equals("sum"), tag.contains("label"), "only captioned nodes store a label");
        }

        add.setLabel("a\nb\u0007" + "x".repeat(100));
        assertEquals("ab" + "x".repeat(com.radiologistics.create.node.AlgoNode.MAX_LABEL_LENGTH - 2), add.getLabel());
    }

    @Test
    @SuppressWarnings("unchecked")
    void jammerDoesNotJamItsOwnComputerLinks() {
        net.minecraft.resources.ResourceKey<Level> dimension = mock(net.minecraft.resources.ResourceKey.class);
        Level level = mock(Level.class);
        when(level.dimension()).thenReturn(dimension);
        MainComputerBlockEntity jamming = mock(MainComputerBlockEntity.class);
        when(jamming.getLevel()).thenReturn(level);
        when(jamming.isModuleConnected("jammer")).thenReturn(true);
        when(jamming.getJammers()).thenReturn(java.util.List.of(new BlockPos(0, 64, 0)));
        when(jamming.getActiveJammedRanges()).thenReturn(java.util.List.<int[]>of(new int[]{0, 24}));
        MainComputerBlockEntity other = mock(MainComputerBlockEntity.class);
        com.radiologistics.create.radio.RadioNetworkManager.activeComputers.clear();
        com.radiologistics.create.radio.RadioNetworkManager.activeComputers.add(jamming);
        try {
            BlockPos lever = new BlockPos(3, 64, 2);
            assertTrue(com.radiologistics.create.radio.RadioNetworkManager.isRedstoneLinkJammedAt(level, lever));
            assertTrue(com.radiologistics.create.radio.RadioNetworkManager.isRedstoneLinkJammedAt(level, lever, other));
            assertFalse(com.radiologistics.create.radio.RadioNetworkManager.isRedstoneLinkJammedAt(level, lever, jamming));
            assertFalse(com.radiologistics.create.radio.RadioNetworkManager.isRedstoneLinkJammedAt(level, new BlockPos(200, 64, 0)));
        } finally {
            com.radiologistics.create.radio.RadioNetworkManager.activeComputers.clear();
        }
    }
}
