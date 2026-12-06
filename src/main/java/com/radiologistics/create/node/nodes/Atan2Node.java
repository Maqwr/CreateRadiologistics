package com.radiologistics.create.node.nodes;

import com.radiologistics.create.node.AlgoNode;
import com.radiologistics.create.node.AngleMath;
import com.radiologistics.create.node.EvaluationContext;
import net.minecraft.nbt.CompoundTag;

import java.util.*;

public class Atan2Node extends AlgoNode {
    public Atan2Node(String id, double x, double y) {
        super(id, x, y);
    }

    @Override
    public String getType() { return "atan2"; }

    @Override
    public List<String> getInputPorts() { return List.of("y", "x"); }

    @Override
    public List<String> getOutputPorts() { return List.of("result"); }

    @Override
    public CompoundTag saveProperties() { return new CompoundTag(); }

    @Override
    public void loadProperties(CompoundTag tag) {}

    @Override
    public Object evaluate(String outputPort, Map<String, Object> inputValues, EvaluationContext context) {
        Map<String, Object> inputs = inputValues != null ? inputValues : Collections.emptyMap();
        double y = AngleMath.toDouble(inputs.get("y"));
        double x = AngleMath.toDouble(inputs.get("x"));
        return AngleMath.number(AngleMath.atan2Deg(y, x));
    }
}
