package com.radiologistics.create.node.nodes;

import com.radiologistics.create.node.AlgoNode;
import com.radiologistics.create.node.AngleMath;
import com.radiologistics.create.node.EvaluationContext;
import com.radiologistics.create.block.GyroscopeSensorBlockEntity;
import com.radiologistics.create.block.MainComputerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.nbt.CompoundTag;

import java.util.*;

public class GyroscopeNode extends AlgoNode {
    private int gyroIndex = 0;

    public GyroscopeNode(String id, double x, double y) {
        super(id, x, y);
    }

    public int getGyroIndex() { return gyroIndex; }
    public void setGyroIndex(int index) { this.gyroIndex = index; }

    @Override
    public String getType() {
        return "gyroscope";
    }

    @Override
    public List<String> getInputPorts() {
        return Collections.emptyList();
    }

    @Override
    public List<String> getOutputPorts() {
        return List.of("Pitch", "Roll", "Yaw");
    }

    @Override
    public CompoundTag saveProperties() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("gyroIndex", gyroIndex);
        return tag;
    }

    @Override
    public void loadProperties(CompoundTag tag) {
        if (tag.contains("gyroIndex")) {
            gyroIndex = tag.getInt("gyroIndex");
        } else {
            gyroIndex = 0;
        }
    }

    @Override
    public Object evaluate(String outputPort, Map<String, Object> inputValues, EvaluationContext context) {
        if (context != null && context.getComputer() != null && outputPort != null) {
            BlockPos pos = context.getComputer().getGyroscopePos(gyroIndex);
            if (pos == null) {
                pos = context.getComputer().getModulePos("gyroscope_" + gyroIndex);
                if (pos == null && gyroIndex == 0) {
                    pos = context.getComputer().getModulePos("gyroscope");
                }
            }
            if (pos != null && context.getLevel() != null) {
                BlockEntity be = MainComputerBlockEntity.resolveBlockEntity(context.getLevel(), pos);
                if (be instanceof GyroscopeSensorBlockEntity gyro) {
                    double[] rot = gyro.getOrientation(context.getLevel());
                    String port = canonicalizePort(outputPort);
                    if (port.equals("Pitch")) return AngleMath.number(rot[0]);
                    if (port.equals("Roll")) return AngleMath.number(rot[1]);
                    if (port.equals("Yaw")) return AngleMath.number(rot[2]);
                }
            }
        }
        return 0L;
    }

    public static String canonicalizePort(String port) {
        if (port == null) return null;
        return switch (port.toLowerCase(Locale.ROOT)) {
            case "pitch", "pitch_x" -> "Pitch";
            case "roll", "pitch_z" -> "Roll";
            case "yaw" -> "Yaw";
            default -> port;
        };
    }
}
