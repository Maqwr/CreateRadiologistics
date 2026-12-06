package com.radiologistics.create.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import com.radiologistics.create.node.AngleMath;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;

public class CBCIntegrationHelper {

    public static class CannonInfo {
        public boolean isAssembled = false;
        public boolean isLoaded = false;
        public String projectile = "";
        public float charges = 0.0f;
        public int barrelLength = 0;
        public float muzzleVelocity = 0.0f;
        public float spread = 0.0f;
        public double pitch = 0.0;
        public double yaw = 0.0;
    }

    public static double[] getCannonAngles(Level level, BlockPos pos) {
        if (level == null || pos == null) return null;
        BlockEntity be = com.radiologistics.create.block.MainComputerBlockEntity.resolveBlockEntity(level, pos);
        if (be == null || !be.getClass().getName().contains("CannonMountBlockEntity")) {
            return null;
        }
        return readCannonAngles(level, be);
    }

    private static double[] readCannonAngles(Level level, BlockEntity be) {
        double[] aim = getWorldAim(level, be);
        if (aim != null) {
            return aim;
        }
        double pitch = 0.0;
        double yaw = 0.0;
        try {
            Field pitchField = be.getClass().getDeclaredField("cannonPitch");
            Field yawField = be.getClass().getDeclaredField("cannonYaw");
            pitchField.setAccessible(true);
            yawField.setAccessible(true);
            pitch = pitchField.getFloat(be);
            yaw = yawField.getFloat(be);
        } catch (Exception e) {
            try {
                Method getPitchMethod = be.getClass().getMethod("getPitchOffset", float.class);
                Method getYawMethod = be.getClass().getMethod("getYawOffset", float.class);
                pitch = ((Number) getPitchMethod.invoke(be, 1.0f)).doubleValue();
                yaw = ((Number) getYawMethod.invoke(be, 1.0f)).doubleValue();
            } catch (Exception ignored) {}
        }
        return new double[]{AngleMath.wrap180(yaw), AngleMath.clampPitch(pitch)};
    }

    public static double[] getWorldAim(Level level, BlockEntity be) {
        if (be == null) return null;
        try {
            Method getContraptionMethod = be.getClass().getMethod("getContraption");
            Object entity = getContraptionMethod.invoke(be);
            if (entity == null) return null;
            Method getInitial = entity.getClass().getMethod("getInitialOrientation");
            Method apply = entity.getClass().getMethod("applyRotation", Vec3.class, float.class);
            Object dirObj = getInitial.invoke(entity);
            if (!(dirObj instanceof Direction dir)) return null;
            Object out = apply.invoke(entity, new Vec3(dir.getStepX(), dir.getStepY(), dir.getStepZ()), 1.0f);
            if (!(out instanceof Vec3 v)) return null;
            double[] world = new double[]{v.x, v.y, v.z};
            Level activeLevel = be.getLevel() != null ? be.getLevel() : level;
            double[] q = SableIntegrationHelper.getContraptionQuaternion(activeLevel, be.getBlockPos());
            if (q != null && q.length >= 4) {
                world = AngleMath.rotate(AngleMath.normalizeQuaternion(q[0], q[1], q[2], q[3]), world[0], world[1], world[2]);
            }
            return new double[]{AngleMath.heading(world[0], world[2]), AngleMath.elevation(world[0], world[1], world[2])};
        } catch (Throwable t) {
            return null;
        }
    }

    public static CannonInfo getCannonInfo(Level level, BlockPos pos) {
        CannonInfo info = new CannonInfo();
        if (level == null || pos == null || !level.isLoaded(pos)) return info;

        BlockEntity be = com.radiologistics.create.block.MainComputerBlockEntity.resolveBlockEntity(level, pos);
        if (be == null || !be.getClass().getName().contains("CannonMountBlockEntity")) {
            return info;
        }

        double[] angles = readCannonAngles(level, be);
        info.yaw = angles[0];
        info.pitch = angles[1];

        try {
            Method getContraptionMethod = be.getClass().getMethod("getContraption");
            Object contraptionEntity = getContraptionMethod.invoke(be);
            if (contraptionEntity == null) {
                return info;
            }

            Method getInnerContraptionMethod = contraptionEntity.getClass().getMethod("getContraption");
            Object contraption = getInnerContraptionMethod.invoke(contraptionEntity);
            if (contraption == null) {
                return info;
            }

            info.isAssembled = true;

            try {
                Field frontLenField = contraption.getClass().getField("frontExtensionLength");
                Field backLenField = contraption.getClass().getField("backExtensionLength");
                frontLenField.setAccessible(true);
                backLenField.setAccessible(true);
                int front = frontLenField.getInt(contraption);
                int back = backLenField.getInt(contraption);
                info.barrelLength = front + back + 1;
            } catch (Exception e) {
                try {
                    Field frontLenField = contraption.getClass().getSuperclass().getDeclaredField("frontExtensionLength");
                    Field backLenField = contraption.getClass().getSuperclass().getDeclaredField("backExtensionLength");
                    frontLenField.setAccessible(true);
                    backLenField.setAccessible(true);
                    int front = frontLenField.getInt(contraption);
                    int back = backLenField.getInt(contraption);
                    info.barrelLength = front + back + 1;
                } catch (Exception ignored) {}
            }

            if (contraption.getClass().getName().contains("MountedBigCannonContraption")) {
                inspectBigCannon(contraption, info);
            } else if (contraption.getClass().getName().contains("MountedAutocannonContraption")) {
                inspectAutocannon(contraption, info);
            }

        } catch (Exception ignored) {}

        return info;
    }

