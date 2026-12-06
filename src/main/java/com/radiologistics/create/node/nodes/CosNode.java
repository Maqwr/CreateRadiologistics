package com.radiologistics.create.node.nodes;

import com.radiologistics.create.node.AlgoNode;
import com.radiologistics.create.node.AngleMath;
import com.radiologistics.create.node.EvaluationContext;
import net.minecraft.nbt.CompoundTag;

import java.util.*;

public class CosNode extends AlgoNode {
    public CosNode(String id, double x, double y) {
        super(id, x, y);
    }

    @Override
    public String getType() { return "cos"; }

    @Override
    public List<String> getInputPorts() { return List.of("number"); }

    @Override
    public List<String> getOutputPorts() { return List.of("result"); }

    @Override
    public CompoundTag saveProperties() { return new CompoundTag(); }

    @Override
    public void loadProperties(CompoundTag tag) {}

    @Override
    public Object evaluate(String outputPort, Map<String, Object> inputValues, EvaluationContext context) {
        Object raw = inputValues != null ? inputValues.get("number") : null;
        return AngleMath.numberFine(AngleMath.cosDeg(AngleMath.toDouble(raw)));
    }
}
