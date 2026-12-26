package com.radiologistics.create.node.nodes;

import com.radiologistics.create.node.AlgoNode;
import com.radiologistics.create.node.EvaluationContext;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.*;

public class DetectedObjectsNode extends AlgoNode {

    public DetectedObjectsNode(String id, double x, double y) {
        super(id, x, y);
    }

    @Override
    public String getType() {
        return "detected_objects";
    }

    @Override
    public List<String> getInputPorts() {
        return List.of("index", "name");
    }

    @Override
    public List<String> getOutputPorts() {
        return List.of("x", "y", "z", "name", "count");
    }

    @Override
    public CompoundTag saveProperties() {
        return new CompoundTag();
    }

    @Override
    public void loadProperties(CompoundTag tag) {
    }

    @Override
    public Object evaluate(String outputPort, Map<String, Object> inputValues, EvaluationContext context) {
        Object indexObj = inputValues.get("index");
        int index = 0;
        if (indexObj instanceof Number num) {
            index = num.intValue();
        }
        Object filterObj = inputValues.get("name");
        String filter = filterObj == null ? "" : String.valueOf(filterObj);

        if (context.getLevel() != null && context.getLevel().isClientSide()) {
            if (context.getComputer() != null) {
                List<com.radiologistics.create.compat.RadarIntegration.TargetInfo> targets = context.getComputer().getCachedTargets();
                if (outputPort.equals("count")) {
                    if (filter.isBlank()) return (double) context.getComputer().getCachedTracksCount();
                    return (double) com.radiologistics.create.compat.RadarIntegration.filterByName(targets, filter).size();
                }
                targets = com.radiologistics.create.compat.RadarIntegration.filterByName(targets, filter);
                if (index >= 0 && index < targets.size()) {
                    com.radiologistics.create.compat.RadarIntegration.TargetInfo info = targets.get(index);
                    if (outputPort.equals("x")) return info.x();
                    if (outputPort.equals("y")) return info.y();
                    if (outputPort.equals("z")) return info.z();
                    if (outputPort.equals("name")) return info.name();
                }
            }
            if (outputPort.equals("name")) return "";
            return 0.0;
        }

        if (context.getComputer() != null && context.getComputer().isModuleConnected("network_controller")) {
            BlockPos pos = context.getComputer().getModulePos("network_controller");
            if (pos != null && context.getLevel() != null) {
                BlockEntity be = com.radiologistics.create.block.MainComputerBlockEntity.resolveBlockEntity(context.getLevel(), pos);
                if (net.neoforged.fml.ModList.get().isLoaded("create_radar")) {
                    if (outputPort.equals("count")) {
                        if (filter.isBlank()) return (double) com.radiologistics.create.compat.RadarIntegration.getTracksCount(be);
                        return (double) com.radiologistics.create.compat.RadarIntegration.filterByName(
                            com.radiologistics.create.compat.RadarIntegration.getDetectedTargets(be), filter).size();
                    }
                    Object target = getRadarTargetAtIndex(be, index, filter, outputPort);
                    if (target != null) {
                        return target;
                    }
                }
            }
        }

        if (outputPort.equals("count")) return 0.0;
        if (outputPort.equals("name")) return "";
        return 0.0;
    }

    private Object getRadarTargetAtIndex(BlockEntity be, int index, String filter, String outputPort) {
        com.radiologistics.create.compat.RadarIntegration.TargetInfo info = null;
        if (filter.isBlank()) {
            info = com.radiologistics.create.compat.RadarIntegration.getTargetInfoAtIndex(be, index);
        } else {
            List<com.radiologistics.create.compat.RadarIntegration.TargetInfo> matches = com.radiologistics.create.compat.RadarIntegration.filterByName(
                com.radiologistics.create.compat.RadarIntegration.getDetectedTargets(be), filter);
            if (index >= 0 && index < matches.size()) info = matches.get(index);
        }
        if (info != null) {
            if (outputPort.equals("x")) return info.x();
            if (outputPort.equals("y")) return info.y();
            if (outputPort.equals("z")) return info.z();
            if (outputPort.equals("name")) return info.name();
        }
        return null;
    }
}
