package com.radiologistics.create.node.nodes;

import com.radiologistics.create.node.AlgoNode;
import com.radiologistics.create.node.EvaluationContext;
import com.radiologistics.create.block.ServoMotorBlockEntity;
import com.radiologistics.create.block.MainComputerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.*;

public class ServoRotationNode extends AlgoNode {
    private int servoIndex = 0;

    public ServoRotationNode(String id, double x, double y) {
        super(id, x, y);
    }

    public int getServoIndex() {
        return servoIndex;
    }

    public void setServoIndex(int index) {
        this.servoIndex = index;
    }

    @Override
    public String getType() {
        return "servo_rotation";
    }

    @Override
    public List<String> getInputPorts() {
        return List.of("rotation");
    }

    @Override
    public List<String> getOutputPorts() {
        return Collections.emptyList();
    }

    @Override
    public CompoundTag saveProperties() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("servoIndex", servoIndex);
        return tag;
    }

    @Override
    public void loadProperties(CompoundTag tag) {
        if (tag.contains("servoIndex")) {
            servoIndex = tag.getInt("servoIndex");
        } else {
            servoIndex = 0;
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
        if (context.getComputer() == null || context.getLevel() == null) {
            return null;
        }

        boolean angleNodeApplied = context.getGraph() != null && context.getGraph().getNodes().values().stream()
            .anyMatch(n -> n instanceof ServoAngleNode san && san.getServoIndex() == this.servoIndex);
        if (angleNodeApplied) {
            return null;
        }

        Object val = inputValues.get("rotation");
        if (val == null) {
            val = inputValues.get("speed");
        }
        double ratio = toDouble(val, 0.0);
        ratio = Math.max(-1.0, Math.min(1.0, ratio));

        BlockPos pos = context.getComputer().getModulePos("servo_motor_" + servoIndex);
        if (pos == null && servoIndex == 0) {
            pos = context.getComputer().getModulePos("servo_motor");
        }
        if (pos != null) {
            BlockEntity be = MainComputerBlockEntity.resolveBlockEntity(context.getLevel(), pos);
            if (be instanceof ServoMotorBlockEntity servo) {
                if (servo.isAngleControlActive()) {
                    servo.setAngleControlActive(false);
                }
                servo.setRotationRatio((float) ratio);
            }
        }
        return null;
    }
}
