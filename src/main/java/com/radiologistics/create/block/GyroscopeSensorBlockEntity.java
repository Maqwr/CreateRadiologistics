package com.radiologistics.create.block;

import com.radiologistics.create.compat.SableIntegrationHelper;
import com.radiologistics.create.node.AngleMath;
import com.radiologistics.create.node.AttitudeTracker;
import com.radiologistics.create.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class GyroscopeSensorBlockEntity extends BaseModuleBlockEntity {
    private static final String OVER_TOP = "overTop";
    private AttitudeTracker tracker;

    public GyroscopeSensorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GYROSCOPE_SENSOR.get(), pos, state);
    }

    public Direction getForwardDirection() {
        BlockState state = getBlockState();
        if (state != null && state.hasProperty(GyroscopeSensorBlock.FACING)) {
            Direction facing = state.getValue(GyroscopeSensorBlock.FACING);
            if (facing != null && facing.getAxis().isHorizontal()) {
                return facing;
            }
        }
        return Direction.NORTH;
    }

    public double[] getWorldQuaternion(@Nullable Level fallbackLevel) {
        Level activeLevel = level != null ? level : fallbackLevel;
        double[] q = SableIntegrationHelper.getContraptionQuaternion(activeLevel, worldPosition);
        if (q == null || q.length < 4) {
            return new double[]{0.0, 0.0, 0.0, 1.0};
        }
        return AngleMath.normalizeQuaternion(q[0], q[1], q[2], q[3]);
    }

    public double[] getOrientation() {
        return getOrientation(this.level);
    }

    public double[] getOrientation(@Nullable Level fallbackLevel) {
        Level activeLevel = level != null ? level : fallbackLevel;
        double[] q = getWorldQuaternion(fallbackLevel);
        Direction forward = getForwardDirection();
        AttitudeTracker attitude = tracker();
        boolean before = attitude.isOverTop();
        double[] out = attitude.update(q[0], q[1], q[2], q[3], forward.getStepX(), forward.getStepZ(),
                activeLevel != null ? activeLevel.getGameTime() : 0L);
        if (before != attitude.isOverTop() && level != null && !level.isClientSide()) {
            setChanged();
        }
        return out;
    }

    private AttitudeTracker tracker() {
        if (tracker == null) {
            tracker = new AttitudeTracker();
        }
        return tracker;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (tracker().isOverTop()) {
            tag.putBoolean(OVER_TOP, true);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        tracker().setOverTop(tag.getBoolean(OVER_TOP));
    }

    public static double[] computeOrientation(double qx, double qy, double qz, double qw, @Nullable Direction forward) {
        Direction dir = forward != null && forward.getAxis().isHorizontal() ? forward : Direction.NORTH;
        return AngleMath.orientation(qx, qy, qz, qw, dir.getStepX(), dir.getStepZ());
    }
}