    private static void inspectBigCannon(Object contraption, CannonInfo info) {
        try {
            Field startPosField = null;
            Field orientationField = null;
            Field presentBeField = null;

            Class<?> c = contraption.getClass();
            while (c != null && (startPosField == null || orientationField == null || presentBeField == null)) {
                try { if (startPosField == null) startPosField = c.getDeclaredField("startPos"); } catch (Exception ignored) {}
                try { if (orientationField == null) orientationField = c.getDeclaredField("initialOrientation"); } catch (Exception ignored) {}
                try { if (presentBeField == null) presentBeField = c.getDeclaredField("presentBlockEntities"); } catch (Exception ignored) {}
                c = c.getSuperclass();
            }

            if (startPosField == null || orientationField == null || presentBeField == null) return;

            startPosField.setAccessible(true);
            orientationField.setAccessible(true);
            presentBeField.setAccessible(true);

            BlockPos startPos = (BlockPos) startPosField.get(contraption);
            Direction orientation = (Direction) orientationField.get(contraption);
            Map<?, ?> presentBlockEntities = (Map<?, ?>) presentBeField.get(contraption);

            if (startPos == null || orientation == null || presentBlockEntities == null) return;

            float totalCharges = 0.0f;
            float spread = 0.0f;
            String projectileName = "";
            boolean foundProjectile = false;

            BlockPos current = startPos.relative(orientation.getOpposite());
            int maxScan = info.barrelLength > 0 ? info.barrelLength + 3 : 66;
            for (int i = 0; i < maxScan; i++) {
                Object cbe = presentBlockEntities.get(current);
                if (cbe instanceof rbasamoyai.createbigcannons.cannons.big_cannons.IBigCannonBlockEntity ||
                    (cbe != null && rbasamoyai.createbigcannons.cannons.big_cannons.IBigCannonBlockEntity.class.isAssignableFrom(cbe.getClass()))) {
                    try {
                        Method behaviorMethod = cbe.getClass().getMethod("cannonBehavior");
                        Object behavior = behaviorMethod.invoke(cbe);
                        if (behavior != null) {
                            Method blockMethod = behavior.getClass().getMethod("block");
                            StructureBlockInfo blockInfo = (StructureBlockInfo) blockMethod.invoke(behavior);
                            if (blockInfo != null && blockInfo.state() != null) {
                                BlockState state = blockInfo.state();
                                Block block = state.getBlock();

                                if (block instanceof rbasamoyai.createbigcannons.munitions.big_cannon.propellant.BigCannonPropellantBlock propellant) {
                                    totalCharges += propellant.getChargePower(blockInfo);
                                    spread += propellant.getSpread(blockInfo);
                                } else if (block instanceof rbasamoyai.createbigcannons.munitions.big_cannon.ProjectileBlock<?> projBlock) {
                                    foundProjectile = true;
                                    projectileName = block.getName().getString();
                                }
                            }
                        }
                    } catch (Exception ignored) {}
                }
                current = current.relative(orientation);
            }

            info.charges = totalCharges;
            info.isLoaded = foundProjectile || totalCharges > 0;
            info.projectile = projectileName;
            info.spread = spread;
            info.muzzleVelocity = totalCharges > 0 ? totalCharges : (foundProjectile ? 1.0f : 0.0f);

        } catch (Exception ignored) {}
    }

    private static void inspectAutocannon(Object contraption, CannonInfo info) {
        try {
            Method getItemStorageMethod = contraption.getClass().getMethod("getItemStorage");
            IItemHandler itemHandler = (IItemHandler) getItemStorageMethod.invoke(contraption);
            if (itemHandler != null) {
                for (int slot = 0; slot < itemHandler.getSlots(); slot++) {
                    ItemStack stack = itemHandler.getStackInSlot(slot);
                    if (!stack.isEmpty()) {
                        info.isLoaded = true;
                        info.projectile = stack.getHoverName().getString();
                        info.charges = 1.0f;
                        info.muzzleVelocity = 3.0f;
                        break;
                    }
                }
            }
        } catch (Exception ignored) {}
    }
}
