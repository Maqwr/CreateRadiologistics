package com.radiologistics.create.node.nodes;

import com.radiologistics.create.node.AlgoNode;
import com.radiologistics.create.node.AngleMath;
import com.radiologistics.create.node.EvaluationContext;
import net.minecraft.nbt.CompoundTag;
import java.util.*;

public class PosToRotNode extends AlgoNode {
    public PosToRotNode(String id, double x, double y) {
        super(id, x, y);
    }

    @Override
    public String getType() { return "pos_to_rot"; }

    @Override
    public List<String> getInputPorts() { return List.of("x", "y", "z", "x_end", "y_end", "z_end"); }

    @Override
    public List<String> getOutputPorts() { return List.of("yaw", "pitch"); }

    @Override
    public CompoundTag saveProperties() { return new CompoundTag(); }

    @Override
    public void loadProperties(CompoundTag tag) {}

    private static double getCoord(Map<String, Object> inputs, String primary, String... aliases) {
        if (inputs.containsKey(primary)) {
            return AngleMath.toDouble(inputs.get(primary));
        }
        for (String alias : aliases) {
            if (inputs.containsKey(alias)) {
                return AngleMath.toDouble(inputs.get(alias));
            }
        }
        return 0.0;
    }

    public static double[] compute(double x, double y, double z, double xEnd, double yEnd, double zEnd) {
        double dx = xEnd - x;
        double dy = yEnd - y;
        double dz = zEnd - z;
        return new double[]{AngleMath.heading(dx, dz), AngleMath.elevation(dx, dy, dz)};
    }

    @Override
    public Object evaluate(String outputPort, Map<String, Object> inputValues, EvaluationContext context) {
        if (outputPort == null) return 0L;
        Map<String, Object> inputs = inputValues != null ? inputValues : Collections.emptyMap();

        double[] angles = compute(
            getCoord(inputs, "x", "x1"),
            getCoord(inputs, "y", "y1"),
            getCoord(inputs, "z", "z1"),
            getCoord(inputs, "x_end", "x2", "target_x"),
            getCoord(inputs, "y_end", "y2", "target_y"),
            getCoord(inputs, "z_end", "z2", "target_z"));

        String port = outputPort.toLowerCase(Locale.ROOT);
        if (port.equals("yaw")) return AngleMath.number(angles[0]);
        if (port.equals("pitch")) return AngleMath.number(angles[1]);
        return 0L;
    }
}
