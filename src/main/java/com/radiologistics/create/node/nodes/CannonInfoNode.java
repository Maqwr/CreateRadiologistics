package com.radiologistics.create.node.nodes;

import com.radiologistics.create.compat.CBCIntegrationHelper;
import com.radiologistics.create.node.AlgoNode;
import com.radiologistics.create.node.AngleMath;
import com.radiologistics.create.node.EvaluationContext;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;

import java.util.*;

public class CannonInfoNode extends AlgoNode {
    private int cannonIndex = 0;

    public CannonInfoNode(String id, double x, double y) {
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
        return "cannon_info";
    }

    @Override
    public List<String> getInputPorts() {
        return Collections.emptyList();
    }

    @Override
    public List<String> getOutputPorts() {
        return List.of("is_assembled", "is_loaded", "projectile", "charges", "barrel_length", "muzzle_velocity", "spread", "pitch", "yaw");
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
        if (context.getComputer() == null || context.getLevel() == null) {
            return getDefaultPortValue(outputPort);
        }

        BlockPos pos = context.getComputer().getCannonMountPos(cannonIndex);
        if (pos == null) {
            pos = context.getComputer().getModulePos("cannon_mount_" + cannonIndex);
            if (pos == null && cannonIndex == 0) {
                pos = context.getComputer().getModulePos("cannon_mount");
            }
        }

        if (pos == null) {
            return getDefaultPortValue(outputPort);
        }

        CBCIntegrationHelper.CannonInfo info = CBCIntegrationHelper.getCannonInfo(context.getLevel(), pos);

        return switch (outputPort) {
            case "is_assembled" -> String.valueOf(info.isAssembled);
            case "is_loaded" -> String.valueOf(info.isLoaded);
            case "projectile" -> info.projectile;
            case "charges" -> String.valueOf(info.charges);
            case "barrel_length" -> String.valueOf(info.barrelLength);
            case "muzzle_velocity" -> String.valueOf(info.muzzleVelocity);
            case "spread" -> String.valueOf(info.spread);
            case "pitch" -> AngleMath.number(info.pitch);
            case "yaw" -> AngleMath.number(info.yaw);
            default -> getDefaultPortValue(outputPort);
        };
    }

    private Object getDefaultPortValue(String port) {
        return switch (port) {
            case "is_assembled", "is_loaded" -> "false";
            case "projectile" -> "";
            default -> "0";
        };
    }
}
