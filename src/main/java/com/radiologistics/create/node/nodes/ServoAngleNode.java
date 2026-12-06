package com.radiologistics.create.node.nodes;

import com.radiologistics.create.block.MainComputerBlockEntity;
import com.radiologistics.create.block.ServoMotorBlockEntity;
import com.radiologistics.create.node.AlgoNode;
import com.radiologistics.create.node.EvaluationContext;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.*;

public class ServoAngleNode extends AlgoNode {
    private int servoIndex = 0;

    public ServoAngleNode(String id, double x, double y) {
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
        return "servo_angle";
    }

    @Override
    public List<String> getInputPorts() {
        return List.of("angle");
    }

    @Override
    public List<String> getOutputPorts() {
        return List.of("angle", "target");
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
        if (context == null || context.getComputer() == null || context.getLevel() == null) {
            return getDefaultPortValue(outputPort);
        }

        BlockPos pos = context.getComputer().getModulePos("servo_motor_" + servoIndex);
        if (pos == null && servoIndex == 0) {
            pos = context.getComputer().getModulePos("servo_motor");
        }

        if (pos == null) {
            return getDefaultPortValue(outputPort);
        }

        BlockEntity be = MainComputerBlockEntity.resolveBlockEntity(context.getLevel(), pos);
        if (!(be instanceof ServoMotorBlockEntity servo)) {
            return getDefaultPortValue(outputPort);
        }

        servo.setAngleControlActive(true);

        if (inputValues.containsKey("angle") && inputValues.get("angle") != null && !String.valueOf(inputValues.get("angle")).isEmpty()) {
            double angle = toDouble(inputValues.get("angle"), 0.0);
            servo.setTargetAngleFromComputer(angle);
        }

        return switch (outputPort) {
            case "angle" -> String.format(Locale.US, "%.2f", servo.getActualCurrentAngle());
            case "target" -> String.format(Locale.US, "%.2f", servo.getTargetAngleFromComputer());
            default -> getDefaultPortValue(outputPort);
        };
    }

    private Object getDefaultPortValue(String port) {
        return "0";
    }
}
