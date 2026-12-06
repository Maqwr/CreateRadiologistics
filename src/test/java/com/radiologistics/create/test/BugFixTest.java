package com.radiologistics.create.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.radiologistics.create.block.MainComputerBlockEntity;
import com.radiologistics.create.block.BlockstateRotation;
import com.radiologistics.create.block.SmartOpticalSensorBlockEntity;
import com.radiologistics.create.node.EvaluationContext;
import com.radiologistics.create.node.NodeGraph;
import com.radiologistics.create.node.nodes.NumberViewerNode;
import com.radiologistics.create.node.nodes.SetVariableNode;
import com.radiologistics.create.node.nodes.VariableNode;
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
}
