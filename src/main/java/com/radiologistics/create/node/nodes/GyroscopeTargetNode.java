package com.radiologistics.create.node.nodes;

import com.radiologistics.create.block.GyroscopeSensorBlockEntity;
import com.radiologistics.create.block.MainComputerBlockEntity;
import com.radiologistics.create.compat.SableIntegrationHelper;
import com.radiologistics.create.node.AlgoNode;
import com.radiologistics.create.node.AngleMath;
import com.radiologistics.create.node.EvaluationContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class GyroscopeTargetNode extends AlgoNode {
    private int gyroIndex = 0;

    public GyroscopeTargetNode(String id, double x, double y) {
        super(id, x, y);
    }

    public int getGyroIndex() { return gyroIndex; }
    public void setGyroIndex(int index) { this.gyroIndex = index; }

    @Override
    public String getType() {
        return "gyroscope_target";
    }

    @Override
    public List<String> getInputPorts() {
        return List.of("x", "y", "z");
    }

    @Override
    public List<String> getOutputPorts() {
        return List.of("yaw", "pitch", "bank", "distance");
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

    public static double[] compute(double[] quaternion, Direction forward, double originX, double originY, double originZ,
                                   double targetX, double targetY, double targetZ) {
        double[] q = quaternion != null && quaternion.length >= 4 ? quaternion : new double[]{0.0, 0.0, 0.0, 1.0};
        Direction dir = forward != null && forward.getAxis().isHorizontal() ? forward : Direction.NORTH;
        return AngleMath.relativeToBody(q[0], q[1], q[2], q[3], dir.getStepX(), dir.getStepZ(),
            targetX - originX, targetY - originY, targetZ - originZ);
    }

    private static double getCoord(Map<String, Object> inputs, String primary, String alias) {
        if (inputs.containsKey(primary)) return AngleMath.toDouble(inputs.get(primary));
        if (inputs.containsKey(alias)) return AngleMath.toDouble(inputs.get(alias));
        return 0.0;
    }

    @Override
    public Object evaluate(String outputPort, Map<String, Object> inputValues, EvaluationContext context) {
        if (outputPort == null || context == null || context.getComputer() == null || context.getLevel() == null) return 0L;
        BlockPos pos = context.getComputer().getGyroscopePos(gyroIndex);
        if (pos == null) {
            pos = context.getComputer().getModulePos("gyroscope_" + gyroIndex);
            if (pos == null && gyroIndex == 0) {
                pos = context.getComputer().getModulePos("gyroscope");
            }
        }
        if (pos == null) return 0L;
        BlockEntity be = MainComputerBlockEntity.resolveBlockEntity(context.getLevel(), pos);
        if (!(be instanceof GyroscopeSensorBlockEntity gyro)) return 0L;

        Level activeLevel = be.getLevel() != null ? be.getLevel() : context.getLevel();
        Vec3 origin = SableIntegrationHelper.projectOutOfSubLevel(activeLevel, Vec3.atCenterOf(be.getBlockPos()));
        Map<String, Object> inputs = inputValues != null ? inputValues : Collections.emptyMap();

        double[] result = compute(gyro.getWorldQuaternion(context.getLevel()), gyro.getForwardDirection(),
            origin.x, origin.y, origin.z,
            getCoord(inputs, "x", "target_x"),
            getCoord(inputs, "y", "target_y"),
            getCoord(inputs, "z", "target_z"));

        return switch (outputPort.toLowerCase(Locale.ROOT)) {
            case "yaw" -> AngleMath.number(result[0]);
            case "pitch" -> AngleMath.number(result[1]);
            case "bank" -> AngleMath.number(result[2]);
            case "distance" -> AngleMath.number(result[3]);
            default -> 0L;
        };
    }
}
