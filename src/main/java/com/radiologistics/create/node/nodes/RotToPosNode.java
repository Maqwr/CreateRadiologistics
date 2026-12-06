package com.radiologistics.create.node.nodes;

import com.radiologistics.create.node.AlgoNode;
import com.radiologistics.create.node.AngleMath;
import com.radiologistics.create.node.EvaluationContext;
import net.minecraft.nbt.CompoundTag;
import java.util.*;

public class RotToPosNode extends AlgoNode {
    public RotToPosNode(String id, double x, double y) {
        super(id, x, y);
    }

    @Override
    public String getType() { return "rot_to_pos"; }

    @Override
    public List<String> getInputPorts() { return List.of("yaw", "pitch", "distance", "x", "y", "z"); }

    @Override
    public List<String> getOutputPorts() { return List.of("x_out", "y_out", "z_out"); }

    @Override
    public CompoundTag saveProperties() { return new CompoundTag(); }

    @Override
    public void loadProperties(CompoundTag tag) {}

    public static double[] compute(double yaw, double pitch, double distance, double x, double y, double z) {
        double[] dir = AngleMath.direction(yaw, pitch);
        return new double[]{x + dir[0] * distance, y + dir[1] * distance, z + dir[2] * distance};
    }

    @Override
    public Object evaluate(String outputPort, Map<String, Object> inputValues, EvaluationContext context) {
        if (outputPort == null) return 0L;
        Map<String, Object> inputs = inputValues != null ? inputValues : Collections.emptyMap();

        double[] out = compute(
            AngleMath.toDouble(inputs.get("yaw")),
            AngleMath.toDouble(inputs.get("pitch")),
            AngleMath.toDouble(inputs.get("distance")),
            AngleMath.toDouble(inputs.get("x")),
            AngleMath.toDouble(inputs.get("y")),
            AngleMath.toDouble(inputs.get("z")));

        String port = outputPort.toLowerCase(Locale.ROOT);
        if (port.equals("x_out") || port.equals("x")) return AngleMath.number(out[0]);
        if (port.equals("y_out") || port.equals("y")) return AngleMath.number(out[1]);
        if (port.equals("z_out") || port.equals("z")) return AngleMath.number(out[2]);
        return 0L;
    }
}
