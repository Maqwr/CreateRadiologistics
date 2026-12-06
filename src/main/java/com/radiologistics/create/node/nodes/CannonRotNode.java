package com.radiologistics.create.node.nodes;

import com.radiologistics.create.compat.CBCIntegrationHelper;
import com.radiologistics.create.node.AlgoNode;
import com.radiologistics.create.node.AngleMath;
import com.radiologistics.create.node.EvaluationContext;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;

import java.util.*;

public class CannonRotNode extends AlgoNode {
    private int cannonIndex = 0;

    public CannonRotNode(String id, double x, double y) {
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
        return "cannon_rot";
    }

    @Override
    public List<String> getInputPorts() {
        return Collections.emptyList();
    }

    @Override
    public List<String> getOutputPorts() {
        return List.of("pitch", "yaw");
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

    @Override
    public Object evaluate(String outputPort, Map<String, Object> inputValues, EvaluationContext context) {
        if (context == null || context.getComputer() == null || outputPort == null) {
            return 0L;
        }
        BlockPos pos = context.getComputer().getCannonMountPos(cannonIndex);
        if (pos == null) {
            pos = context.getComputer().getModulePos("cannon_mount_" + cannonIndex);
            if (pos == null && cannonIndex == 0) {
                pos = context.getComputer().getModulePos("cannon_mount");
            }
        }
        if (pos == null || context.getLevel() == null) {
            return 0L;
        }
        double[] angles = CBCIntegrationHelper.getCannonAngles(context.getLevel(), pos);
        if (angles == null) {
            return 0L;
        }
        if (outputPort.equals("yaw")) return AngleMath.number(angles[0]);
        if (outputPort.equals("pitch")) return AngleMath.number(angles[1]);
        return 0L;
    }
}
