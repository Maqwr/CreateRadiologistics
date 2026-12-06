package com.radiologistics.create.block;

import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.api.behaviour.display.DisplayTarget;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import java.util.List;

public class DisplayLinkHelper {
    public static void initAndGather(Level level, DisplayLinkBlockEntity dl) {
        if (level == null || dl == null || dl.isRemoved()) return;
        try {
            BlockPos sourcePos = dl.getSourcePosition();
            if (sourcePos != null && level.isLoaded(sourcePos)) {
                List<DisplaySource> sources = DisplaySource.getAll(level, sourcePos);
                if (!sources.isEmpty()) {
                    if (dl.activeSource == null || !sources.contains(dl.activeSource)) {
                        dl.activeSource = sources.get(0);
                        if (dl.getSourceConfig() == null) {
                            dl.setSourceConfig(new CompoundTag());
                        }
                    }
                } else {
                    dl.activeSource = null;
                }
            } else {
                dl.activeSource = null;
            }
            BlockPos targetPos = dl.getTargetPosition();
            if (targetPos != null && level.isLoaded(targetPos)) {
                DisplayTarget target = DisplayTarget.get(level, targetPos);
                if (target != null) {
                    dl.activeTarget = target;
                }
            }
            if (dl.activeSource != null) {
                dl.tickSource();
                dl.updateGatheredData();
                dl.setChanged();
                dl.sendData();
            }
        } catch (Throwable ignored) {}
    }
}
