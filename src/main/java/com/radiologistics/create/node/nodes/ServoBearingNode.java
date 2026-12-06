package com.radiologistics.create.node.nodes;

import com.radiologistics.create.block.MainComputerBlockEntity;
import com.radiologistics.create.block.IServoBearing;
import com.radiologistics.create.node.AlgoNode;
import com.radiologistics.create.node.EvaluationContext;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.*;

public class ServoBearingNode extends AlgoNode {
    private int bearingIndex = 0;

    public ServoBearingNode(String id, double x, double y) {
        super(id, x, y);
    }

    public int getBearingIndex() {
        return bearingIndex;
    }

    public void setBearingIndex(int index) {
        this.bearingIndex = index;
    }

    @Override
    public String getType() {
        return "servo_bearing";
    }

    @Override
    public List<String> getInputPorts() {
        return List.of("angle");
    }

    @Override
    public List<String> getOutputPorts() {
        return List.of("angle", "target", "is_assembled");
    }

    @Override
    public CompoundTag saveProperties() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("bearingIndex", bearingIndex);
        return tag;
    }

    @Override
    public void loadProperties(CompoundTag tag) {
        if (tag.contains("bearingIndex")) {
            bearingIndex = tag.getInt("bearingIndex");
        } else {
            bearingIndex = 0;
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
        if (context == null || context.getComputer() == null || context.getLevel() == null) {
            return getDefaultPortValue(outputPort);
        }

        BlockPos pos = context.getComputer().getServoBearingPos(bearingIndex);
        if (pos == null) {
            pos = context.getComputer().getModulePos("servo_bearing_" + bearingIndex);
            if (pos == null && bearingIndex == 0) {
                pos = context.getComputer().getModulePos("servo_bearing");
            }
        }

        if (pos == null) {
            return getDefaultPortValue(outputPort);
        }

        BlockEntity be = MainComputerBlockEntity.resolveBlockEntity(context.getLevel(), pos);
        if (!(be instanceof IServoBearing bearing)) {
            return getDefaultPortValue(outputPort);
        }

        if (inputValues.containsKey("angle") && inputValues.get("angle") != null && !String.valueOf(inputValues.get("angle")).isEmpty()) {
            double angle = toDouble(inputValues.get("angle"), 0.0);
            bearing.setTargetAngleFromComputer(angle);
        }

        return switch (outputPort) {
            case "angle" -> String.format(Locale.US, "%.2f", bearing.getActualCurrentAngle());
            case "target" -> String.format(Locale.US, "%.2f", bearing.getTargetAngleFromComputer());
            case "is_assembled" -> String.valueOf(bearing.isAssembled());
            default -> getDefaultPortValue(outputPort);
        };
    }

    private Object getDefaultPortValue(String port) {
        return switch (port) {
            case "is_assembled" -> "false";
            default -> "0";
        };
    }
}
