package com.radiologistics.create.block;

import com.radiologistics.create.registry.ModBlockEntities;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

public class ServoMotorBlockEntity extends com.simibubi.create.content.kinetics.transmission.SplitShaftBlockEntity implements IComputerLinkable {
    private BlockPos computerPos = null;
    private float rotationRatio = 0.0f;
    private float lastReportedModifier = 0.0f;
    private double currentAngle = 0.0;
    private double targetAngle = 0.0;
    private boolean angleControlActive = false;

    public ServoMotorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SERVO_MOTOR.get(), pos, state);
    }

    @Override
    public BlockPos getComputerPos() {
        return computerPos;
    }

    @Override
    public void setComputerPos(BlockPos pos) {
        this.computerPos = pos;
    }

    public void copyControlStateFrom(ServoMotorBlockEntity other) {
        this.computerPos = other.computerPos;
        this.rotationRatio = other.rotationRatio;
        this.currentAngle = other.currentAngle;
        this.targetAngle = other.targetAngle;
        this.angleControlActive = other.angleControlActive;
    }

    public float getRotationRatio() {
        return rotationRatio;
    }

    public void setRotationRatio(float ratio) {
        if (angleControlActive) {
            return;
        }
        setRotationRatioInternal(ratio);
    }

    public void setRotationRatioInternal(float ratio) {
        ratio = Math.max(-1.0f, Math.min(1.0f, ratio));
        if (Math.abs(this.rotationRatio - ratio) > 0.0001f) {
            this.rotationRatio = ratio;
            setChanged();
            if (level != null && !level.isClientSide()) {
                detachKinetics();
                com.simibubi.create.content.kinetics.RotationPropagator.handleAdded(level, worldPosition, this);
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            }
        }
    }

    public void setTargetAngleFromComputer(double targetAngle) {
        if (Double.isNaN(targetAngle) || Double.isInfinite(targetAngle)) {
            return;
        }
        this.targetAngle = (targetAngle % 360.0 + 360.0) % 360.0;
        this.angleControlActive = true;
        setChanged();
    }

    public double getTargetAngleFromComputer() {
        return (targetAngle % 360.0 + 360.0) % 360.0;
    }

    public double getActualCurrentAngle() {
        return (currentAngle % 360.0 + 360.0) % 360.0;
    }

    public boolean isAngleControlActive() {
        return angleControlActive;
    }

    public void setAngleControlActive(boolean active) {
        if (this.angleControlActive != active) {
            this.angleControlActive = active;
            setChanged();
        }
    }

    @Override
    public float getRotationSpeedModifier(net.minecraft.core.Direction face) {
        if (hasSource() && face == getSourceFacing()) {
            return 1.0f;
        }
        BlockState state = getBlockState();
        if (!state.hasProperty(ServoMotorBlock.FACING)) return 1.0f;
        net.minecraft.core.Direction facing = state.getValue(ServoMotorBlock.FACING);
        if (face == facing) {
            return rotationRatio;
        }
        return 1.0f;
    }

    @Override
    public void tick() {
        super.tick();

        if (level != null && !level.isClientSide()) {
            if (angleControlActive) {
                double diff = (targetAngle - currentAngle) % 360.0;
                diff = (diff + 540.0) % 360.0 - 180.0;

                float inputSpeed = getSpeed();
                if (Math.abs(inputSpeed) < 0.001f) {
                    setRotationRatioInternal(0.0f);
                } else if (Math.abs(diff) <= 0.001) {
                    setRotationRatioInternal(0.0f);
                    currentAngle = targetAngle;
                } else {
                    double degPerTickAtFull = inputSpeed * 0.3;
                    double neededRatio = diff / degPerTickAtFull;
                    float clampedRatio = (float) Math.max(-1.0, Math.min(1.0, neededRatio));
                    setRotationRatioInternal(clampedRatio);

                    double step = inputSpeed * clampedRatio * 0.3;
                    currentAngle = (currentAngle + step) % 360.0;
                    if (currentAngle < 0) currentAngle += 360.0;

                    if (Math.abs(diff) <= Math.abs(degPerTickAtFull)) {
                        currentAngle = targetAngle;
                    }
                }
            } else {
                float outputSpeed = getSpeed() * rotationRatio;
                currentAngle = (currentAngle + outputSpeed * 0.3) % 360.0;
                if (currentAngle < 0) currentAngle += 360.0;
            }
        }

        float currentModifier = 0.0f;
        BlockState state = getBlockState();
        if (state.hasProperty(ServoMotorBlock.FACING)) {
            net.minecraft.core.Direction facing = state.getValue(ServoMotorBlock.FACING);
            currentModifier = getRotationSpeedModifier(facing);
        }
        if (Math.abs(currentModifier - lastReportedModifier) > 0.001f) {
            lastReportedModifier = currentModifier;
            if (level != null && !level.isClientSide()) {
                detachKinetics();
                com.simibubi.create.content.kinetics.RotationPropagator.handleAdded(level, worldPosition, this);
            }
        }
    }

    public void setSpeed(float speed) {
        this.speed = speed;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putFloat("rotationRatio", rotationRatio);
        tag.putDouble("currentAngle", currentAngle);
        tag.putDouble("targetAngle", targetAngle);
        tag.putBoolean("angleControlActive", angleControlActive);

        if (computerPos != null) {
            CompoundTag offsetTag = new CompoundTag();
            offsetTag.putInt("dx", computerPos.getX() - worldPosition.getX());
            offsetTag.putInt("dy", computerPos.getY() - worldPosition.getY());
            offsetTag.putInt("dz", computerPos.getZ() - worldPosition.getZ());
            tag.put("computerPosRelative", offsetTag);
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        if (tag.contains("rotationRatio")) {
            rotationRatio = tag.getFloat("rotationRatio");
        } else {
            rotationRatio = 0.0f;
        }

        currentAngle = tag.contains("currentAngle") ? tag.getDouble("currentAngle") : 0.0;
        targetAngle = tag.contains("targetAngle") ? tag.getDouble("targetAngle") : 0.0;
        angleControlActive = tag.getBoolean("angleControlActive");

        if (tag.contains("computerPosRelative")) {
            CompoundTag offsetTag = tag.getCompound("computerPosRelative");
            int dx = offsetTag.getInt("dx");
            int dy = offsetTag.getInt("dy");
            int dz = offsetTag.getInt("dz");
            computerPos = new BlockPos(worldPosition.getX() + dx, worldPosition.getY() + dy, worldPosition.getZ() + dz);
        } else if (tag.contains("computerPos")) {
            computerPos = BlockPos.of(tag.getLong("computerPos"));
        } else {
            computerPos = null;
        }
    }

    @Override
    public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        write(tag, registries, true);
        return tag;
    }

    @Override
    public void onDataPacket(net.minecraft.network.Connection connection, net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket packet, HolderLookup.Provider lookupProvider) {
        CompoundTag tag = packet.getTag();
        if (tag != null) {
            read(tag, lookupProvider, true);
        }
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider lookupProvider) {
        read(tag, lookupProvider, true);
    }
}
