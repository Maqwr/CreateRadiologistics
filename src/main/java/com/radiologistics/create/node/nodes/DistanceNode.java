package com.radiologistics.create.node.nodes;

import com.radiologistics.create.node.AlgoNode;
import com.radiologistics.create.node.EvaluationContext;
import net.minecraft.nbt.CompoundTag;
import java.util.*;

public class DistanceNode extends AlgoNode {
    public DistanceNode(String id, double x, double y) {
        super(id, x, y);
    }

    @Override
    public String getType() {
        return "distance";
    }

    @Override
    public List<String> getInputPorts() {
        return List.of("x1", "y1", "z1", "x2", "y2", "z2");
    }

    @Override
    public List<String> getOutputPorts() {
        return List.of("distance");
    }

    @Override
    public CompoundTag saveProperties() {
        return new CompoundTag();
    }

    @Override
    public void loadProperties(CompoundTag tag) {}

    private double toDouble(Object v) {
        if (v == null) return 0.0;
        if (v instanceof Number n) return n.doubleValue();
        try {
            return Double.parseDouble(String.valueOf(v).trim());
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    @Override
    public Object evaluate(String outputPort, Map<String, Object> inputValues, EvaluationContext context) {
        Object vX1 = inputValues.get("x1") != null ? inputValues.get("x1") : inputValues.get("x");
        Object vY1 = inputValues.get("y1") != null ? inputValues.get("y1") : inputValues.get("y");
        Object vZ1 = inputValues.get("z1") != null ? inputValues.get("z1") : inputValues.get("z");

        Object vX2 = inputValues.get("x2") != null ? inputValues.get("x2") : (inputValues.get("x_end") != null ? inputValues.get("x_end") : inputValues.get("target_x"));
        Object vY2 = inputValues.get("y2") != null ? inputValues.get("y2") : (inputValues.get("y_end") != null ? inputValues.get("y_end") : inputValues.get("target_y"));
        Object vZ2 = inputValues.get("z2") != null ? inputValues.get("z2") : (inputValues.get("z_end") != null ? inputValues.get("z_end") : inputValues.get("target_z"));

        double x1 = toDouble(vX1);
        double y1 = toDouble(vY1);
        double z1 = toDouble(vZ1);
        double x2 = toDouble(vX2);
        double y2 = toDouble(vY2);
        double z2 = toDouble(vZ2);

        double dx = x2 - x1;
        double dy = y2 - y1;
        double dz = z2 - z1;

        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        dist = Math.round(dist * 1000000.0) / 1000000.0;
        if (dist == Math.floor(dist) && !Double.isInfinite(dist)) {
            return (long) dist;
        }
        return dist;
    }
}
