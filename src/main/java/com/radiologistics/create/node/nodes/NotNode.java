package com.radiologistics.create.node.nodes;

import com.radiologistics.create.node.AlgoNode;
import com.radiologistics.create.node.EvaluationContext;
import net.minecraft.nbt.CompoundTag;

import java.util.List;
import java.util.Locale;
import java.util.Map;

public class NotNode extends AlgoNode {
    public NotNode(String id, double x, double y) {
        super(id, x, y);
    }

    @Override
    public String getType() { return "not"; }

    @Override
    public List<String> getInputPorts() { return List.of("value"); }

    @Override
    public List<String> getOutputPorts() { return List.of("result"); }

    @Override
    public CompoundTag saveProperties() { return new CompoundTag(); }

    @Override
    public void loadProperties(CompoundTag tag) {}

    @Override
    public Object evaluate(String outputPort, Map<String, Object> inputValues, EvaluationContext context) {
        Object val = inputValues.get("value");
        if (val == null) val = inputValues.get("a");
        if (val == null) val = inputValues.get("in");

        boolean boolVal = false;
        if (val instanceof Boolean b) {
            boolVal = b;
        } else if (val instanceof Number num) {
            boolVal = num.doubleValue() != 0.0;
        } else if (val != null) {
            String str = String.valueOf(val).trim().toLowerCase(Locale.ROOT);
            if (str.equals("true") || str.equals("1") || str.equals("1.0")) {
                boolVal = true;
            } else {
                try {
                    boolVal = Double.parseDouble(str) != 0.0;
                } catch (NumberFormatException ignored) {
                    boolVal = !str.isEmpty() && !str.equals("false");
                }
            }
        }
        return !boolVal;
    }
}