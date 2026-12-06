package com.radiologistics.create.node.nodes;

import com.radiologistics.create.block.MainComputerBlockEntity;
import com.radiologistics.create.compat.SableIntegrationHelper;
import com.radiologistics.create.node.AlgoNode;
import com.radiologistics.create.node.EvaluationContext;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class GyroscopePositionNode extends AlgoNode {
    private int gyroIndex = 0;

    public GyroscopePositionNode(String id, double x, double y) {
        super(id, x, y);
    }

    public int getGyroIndex() { return gyroIndex; }
    public void setGyroIndex(int index) { this.gyroIndex = index; }

    @Override
    public String getType() {
        return "gyroscope_position";
    }

    @Override
    public List<String> getInputPorts() {
        return Collections.emptyList();
    }

    @Override
    public List<String> getOutputPorts() {
        return List.of("x", "y", "z");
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
                if (be != null) {
                    BlockPos gyroPos = be.getBlockPos();
                    Level activeLevel = be.getLevel() != null ? be.getLevel() : context.getLevel();
                    Vec3 worldVec = SableIntegrationHelper.projectOutOfSubLevel(activeLevel, Vec3.atCenterOf(gyroPos));

                    String port = outputPort.toLowerCase(Locale.ROOT);
                    if (port.equals("x")) return cleanCoord(worldVec.x);
                    if (port.equals("y")) return cleanCoord(worldVec.y);
                    if (port.equals("z")) return cleanCoord(worldVec.z);
                }
            }
        }
        return 0.0;
    }

    private static double cleanCoord(double val) {
        if (Double.isNaN(val) || Double.isInfinite(val)) return 0.0;
        double rounded = Math.round(val * 10000.0) / 10000.0;
        return rounded == 0.0 ? 0.0 : rounded;
    }
}
