package com.radiologistics.create.test;

import com.radiologistics.create.block.MainComputerBlockEntity;
import com.radiologistics.create.node.AlgoNode;
import com.radiologistics.create.node.EvaluationContext;
import com.radiologistics.create.node.NodeGraph;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class NodeCatalogTest {
    private static final Set<String> NEED_ITEM_STACKS = Set.of("camera", "camera_screen");

    static Set<String> allTypes() throws IOException {
        String source = Files.readString(Path.of("src/main/java/com/radiologistics/create/node/AlgoNode.java"), StandardCharsets.UTF_8);
        int start = source.indexOf("createNode(String type");
        assertTrue(start >= 0);
        Set<String> types = new LinkedHashSet<>();
        Matcher m = Pattern.compile("case ((?:\"[a-z0-9_]+\"(?:,\\s*)?)+)\\s*->").matcher(source.substring(start));
        while (m.find()) {
            Matcher name = Pattern.compile("\"([a-z0-9_]+)\"").matcher(m.group(1));
            while (name.find()) {
                types.add(name.group(1));
            }
        }
        assertTrue(types.size() >= 79, "expected every node type, found " + types.size());
        return types;
    }

    static EvaluationContext context(NodeGraph graph) {
        Level level = mock(Level.class);
        when(level.isClientSide()).thenReturn(false);
        when(level.getGameTime()).thenReturn(100L);
        MainComputerBlockEntity computer = mock(MainComputerBlockEntity.class);
        when(computer.getBlockPos()).thenReturn(BlockPos.ZERO);
        return new EvaluationContext(level, BlockPos.ZERO, computer, graph);
    }

    @Test
    public void everyNodeTypeIsCreatedWithItsOwnType() throws IOException {
        for (String type : allTypes()) {
            AlgoNode node = AlgoNode.createNode(type, "n_" + type, 1, 2);
            assertNotNull(node, type);
            assertNotNull(node.getInputPorts(), type);
            assertNotNull(node.getOutputPorts(), type);
        }
    }

    @Test
    public void everyNodeSurvivesASaveAndLoad() throws IOException {
        for (String type : allTypes()) {
            AlgoNode node = AlgoNode.createNode(type, "n_" + type, 12, 34);
            CompoundTag tag = node.toNBT();
            AlgoNode loaded = AlgoNode.fromNBT(tag);
            assertNotNull(loaded, type);
            assertEquals(node.getType(), loaded.getType(), type);
            assertEquals(node.getInputPorts(), loaded.getInputPorts(), type);
            assertEquals(node.getOutputPorts(), loaded.getOutputPorts(), type);
            assertEquals(12.0, loaded.getX(), 1.0E-9, type);
            assertEquals(34.0, loaded.getY(), 1.0E-9, type);
        }
    }

    @Test
    public void everyNodeEvaluatesUnconnectedInputsWithoutThrowing() throws IOException {
        List<String> failures = new ArrayList<>();
        for (String type : allTypes()) {
            if (NEED_ITEM_STACKS.contains(type)) {
                continue;
            }
            NodeGraph graph = new NodeGraph();
            AlgoNode node = AlgoNode.createNode(type, "n_" + type, 0, 0);
            graph.addNode(node);
            EvaluationContext context = context(graph);
            Map<String, Object> inputs = new HashMap<>();
            for (String port : node.getInputPorts()) {
                inputs.put(port, "");
            }
            List<String> ports = new ArrayList<>(node.getOutputPorts());
            if (ports.isEmpty()) {
                ports.add("");
            }
            for (String port : ports) {
                try {
                    node.evaluate(port, inputs, context);
                } catch (Throwable t) {
                    failures.add(type + ":" + port + " -> " + t);
                }
            }
        }
        assertTrue(failures.isEmpty(), String.join("\n", failures));
    }

    @Test
    public void everyNodeWithoutOutputsRunsEveryTick() throws IOException {
        List<String> missing = new ArrayList<>();
        for (String type : allTypes()) {
            AlgoNode node = AlgoNode.createNode(type, "n_" + type, 0, 0);
            if (node.getOutputPorts().isEmpty() && !type.equals("comment") && !NodeGraph.runsEveryTick(node)) {
                missing.add(type);
            }
        }
        assertTrue(missing.isEmpty(), "never evaluated: " + missing);
    }
}
