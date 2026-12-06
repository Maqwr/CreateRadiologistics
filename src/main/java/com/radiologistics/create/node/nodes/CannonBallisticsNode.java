package com.radiologistics.create.node.nodes;

import com.radiologistics.create.compat.CBCIntegrationHelper;
import com.radiologistics.create.node.AlgoNode;
import com.radiologistics.create.node.EvaluationContext;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;

import java.util.*;

public class CannonBallisticsNode extends AlgoNode {
    private int cannonIndex = 0;

    public CannonBallisticsNode(String id, double x, double y) {
        super(id, x, y);
    }

    public int getCannonIndex() {
        return cannonIndex;
    }

    public void setCannonIndex(int index) {
        this.cannonIndex = index;
    }

    @Override
    public String getType() {
        return "cannon_ballistics";
    }

    @Override
    public List<String> getInputPorts() {
        return List.of("distance", "dy", "projectile_speed", "gravity");
    }

    @Override
    public List<String> getOutputPorts() {
        return List.of("pitch_offset", "time_of_flight", "in_range");
    }

    @Override
    public CompoundTag saveProperties() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("cannonIndex", cannonIndex);
        return tag;
    }

    @Override
    public void loadProperties(CompoundTag tag) {
        if (tag.contains("cannonIndex")) {
            cannonIndex = tag.getInt("cannonIndex");
        } else {
            cannonIndex = 0;
        }
    }

    private double toDouble(Object v, double defaultValue) {
        if (v == null) return defaultValue;
        if (v instanceof Number n) return n.doubleValue();
        try {
            return Double.parseDouble(String.valueOf(v).trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    @Override
    public Object evaluate(String outputPort, Map<String, Object> inputValues, EvaluationContext context) {
        double d = toDouble(inputValues.get("distance"), 0.0);
        double dy = toDouble(inputValues.get("dy"), 0.0);

        double g = 0.05;
        if (inputValues.containsKey("gravity") && inputValues.get("gravity") != null && !String.valueOf(inputValues.get("gravity")).isEmpty()) {
            g = toDouble(inputValues.get("gravity"), 0.05);
            if (g <= 0) g = 0.05;
        }

        double v = 0.0;
        if (inputValues.containsKey("projectile_speed") && inputValues.get("projectile_speed") != null && !String.valueOf(inputValues.get("projectile_speed")).isEmpty()) {
            v = toDouble(inputValues.get("projectile_speed"), 0.0);
        } else {
            if (context.getComputer() != null && context.getLevel() != null) {
                BlockPos pos = context.getComputer().getCannonMountPos(cannonIndex);
                if (pos == null) {
                    pos = context.getComputer().getModulePos("cannon_mount_" + cannonIndex);
                    if (pos == null && cannonIndex == 0) {
                        pos = context.getComputer().getModulePos("cannon_mount");
                    }
                }
                if (pos != null) {
                    CBCIntegrationHelper.CannonInfo info = CBCIntegrationHelper.getCannonInfo(context.getLevel(), pos);
                    v = info.muzzleVelocity;
                }
            }
        }

        if (d <= 0.001) {
            return switch (outputPort) {
                case "pitch_offset" -> 0.0;
                case "time_of_flight" -> 0.0;
                case "in_range" -> "true";
                default -> 0.0;
            };
        }

        if (v <= 0.001) {
            return switch (outputPort) {
                case "pitch_offset" -> 0.0;
                case "time_of_flight" -> 0.0;
                case "in_range" -> "false";
                default -> 0.0;
            };
        }

        double v2 = v * v;
        double v4 = v2 * v2;
        double discriminant = v4 - g * (g * d * d + 2.0 * dy * v2);

        if (discriminant < 0) {
            return switch (outputPort) {
                case "pitch_offset" -> 45.0;
                case "time_of_flight" -> 0.0;
                case "in_range" -> "false";
                default -> 0.0;
            };
        }

        double tanTheta = (v2 - Math.sqrt(discriminant)) / (g * d);
        double thetaRad = Math.atan(tanTheta);
        double thetaDeg = Math.toDegrees(thetaRad);

        double cosTheta = Math.cos(thetaRad);
        double timeTicks = cosTheta > 0.0001 ? d / (v * cosTheta) : 0.0;
        double timeSec = timeTicks / 20.0;

        double roundedPitch = Math.round(thetaDeg * 100.0) / 100.0;
        double roundedTime = Math.round(timeSec * 100.0) / 100.0;

        return switch (outputPort) {
            case "pitch_offset" -> roundedPitch;
            case "time_of_flight" -> roundedTime;
            case "in_range" -> "true";
            default -> 0.0;
        };
    }
}
