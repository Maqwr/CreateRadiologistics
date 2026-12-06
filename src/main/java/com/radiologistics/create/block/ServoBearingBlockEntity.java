package com.radiologistics.create.block;

import com.radiologistics.create.registry.ModBlockEntities;
import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.simulated_team.simulated.content.blocks.swivel_bearing.SwivelBearingBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public class ServoBearingBlockEntity extends SwivelBearingBlockEntity implements IServoBearing {
    private static Field TARGET_ANGLE_FIELD;
    private static Field LAST_TARGET_ANGLE_FIELD;
    private static Field HANDLE_FIELD;
    private static Field SEQUENCED_ANGLE_LIMIT_FIELD;
    private static Method GET_CONTAINING_METHOD;
    private static Method GET_ATTACHED_METHOD;

    private static Object DEFAULT_AXIS;
    private static Method SET_MOTOR_METHOD;
    private static Method SET_CONTACTS_ENABLED_METHOD;
    private static Method IS_VALID_METHOD;
    private static Method WAKE_UP_METHOD;

    static {
        try {
            TARGET_ANGLE_FIELD = SwivelBearingBlockEntity.class.getDeclaredField("targetAngleDegrees");
            TARGET_ANGLE_FIELD.setAccessible(true);
        } catch (Exception ignored) {}
        try {
            LAST_TARGET_ANGLE_FIELD = SwivelBearingBlockEntity.class.getDeclaredField("lastTargetAngleDegrees");
            LAST_TARGET_ANGLE_FIELD.setAccessible(true);
        } catch (Exception ignored) {}
        try {
            HANDLE_FIELD = SwivelBearingBlockEntity.class.getDeclaredField("handle");
            HANDLE_FIELD.setAccessible(true);
        } catch (Exception ignored) {}
        try {
            SEQUENCED_ANGLE_LIMIT_FIELD = SwivelBearingBlockEntity.class.getDeclaredField("sequencedAngleLimit");
            SEQUENCED_ANGLE_LIMIT_FIELD.setAccessible(true);
        } catch (Exception ignored) {}
        try {
            GET_CONTAINING_METHOD = SwivelBearingBlockEntity.class.getDeclaredMethod("getContainingSubLevel");
            GET_CONTAINING_METHOD.setAccessible(true);
        } catch (Exception ignored) {}
        try {
            GET_ATTACHED_METHOD = SwivelBearingBlockEntity.class.getDeclaredMethod("getAttachedSubLevel");
            GET_ATTACHED_METHOD.setAccessible(true);
        } catch (Exception ignored) {}
    }

    private static void initHandleReflection(Class<?> handleClass) {
        if (SET_MOTOR_METHOD != null) return;
        try {
            Field axisField = handleClass.getField("DEFAULT_AXIS");
            DEFAULT_AXIS = axisField.get(null);
        } catch (Exception ignored) {}
        try {
            IS_VALID_METHOD = handleClass.getMethod("isValid");
            IS_VALID_METHOD.setAccessible(true);
        } catch (Exception ignored) {}
        for (Method m : handleClass.getMethods()) {
            if (m.getName().equals("setMotor") && m.getParameterCount() == 6) {
                m.setAccessible(true);
                SET_MOTOR_METHOD = m;
            } else if (m.getName().equals("setContactsEnabled") && m.getParameterCount() == 1) {
                m.setAccessible(true);
                SET_CONTACTS_ENABLED_METHOD = m;
            }
        }
    }

    private static void initPipelineReflection(Class<?> pipelineClass) {
        if (WAKE_UP_METHOD != null) return;
        for (Method m : pipelineClass.getMethods()) {
            if (m.getName().equals("wakeUp") && m.getParameterCount() == 1) {
                m.setAccessible(true);
                WAKE_UP_METHOD = m;
                break;
            }
        }
    }

    private BlockPos computerPos = null;
    private double computerTargetAngle = 0.0;
    private boolean hasComputerTarget = false;

    public ServoBearingBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SERVO_BEARING.get(), pos, state);
    }

    @Override
    public BlockPos getComputerPos() {
        return computerPos;
    }

    @Override
    public void setComputerPos(BlockPos pos) {
        this.computerPos = pos;
    }

    public void setTargetAngleFromComputer(double targetAngle) {
        if (Double.isNaN(targetAngle) || Double.isInfinite(targetAngle)) {
            return;
        }
        this.computerTargetAngle = (targetAngle % 360.0 + 360.0) % 360.0;
        this.hasComputerTarget = true;
        setChanged();
    }

    public void setTargetAngleFromComputer(double targetAngle, float speedLimit) {
        setTargetAngleFromComputer(targetAngle);
    }

    public double getTargetAngleFromComputer() {
        return (computerTargetAngle % 360.0 + 360.0) % 360.0;
    }

    public boolean hasComputerTarget() {
        return hasComputerTarget;
    }

    public void clearComputerTarget() {
        this.hasComputerTarget = false;
        setChanged();
    }

    private static Method POSE_METHOD;
    private static Method ORIENTATION_METHOD;

    private static org.joml.Quaterniondc getSubLevelOrientation(Object subLevel) {
        if (subLevel == null) return null;
        try {
            if (POSE_METHOD == null) {
                POSE_METHOD = subLevel.getClass().getMethod("logicalPose");
                POSE_METHOD.setAccessible(true);
            }
            Object pose = POSE_METHOD.invoke(subLevel);
            if (pose == null) return null;
            if (ORIENTATION_METHOD == null) {
                ORIENTATION_METHOD = pose.getClass().getMethod("orientation");
                ORIENTATION_METHOD.setAccessible(true);
            }
            return (org.joml.Quaterniondc) ORIENTATION_METHOD.invoke(pose);
        } catch (Exception ignored) {
            return null;
        }
    }

    public double getActualCurrentAngle() {
        if (!isAssembled() || level == null) {
            return (getTargetAngleDegrees() % 360.0 + 360.0) % 360.0;
        }
        try {
            Object attachedSubLevel = null;
            if (GET_ATTACHED_METHOD != null) {
                attachedSubLevel = GET_ATTACHED_METHOD.invoke(this);
            }
            if (attachedSubLevel == null) {
                java.util.UUID subId = getSubLevelID();
                if (subId != null) {
                    SubLevelContainer container = SubLevelContainer.getContainer(level);
                    if (container != null) {
                        attachedSubLevel = container.getSubLevel(subId);
                    }
                }
            }
            if (attachedSubLevel == null) {
                return (getTargetAngleDegrees() % 360.0 + 360.0) % 360.0;
            }

            org.joml.Quaterniondc attachedRot = getSubLevelOrientation(attachedSubLevel);
            if (attachedRot == null) {
                return (getTargetAngleDegrees() % 360.0 + 360.0) % 360.0;
            }

            BlockPos platePos = getPlatePos();
            BlockState plateState = platePos != null ? level.getBlockState(platePos) : null;
            if (plateState == null || (!plateState.is(dev.simulated_team.simulated.index.SimBlocks.SWIVEL_BEARING_LINK_BLOCK.get())
                    && !plateState.is(com.radiologistics.create.registry.ModBlocks.SERVO_BEARING_PLATE.get()))) {
                return (getTargetAngleDegrees() % 360.0 + 360.0) % 360.0;
            }

            org.joml.Quaterniond baseSubLevelRot = new org.joml.Quaterniond();
            org.joml.Quaterniond bearingFacingRot = new org.joml.Quaterniond(getBlockState().getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING).getRotation());
            org.joml.Quaterniond plateFacingRot = new org.joml.Quaterniond(plateState.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING).getRotation());
            org.joml.Quaterniond attachedSubLevelRot = new org.joml.Quaterniond(attachedRot);

            Object containingSubLevel = null;
            if (GET_CONTAINING_METHOD != null) {
                containingSubLevel = GET_CONTAINING_METHOD.invoke(this);
            }
            if (containingSubLevel != null) {
                org.joml.Quaterniondc containingRot = getSubLevelOrientation(containingSubLevel);
                if (containingRot != null) {
                    baseSubLevelRot.set(containingRot);
                }
            }

            org.joml.Quaterniond q = new org.joml.Quaterniond(baseSubLevelRot)
                .mul(bearingFacingRot)
                .conjugate()
                .mul(new org.joml.Quaterniond(attachedSubLevelRot).mul(plateFacingRot));

            net.minecraft.world.phys.Vec3 axis = new net.minecraft.world.phys.Vec3(0, 1, 0);
            net.minecraft.world.phys.Vec3 qVec = new net.minecraft.world.phys.Vec3(q.x(), q.y(), q.z());
            double dot = axis.dot(qVec);
            double angleDeg = -2.0 * (double) ((float) Math.toDegrees(Math.atan2(-dot, q.w())));
            return (angleDeg % 360.0 + 360.0) % 360.0;
        } catch (Throwable t) {
            return (getTargetAngleDegrees() % 360.0 + 360.0) % 360.0;
        }
    }

    @Override
    public void tick() {
        double current = (getTargetAngleDegrees() % 360.0 + 360.0) % 360.0;
        if (SEQUENCED_ANGLE_LIMIT_FIELD != null) {
            try {
                SEQUENCED_ANGLE_LIMIT_FIELD.setDouble(this, 0.0);
            } catch (Exception ignored) {}
        }
        super.tick();

        if (TARGET_ANGLE_FIELD != null) {
            try {
                com.simibubi.create.content.kinetics.base.KineticBlockEntity extra = getExtraKinetics();
                float extraSpeed = extra != null ? Math.abs(extra.getSpeed()) : 0.0f;
                float rpm = extraSpeed;

                float maxSpeedConfig = ((Number) dev.simulated_team.simulated.service.SimConfigService.INSTANCE.server().blocks.maxSwivelBearingSpeed.get()).floatValue();
                float clampedRpm = Math.min(rpm, maxSpeedConfig);
                double kineticDegPerTick = Math.abs(com.simibubi.create.content.kinetics.base.KineticBlockEntity.convertToAngular(clampedRpm));

                if (!hasComputerTarget) {
                    double actual = getActualCurrentAngle();
                    TARGET_ANGLE_FIELD.setDouble(this, actual);
                    if (LAST_TARGET_ANGLE_FIELD != null) {
                        LAST_TARGET_ANGLE_FIELD.setDouble(this, actual);
                    }
                } else if (kineticDegPerTick <= 0.0001) {
                    TARGET_ANGLE_FIELD.setDouble(this, current);
                    if (LAST_TARGET_ANGLE_FIELD != null) {
                        LAST_TARGET_ANGLE_FIELD.setDouble(this, current);
                    }
                } else if (level != null && !level.isClientSide()) {
                    double target = (computerTargetAngle % 360.0 + 360.0) % 360.0;
                    double diff = target - current;
                    diff = (diff % 360.0 + 540.0) % 360.0 - 180.0;

                    double next;
                    if (Math.abs(diff) <= kineticDegPerTick) {
                        next = current + diff;
                    } else {
                        next = current + Math.signum(diff) * kineticDegPerTick;
                    }
                    next = (next % 360.0 + 360.0) % 360.0;

                    if (LAST_TARGET_ANGLE_FIELD != null) {
                        LAST_TARGET_ANGLE_FIELD.setDouble(this, current);
                    }
                    TARGET_ANGLE_FIELD.setDouble(this, next);
                    if (Math.abs(diff) > 0.0001) {
                        wakeUpPhysics();
                    }
                } else {
                    TARGET_ANGLE_FIELD.setDouble(this, current);
                    if (LAST_TARGET_ANGLE_FIELD != null) {
                        LAST_TARGET_ANGLE_FIELD.setDouble(this, current);
                    }
                }
            } catch (Exception ignored) {}
        }
    }

    @Override
    public void updateServoCoefficients() {
        if (!isAssembled() || level == null) return;
        try {
            Object handle = null;
            if (HANDLE_FIELD != null) {
                handle = HANDLE_FIELD.get(this);
            }
            if (handle == null) return;

            initHandleReflection(handle.getClass());

            if (IS_VALID_METHOD != null && !((Boolean) IS_VALID_METHOD.invoke(handle))) return;

            Object containing = null;
            Object attached = null;
            if (GET_CONTAINING_METHOD != null) {
                containing = GET_CONTAINING_METHOD.invoke(this);
            }
            if (GET_ATTACHED_METHOD != null) {
                attached = GET_ATTACHED_METHOD.invoke(this);
            }

            net.minecraft.core.Direction facing = getBlockState().getValue(dev.simulated_team.simulated.content.blocks.swivel_bearing.SwivelBearingBlock.FACING);
            net.minecraft.core.Vec3i normal = facing.getNormal();
            org.joml.Vector3d normalD = new org.joml.Vector3d(normal.getX(), normal.getY(), normal.getZ());
            double inertia1 = Double.MAX_VALUE;
            double inertia2 = Double.MAX_VALUE;
            org.joml.Vector3d temp = new org.joml.Vector3d();

            if (containing != null) {
                try {
                    Method getMassTracker = containing.getClass().getMethod("getMassTracker");
                    Object tracker = getMassTracker.invoke(containing);
                    Method getTensor = tracker.getClass().getMethod("getInertiaTensor");
                    org.joml.Matrix3dc tensor = (org.joml.Matrix3dc) getTensor.invoke(tracker);
                    tensor.transform(normalD, temp);
                    inertia1 = temp.dot(normalD);
                } catch (Exception ignored) {}
            }
            if (attached != null) {
                try {
                    Method getMassTracker = attached.getClass().getMethod("getMassTracker");
                    Object tracker = getMassTracker.invoke(attached);
                    Method getTensor = tracker.getClass().getMethod("getInertiaTensor");
                    org.joml.Matrix3dc tensor = (org.joml.Matrix3dc) getTensor.invoke(tracker);
                    tensor.transform(normalD, temp);
                    inertia2 = temp.dot(normalD);
                } catch (Exception ignored) {}
            }

            double minInertia = (containing != null && attached != null) ? Math.max(inertia1, inertia2) : Math.min(inertia1, inertia2);
            double inertia = Math.max(10.0, minInertia);

            SubLevelContainer container = SubLevelContainer.getContainer(level);
            if (!(container instanceof ServerSubLevelContainer serverContainer)) return;
            var physicsSystem = serverContainer.physicsSystem();

            double stiffness = 100000.0 * inertia;
            double damping = 10000.0 * inertia;
            try {
                stiffness = ((Number) dev.simulated_team.simulated.service.SimConfigService.INSTANCE.server().physics.swivelBearingStiffness.get()).doubleValue() * inertia;
                damping = ((Number) dev.simulated_team.simulated.service.SimConfigService.INSTANCE.server().physics.swivelBearingDamping.get()).doubleValue() * inertia;
            } catch (Exception ignored) {}

            double lastAngle = LAST_TARGET_ANGLE_FIELD != null ? LAST_TARGET_ANGLE_FIELD.getDouble(this) : getTargetAngleDegrees();
            double currentAngle = getTargetAngleDegrees();
            double targetAngleInDegrees = net.createmod.catnip.math.AngleHelper.angleLerp(physicsSystem.getPartialPhysicsTick(), lastAngle, currentAngle);
            targetAngleInDegrees = (targetAngleInDegrees % 360.0 + 540.0) % 360.0 - 180.0;
            float targetAngleInRadians = net.createmod.catnip.math.AngleHelper.rad(targetAngleInDegrees);

            if (SET_MOTOR_METHOD != null) {
                SET_MOTOR_METHOD.invoke(handle, DEFAULT_AXIS, (double) targetAngleInRadians, stiffness, damping, false, 0.0);
            }

            if (SET_CONTACTS_ENABLED_METHOD != null) {
                SET_CONTACTS_ENABLED_METHOD.invoke(handle, false);
            }
        } catch (Exception e) {
            super.updateServoCoefficients();
        }
    }

    private void wakeUpPhysics() {
        if (level == null || level.isClientSide()) return;
        try {
            SubLevelContainer container = SubLevelContainer.getContainer(level);
            if (container instanceof ServerSubLevelContainer serverContainer) {
                Object pipeline = serverContainer.physicsSystem().getPipeline();
                initPipelineReflection(pipeline.getClass());
                if (WAKE_UP_METHOD != null) {
                    if (GET_CONTAINING_METHOD != null) {
                        Object containing = GET_CONTAINING_METHOD.invoke(this);
                        if (containing != null) {
                            WAKE_UP_METHOD.invoke(pipeline, containing);
                        }
                    }
                    if (GET_ATTACHED_METHOD != null) {
                        Object attached = GET_ATTACHED_METHOD.invoke(this);
                        if (attached != null) {
                            WAKE_UP_METHOD.invoke(pipeline, attached);
                        }
                    }
                }
            }
        } catch (Exception ignored) {}
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putDouble("computerTargetAngle", computerTargetAngle);
        tag.putBoolean("hasComputerTarget", hasComputerTarget);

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
        if (tag.contains("computerTargetAngle")) {
            computerTargetAngle = tag.getDouble("computerTargetAngle");
        }
        if (tag.contains("hasComputerTarget")) {
            hasComputerTarget = tag.getBoolean("hasComputerTarget");
        }

        if (tag.contains("computerPosRelative")) {
            CompoundTag offsetTag = tag.getCompound("computerPosRelative");
            int dx = offsetTag.getInt("dx");
            int dy = offsetTag.getInt("dy");
            int dz = offsetTag.getInt("dz");
            this.computerPos = worldPosition.offset(dx, dy, dz);
        } else if (tag.contains("computerPos")) {
            this.computerPos = BlockPos.of(tag.getLong("computerPos"));
        } else {
            this.computerPos = null;
        }
    }
}
