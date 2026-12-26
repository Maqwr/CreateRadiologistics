package com.radiologistics.create.ponder;

import com.radiologistics.create.Radiologistics;
import com.radiologistics.create.node.AlgoNode;
import com.radiologistics.create.node.EvaluationContext;
import com.radiologistics.create.node.NodeGraph;
import com.radiologistics.create.node.SchemeExamples;
import com.radiologistics.create.node.nodes.NumberNode;
import com.radiologistics.create.node.nodes.SetVariableNode;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class PonderScheme {
    private final NodeGraph graph = new NodeGraph();
    private final EvaluationContext context = new EvaluationContext(null, BlockPos.ZERO, null, graph);

    public PonderScheme(CompoundTag tag) {
        graph.loadNBT(tag);
        graph.getNodes().values().removeIf(node -> NodeGraph.runsEveryTick(node) && !(node instanceof SetVariableNode));
    }

    public static PonderScheme load(String scheme) {
        String path = "/assets/" + Radiologistics.MODID + "/" + SchemeExamples.resourcePath(scheme);
        try (InputStream in = PonderScheme.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalArgumentException("no scheme at " + path);
            }
            return new PonderScheme(TagParser.parseTag(new String(in.readAllBytes(), StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("Could not read the example scheme " + scheme, e);
        }
    }

    public void set(String node, String port, Object value) {
        AlgoNode old = graph.getNodes().get(node);
        if (old instanceof Live live) {
            live.values.put(port, value);
            return;
        }
        if (old == null) {
            throw new IllegalArgumentException("the scheme has no node " + node);
        }
        Live live = new Live(old);
        live.values.put(port, value);
        graph.getNodes().put(node, live);
    }

    public void number(String node, double value) {
        if (graph.getNodes().get(node) instanceof NumberNode number) {
            number.setValue(value);
        } else {
            throw new IllegalArgumentException("the scheme has no number node " + node);
        }
    }

    public void tick() {
        graph.evaluate(context);
    }

    public String text(String node, String port) {
        return String.valueOf(graph.evaluateInput(node, port, context));
    }

    private static final class Live extends AlgoNode {
        private final List<String> outputs;
        private final Map<String, Object> values = new HashMap<>();

        Live(AlgoNode old) {
            super(old.getId(), old.getX(), old.getY());
            outputs = List.copyOf(old.getOutputPorts());
        }

        @Override
        public String getType() {
            return "live";
        }

        @Override
        public List<String> getInputPorts() {
            return List.of();
        }

        @Override
        public List<String> getOutputPorts() {
            return outputs;
        }

        @Override
        public CompoundTag saveProperties() {
            return new CompoundTag();
        }

        @Override
        public void loadProperties(CompoundTag tag) {
        }

        @Override
        public Object evaluate(String outputPort, Map<String, Object> inputValues, EvaluationContext context) {
            return values.getOrDefault(outputPort, 0.0);
        }
    }
}
