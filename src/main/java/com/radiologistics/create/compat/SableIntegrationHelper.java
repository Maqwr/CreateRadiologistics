package com.radiologistics.create.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.fml.ModList;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class SableIntegrationHelper {
    public record SubLevelRayHit(
            Vec3 worldHitLocation,
            BlockPos worldPos,
            BlockPos localPos,
            Level subLevelLevel,
            BlockState state,
            double distance
    ) {}

    private static final boolean IS_LOADED = checkLoaded();
    private static Class<?> subLevelClass;
    private static Method getLevelMethod;
    private static Object companionInstance;
    private static Method projectMethod;
    private static Method getContainingMethod;
    private static Method getAllIntersectingMethod;
    private static Method isInPlotGridMethod;
    private static Class<?> subLevelAccessClass;
    private static Constructor<?> boundingBox3dCtor;
    private static Method subLevelBoundingBoxMethod;
    private static Method bboxToMojangMethod;
    private static Method poseTransformPosMethod;
    private static Method poseTransformPosInvMethod;
    private static Method subLevelIdMethod;
    private static Method subLevelNameMethod;
    private static final Map<Class<?>, Method> POSE_METHOD_CACHE = new ConcurrentHashMap<>();
    private static final Map<Class<?>, Method> ROT_METHOD_CACHE = new ConcurrentHashMap<>();
    private static final Map<Class<?>, Method> POSE_TRANSFORM_CACHE = new ConcurrentHashMap<>();
    private static final Map<Class<?>, Method> POSE_TRANSFORM_INV_CACHE = new ConcurrentHashMap<>();

    private static boolean checkLoaded() {
        try {
            if (ModList.get() != null) {
                return ModList.get().isLoaded("sable");
            }
        } catch (Throwable ignored) {}
        try {
            Class.forName("dev.ryanhcode.sable.companion.SableCompanion");
            return true;
        } catch (Throwable ignored) {}
        return false;
    }

    static {
        if (IS_LOADED) {
            try {
                subLevelClass = Class.forName("dev.ryanhcode.sable.sublevel.SubLevel");
                getLevelMethod = subLevelClass.getMethod("getLevel");
            } catch (Throwable ignored) {}
            try {
                subLevelAccessClass = Class.forName("dev.ryanhcode.sable.companion.SubLevelAccess");
                try {
                    subLevelBoundingBoxMethod = subLevelAccessClass.getMethod("boundingBox");
                    subLevelBoundingBoxMethod.setAccessible(true);
                } catch (Throwable ignored) {}
            } catch (Throwable ignored) {}
            try {
                Class<?> companionClass = Class.forName("dev.ryanhcode.sable.companion.SableCompanion");
                companionInstance = companionClass.getField("INSTANCE").get(null);
                try {
                    projectMethod = companionClass.getMethod("projectOutOfSubLevel", Level.class, Vec3.class);
                } catch (Throwable ignored) {}
                try {
                    getContainingMethod = companionClass.getMethod("getContaining", Level.class, Vec3i.class);
                } catch (Throwable ignored) {}
                try {
                    isInPlotGridMethod = companionClass.getMethod("isInPlotGrid", Level.class, Vec3i.class);
                } catch (Throwable ignored) {}
                try {
                    Class<?> bboxInterface = Class.forName("dev.ryanhcode.sable.companion.math.BoundingBox3dc");
                    Class<?> bboxClass = Class.forName("dev.ryanhcode.sable.companion.math.BoundingBox3d");
                    boundingBox3dCtor = bboxClass.getConstructor(double.class, double.class, double.class, double.class, double.class, double.class);
                    getAllIntersectingMethod = companionClass.getMethod("getAllIntersecting", Level.class, bboxInterface);
                    bboxToMojangMethod = bboxInterface.getMethod("toMojang");
                    bboxToMojangMethod.setAccessible(true);
                } catch (Throwable ignored) {}
            } catch (Throwable ignored) {}
            try {
                Class<?> poseInterface = Class.forName("dev.ryanhcode.sable.companion.math.Pose3dc");
                poseTransformPosMethod = poseInterface.getMethod("transformPosition", Vec3.class);
                poseTransformPosMethod.setAccessible(true);
                poseTransformPosInvMethod = poseInterface.getMethod("transformPositionInverse", Vec3.class);
                poseTransformPosInvMethod.setAccessible(true);
            } catch (Throwable ignored) {}
            try {
                subLevelIdMethod = subLevelClass.getMethod("getUniqueId");
                subLevelNameMethod = subLevelClass.getMethod("getName");
            } catch (Throwable ignored) {}
        }
    }

    public static String getSubLevelName(Level level, Vec3 near, String uniqueId) {
        if (!IS_LOADED || level == null || near == null || uniqueId == null || companionInstance == null
                || getAllIntersectingMethod == null || boundingBox3dCtor == null || subLevelIdMethod == null || subLevelNameMethod == null) return null;
        try {
            Object box = boundingBox3dCtor.newInstance(near.x - 2, near.y - 2, near.z - 2, near.x + 2, near.y + 2, near.z + 2);
            Object found = getAllIntersectingMethod.invoke(companionInstance, getParentLevel(level), box);
            if (!(found instanceof Iterable<?> subLevels)) return null;
            for (Object sub : subLevels) {
                if (sub == null || !uniqueId.equals(String.valueOf(subLevelIdMethod.invoke(sub)))) continue;
                Object name = subLevelNameMethod.invoke(sub);
                return name instanceof String text && !text.isBlank() ? text.strip() : null;
            }
        } catch (Throwable ignored) {}
        return null;
    }

    public static boolean isLoaded() {
        return IS_LOADED;
    }

    public static boolean isSubLevel(Level level) {
        if (!IS_LOADED || level == null) return false;
        return isSubLevelObject(level);
    }

    private static boolean isSubLevelObject(Object obj) {
        if (obj == null) return false;
        if (subLevelClass != null && subLevelClass.isInstance(obj)) return true;
        if (subLevelAccessClass != null && subLevelAccessClass.isInstance(obj)) return true;
        Class<?> curr = obj.getClass();
        while (curr != null) {
            if (isSableSubLevelTypeName(curr.getName())) {
                return true;
            }
            for (Class<?> iface : curr.getInterfaces()) {
                if (isSableSubLevelTypeName(iface.getName())) {
                    return true;
                }
            }
            curr = curr.getSuperclass();
        }
        return false;
    }

    private static boolean isSableSubLevelTypeName(String name) {
        return name.equals("dev.ryanhcode.sable.sublevel.SubLevel")
            || name.equals("dev.ryanhcode.sable.sublevel.ClientSubLevel")
            || name.equals("dev.ryanhcode.sable.sublevel.ServerSubLevel")
            || name.equals("dev.ryanhcode.sable.companion.SubLevelAccess");
    }

    public static Level getParentLevel(Level level) {
        if (!IS_LOADED || level == null) return level;
        Object parent = getParentObject(level);
        if (parent instanceof Level parentLevel) {
            return parentLevel;
        }
        return level;
    }

    private static Object getParentObject(Object sublevel) {
        if (sublevel == null) return null;
        try {
            if (getLevelMethod != null && subLevelClass != null && subLevelClass.isInstance(sublevel)) {
                return getLevelMethod.invoke(sublevel);
            }
            Method m = sublevel.getClass().getMethod("getLevel");
            m.setAccessible(true);
            return m.invoke(sublevel);
        } catch (Throwable ignored) {}
        return null;
    }

    public static Vec3 projectOutOfSubLevel(Level level, Vec3 center) {
        if (!IS_LOADED || level == null || center == null || projectMethod == null || companionInstance == null) return center;
        try {
            Vec3 projected = (Vec3) projectMethod.invoke(companionInstance, level, center);
            if (projected != null) return projected;
        } catch (Throwable ignored) {}
        return center;
    }

    public static boolean isInSubLevel(Level level, BlockPos pos) {
        if (!IS_LOADED || level == null || pos == null || companionInstance == null) return false;
        try {
            if (getContainingMethod != null && getContainingMethod.invoke(companionInstance, level, pos) != null) {
                return true;
            }
            if (isInPlotGridMethod != null && Boolean.TRUE.equals(isInPlotGridMethod.invoke(companionInstance, level, pos))) {
                return true;
            }
        } catch (Throwable ignored) {}
        return false;
    }

    public static Vec3[] projectRayOutOfSubLevel(Level activeLevel, BlockPos originBlockPos, Vec3 localStart, Vec3 localDir, double maxRange) {
        Vec3 safeDir = localDir.lengthSqr() > 1e-12 ? localDir.normalize() : new Vec3(0, 0, 1);
        Vec3 defaultEnd = localStart.add(safeDir.scale(maxRange));
        if (!IS_LOADED || activeLevel == null || com.radiologistics.create.Radiologistics.isServerStopping) {
            return new Vec3[]{localStart, defaultEnd};
        }

        List<Object> poses = collectSubLevelPoses(activeLevel, originBlockPos);
        Vec3[] projectedByPose = projectRayWithPoses(poses, localStart, safeDir, maxRange);
        if (projectedByPose != null) {
            return projectedByPose;
        }

        Vec3 worldStart = projectOutOfSubLevel(activeLevel, localStart);
        Vec3 worldStep = projectOutOfSubLevel(activeLevel, localStart.add(safeDir.scale(0.1)));
        Vec3 delta = worldStep.subtract(worldStart);
        Vec3 worldDir = delta.lengthSqr() > 1e-12 ? delta.normalize() : safeDir;
        return new Vec3[]{worldStart, worldStart.add(worldDir.scale(maxRange))};
    }

    public static Vec3[] projectRayWithPoses(List<?> poses, Vec3 localStart, Vec3 localDir, double maxRange) {
        if (poses == null || poses.isEmpty() || localStart == null || localDir == null) {
            return null;
        }
        Vec3 safeDir = localDir.lengthSqr() > 1e-12 ? localDir.normalize() : new Vec3(0, 0, 1);
        try {
            Vec3 worldStart = localStart;
            Vec3 worldStep = localStart.add(safeDir);
            for (Object pose : poses) {
                if (pose == null) return null;
                Vec3 nextStart = invokePoseTransform(pose, "transformPosition", poseTransformPosMethod, POSE_TRANSFORM_CACHE, worldStart);
                Vec3 nextStep = invokePoseTransform(pose, "transformPosition", poseTransformPosMethod, POSE_TRANSFORM_CACHE, worldStep);
                if (nextStart == null || nextStep == null) {
                    return null;
                }
                worldStart = nextStart;
                worldStep = nextStep;
            }
            Vec3 delta = worldStep.subtract(worldStart);
            Vec3 worldDir = delta.lengthSqr() > 1e-12 ? delta.normalize() : safeDir;
            return new Vec3[]{worldStart, worldStart.add(worldDir.scale(maxRange))};
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static SubLevelRayHit clipSubLevels(Level parentLevel, Vec3 worldStart, Vec3 worldEnd, BlockPos ignoreSensorPos) {
        if (!IS_LOADED || parentLevel == null || worldStart == null || worldEnd == null
                || companionInstance == null || getAllIntersectingMethod == null
                || boundingBox3dCtor == null) {
            return null;
        }
        try {
            double minX = Math.min(worldStart.x, worldEnd.x) - 1.0;
            double minY = Math.min(worldStart.y, worldEnd.y) - 1.0;
            double minZ = Math.min(worldStart.z, worldEnd.z) - 1.0;
            double maxX = Math.max(worldStart.x, worldEnd.x) + 1.0;
            double maxY = Math.max(worldStart.y, worldEnd.y) + 1.0;
            double maxZ = Math.max(worldStart.z, worldEnd.z) + 1.0;

            Object queryBox = boundingBox3dCtor.newInstance(minX, minY, minZ, maxX, maxY, maxZ);
            Iterable<?> subLevels = (Iterable<?>) getAllIntersectingMethod.invoke(companionInstance, parentLevel, queryBox);
            if (subLevels == null) {
                return null;
            }

            SubLevelRayHit bestHit = null;
            double bestDistSq = worldStart.distanceToSqr(worldEnd) + 1e-6;

            for (Object subObj : subLevels) {
                if (subObj == null) continue;
                Object pose = invokePose(subObj);
                if (pose == null) continue;

                Level subLevelLevel = resolveSubLevelStorageLevel(subObj, parentLevel);
                AABB subBounds = getSubLevelWorldBounds(subObj);
                SubLevelRayHit hit = clipSingleSubLevel(
                        pose,
                        subLevelLevel,
                        subBounds,
                        worldStart,
                        worldEnd,
                        ignoreSensorPos,
                        pos -> isBlockOwnedBySubLevel(subLevelLevel, pos, subObj)
                );
                if (hit == null) continue;

                double distSq = worldStart.distanceToSqr(hit.worldHitLocation());
                if (distSq < bestDistSq) {
                    bestDistSq = distSq;
                    bestHit = hit;
                }
            }
            return bestHit;
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static SubLevelRayHit clipSingleSubLevel(
            Object pose,
            Level subLevelLevel,
            AABB subWorldBounds,
            Vec3 worldStart,
            Vec3 worldEnd,
            BlockPos ignoreSensorPos,
            java.util.function.Predicate<BlockPos> ownershipCheck) {
        if (pose == null || subLevelLevel == null || worldStart == null || worldEnd == null) {
            return null;
        }
        try {
            Vec3[] worldSegment = clipSegmentToBounds(subWorldBounds, worldStart, worldEnd);
            if (worldSegment == null) return null;

            Vec3 localStart = invokePoseTransform(pose, "transformPositionInverse", poseTransformPosInvMethod, POSE_TRANSFORM_INV_CACHE, worldSegment[0]);
            Vec3 localEnd = invokePoseTransform(pose, "transformPositionInverse", poseTransformPosInvMethod, POSE_TRANSFORM_INV_CACHE, worldSegment[1]);
            if (localStart == null || localEnd == null || localStart.distanceToSqr(localEnd) < 1e-12) {
                return null;
            }

            BlockHitResult localHit = BlockGetter.traverseBlocks(localStart, localEnd, Boolean.TRUE, (ctx, pos) -> {
                if (ignoreSensorPos != null && pos.equals(ignoreSensorPos)) {
                    return null;
                }
                BlockState blockState = subLevelLevel.getBlockState(pos);
                if (blockState == null || blockState.isAir()) {
                    return null;
                }
                if (ownershipCheck != null && !ownershipCheck.test(pos)) {
                    return null;
                }
                VoxelShape shape = ClipContext.Block.OUTLINE.get(blockState, subLevelLevel, pos, CollisionContext.empty());
                BlockHitResult hit = subLevelLevel.clipWithInteractionOverride(localStart, localEnd, pos, shape, blockState);
                return hit != null && hit.getType() != HitResult.Type.MISS ? hit : null;
            }, ctx -> null);

            if (localHit == null || localHit.getType() == HitResult.Type.MISS) {
                return null;
            }

            Vec3 worldHitLoc = invokePoseTransform(pose, "transformPosition", poseTransformPosMethod, POSE_TRANSFORM_CACHE, localHit.getLocation());
            Vec3 worldBlockCenter = invokePoseTransform(pose, "transformPosition", poseTransformPosMethod, POSE_TRANSFORM_CACHE, Vec3.atCenterOf(localHit.getBlockPos()));
            if (worldHitLoc == null || worldBlockCenter == null) {
                return null;
            }

            BlockPos worldPos = BlockPos.containing(worldBlockCenter);
            BlockState hitState = subLevelLevel.getBlockState(localHit.getBlockPos());
            return new SubLevelRayHit(worldHitLoc, worldPos, localHit.getBlockPos(), subLevelLevel, hitState, worldStart.distanceTo(worldHitLoc));
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Vec3 invokePoseTransform(
            Object pose,
            String methodName,
            Method primaryMethod,
            Map<Class<?>, Method> cache,
            Vec3 vec) throws Exception {
        if (primaryMethod != null && primaryMethod.getDeclaringClass().isInstance(pose)) {
            return (Vec3) primaryMethod.invoke(pose, vec);
        }
        Method m = cache.get(pose.getClass());
        if (m == null) {
            m = pose.getClass().getMethod(methodName, Vec3.class);
            m.setAccessible(true);
            cache.put(pose.getClass(), m);
        }
        return (Vec3) m.invoke(pose, vec);
    }

    private static List<Object> collectSubLevelPoses(Level activeLevel, BlockPos pos) {
        List<Object> poses = new ArrayList<>();
        try {
            Object currSub = null;
            if (isSubLevelObject(activeLevel)) {
                currSub = activeLevel;
            } else if (companionInstance != null && getContainingMethod != null && pos != null) {
                currSub = getContainingMethod.invoke(companionInstance, activeLevel, pos);
            }
            int depth = 0;
            while (currSub != null && isSubLevelObject(currSub) && depth++ < 16) {
                Object pose = invokePose(currSub);
                if (pose != null) {
                    poses.add(pose);
                }
                Object parent = getParentObject(currSub);
                if (parent != null && parent != currSub && isSubLevelObject(parent)) {
                    currSub = parent;
                } else {
                    currSub = null;
                }
            }
        } catch (Throwable ignored) {}
        return poses;
    }

    private static Object invokePose(Object sublevel) {
        if (sublevel == null) return null;
        try {
            Method mPose = findPoseMethod(sublevel.getClass());
            return mPose != null ? mPose.invoke(sublevel) : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Level resolveSubLevelStorageLevel(Object subObj, Level fallback) {
        Object lvl = getParentObject(subObj);
        return lvl instanceof Level level ? level : fallback;
    }

    private static boolean isBlockOwnedBySubLevel(Level storageLevel, BlockPos pos, Object expectedSubLevel) {
        if (companionInstance == null || getContainingMethod == null) {
            return true;
        }
        try {
            return getContainingMethod.invoke(companionInstance, storageLevel, pos) == expectedSubLevel;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static AABB getSubLevelWorldBounds(Object subObj) {
        if (subLevelBoundingBoxMethod == null || bboxToMojangMethod == null) {
            return null;
        }
        try {
            Object rawBox = subLevelBoundingBoxMethod.invoke(subObj);
            return rawBox != null ? (AABB) bboxToMojangMethod.invoke(rawBox) : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Vec3[] clipSegmentToBounds(AABB bounds, Vec3 worldStart, Vec3 worldEnd) {
        if (bounds == null) {
            return new Vec3[]{worldStart, worldEnd};
        }
        AABB inflated = bounds.inflate(1.0);
        boolean hasStart = inflated.contains(worldStart);
        boolean hasEnd = inflated.contains(worldEnd);
        if (hasStart && hasEnd) {
            return new Vec3[]{worldStart, worldEnd};
        }
        Optional<Vec3> entry = hasStart ? Optional.of(worldStart) : inflated.clip(worldStart, worldEnd);
        if (entry.isEmpty()) {
            return null;
        }
        Vec3 segStart = entry.get();
        Vec3 segEnd = hasEnd ? worldEnd : inflated.clip(worldEnd, worldStart).orElse(segStart);
        return new Vec3[]{segStart, segEnd};
    }

    public static double[] getContraptionQuaternion(Level activeLevel, BlockPos worldPosition) {
        if (!IS_LOADED || activeLevel == null || com.radiologistics.create.Radiologistics.isServerStopping) {
            return null;
        }

        try {
            double accumW = 1.0, accumX = 0.0, accumY = 0.0, accumZ = 0.0;
            boolean hasSublevel = false;

            Object currSub = null;
            if (isSubLevelObject(activeLevel)) {
                currSub = activeLevel;
            } else if (companionInstance != null && getContainingMethod != null && worldPosition != null) {
                currSub = getContainingMethod.invoke(companionInstance, activeLevel, worldPosition);
            }

            int depth = 0;
            while (currSub != null && isSubLevelObject(currSub) && depth++ < 16) {
                Object quat = getQuaternionFromSublevel(currSub);
                if (quat != null) {
                    double x = getDoubleValue(quat, "x");
                    double y = getDoubleValue(quat, "y");
                    double z = getDoubleValue(quat, "z");
                    double w = getDoubleValue(quat, "w");

                    double qLenSq = x * x + y * y + z * z + w * w;
                    if (qLenSq > 1e-12) {
                        double invQLen = 1.0 / Math.sqrt(qLenSq);
                        x *= invQLen;
                        y *= invQLen;
                        z *= invQLen;
                        w *= invQLen;

                        double nw = w * accumW - x * accumX - y * accumY - z * accumZ;
                        double nx = w * accumX + x * accumW + y * accumZ - z * accumY;
                        double ny = w * accumY - x * accumZ + y * accumW + z * accumX;
                        double nz = w * accumZ + x * accumY - y * accumX + z * accumW;

                        accumW = nw;
                        accumX = nx;
                        accumY = ny;
                        accumZ = nz;
                        hasSublevel = true;
                    }
                }

                Object parent = getParentObject(currSub);
                if (parent != null && parent != currSub && isSubLevelObject(parent)) {
                    currSub = parent;
                } else {
                    currSub = null;
                }
            }

            if (hasSublevel) {
                double lenSq = accumX * accumX + accumY * accumY + accumZ * accumZ + accumW * accumW;
                if (lenSq > 1e-12) {
                    double invLen = 1.0 / Math.sqrt(lenSq);
                    accumX *= invLen;
                    accumY *= invLen;
                    accumZ *= invLen;
                    accumW *= invLen;
                }
                return new double[]{accumX, accumY, accumZ, accumW};
            }
            return null;
        } catch (Throwable t) {
            return null;
        }
    }

    private static Method findPoseMethod(Class<?> clazz) {
        Method cached = POSE_METHOD_CACHE.get(clazz);
        if (cached != null) return cached;
        if (subLevelAccessClass != null && subLevelAccessClass.isAssignableFrom(clazz)) {
            for (Method m : subLevelAccessClass.getMethods()) {
                if ((m.getName().equals("getLogicalPose") || m.getName().equals("logicalPose")) && m.getParameterCount() == 0) {
                    m.setAccessible(true);
                    POSE_METHOD_CACHE.put(clazz, m);
                    return m;
                }
            }
        }
        for (Method m : clazz.getMethods()) {
            if ((m.getName().equals("getLogicalPose") || m.getName().equals("logicalPose")) && m.getParameterCount() == 0) {
                m.setAccessible(true);
                POSE_METHOD_CACHE.put(clazz, m);
                return m;
            }
        }
        return null;
    }

    private static Method findRotMethod(Class<?> clazz) {
        Method cached = ROT_METHOD_CACHE.get(clazz);
        if (cached != null) return cached;
        for (Method m : clazz.getMethods()) {
            if (m.getParameterCount() != 0) continue;
            String name = m.getName();
            if (name.equals("getRotation") || name.equals("rotation") ||
                name.equals("getOrientation") || name.equals("orientation") ||
                m.getReturnType().getSimpleName().contains("Quaternion")) {
                m.setAccessible(true);
                ROT_METHOD_CACHE.put(clazz, m);
                return m;
            }
        }
        return null;
    }

    private static Object getQuaternionFromSublevel(Object sublevel) {
        if (sublevel == null) return null;
        try {
            Method mPose = findPoseMethod(sublevel.getClass());
            if (mPose != null) {
                Object poseObj = mPose.invoke(sublevel);
                if (poseObj != null) {
                    Method mRot = findRotMethod(poseObj.getClass());
                    if (mRot != null) {
                        return mRot.invoke(poseObj);
                    }
                }
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private static double getDoubleValue(Object obj, String name) {
        if (obj == null) return 0.0;
        if (obj instanceof org.joml.Quaterniondc qd) {
            if (name.equals("x")) return qd.x();
            if (name.equals("y")) return qd.y();
            if (name.equals("z")) return qd.z();
            if (name.equals("w")) return qd.w();
        }
        if (obj instanceof org.joml.Quaternionfc qf) {
            if (name.equals("x")) return qf.x();
            if (name.equals("y")) return qf.y();
            if (name.equals("z")) return qf.z();
            if (name.equals("w")) return qf.w();
        }
        try {
            Field f = obj.getClass().getField(name);
            f.setAccessible(true);
            return f.getDouble(obj);
        } catch (Throwable ignored) {}
        try {
            Method m = obj.getClass().getMethod(name);
            m.setAccessible(true);
            return ((Number) m.invoke(obj)).doubleValue();
        } catch (Throwable ignored) {}
        return 0.0;
    }
}