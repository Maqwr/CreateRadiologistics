package com.radiologistics.create.node.nodes;

import com.radiologistics.create.node.AlgoNode;
import com.radiologistics.create.node.AngleMath;
import com.radiologistics.create.node.EvaluationContext;
import net.minecraft.nbt.CompoundTag;

import java.util.*;

public class DegreeVectorNode extends AlgoNode {
    public DegreeVectorNode(String id, double x, double y) {
        super(id, x, y);
    }

    @Override
    public String getType() { return "degree_vector"; }

    @Override
    public List<String> getInputPorts() { return List.of("a", "b"); }

    @Override
    public List<String> getOutputPorts() { return List.of("result"); }

    @Override
    public CompoundTag saveProperties() { return new CompoundTag(); }

    @Override
    public void loadProperties(CompoundTag tag) {}

    @Override
    public Object evaluate(String outputPort, Map<String, Object> inputValues, EvaluationContext context) {
        Map<String, Object> inputs = inputValues != null ? inputValues : Collections.emptyMap();
        double a = AngleMath.toDouble(inputs.get("a"));
        double b = AngleMath.toDouble(inputs.get("b"));
        return AngleMath.number(AngleMath.wrap180(b - a));
    }
}
