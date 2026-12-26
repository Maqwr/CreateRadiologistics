package com.radiologistics.create.devtest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import org.joml.Vector3d;
import org.joml.Vector3dc;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

public final class SableProbe {
    private static Object helper;
    private static Method getContaining;

    private SableProbe() {
    }

    private static void init() throws ReflectiveOperationException {
        if (helper != null) return;
        Class<?> sable = Class.forName("dev.ryanhcode.sable.Sable");
        Field f = sable.getField("HELPER");
        helper = f.get(null);
        getContaining = helper.getClass().getMethod("getContaining", Level.class, Vec3i.class);
    }

    public static Object subLevelAt(Level level, BlockPos pos) {
        try {
            init();
            return getContaining.invoke(helper, level, pos);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    private static Object call(Object target, String name, Object... args) throws ReflectiveOperationException {
        for (Method m : target.getClass().getMethods()) {
            if (m.getName().equals(name) && m.getParameterCount() == args.length) {
                return m.invoke(target, args);
            }
        }
        throw new NoSuchMethodException(name);
    }

    public static List<Object> allSubLevels(Level level) {
        List<Object> out = new ArrayList<>();
        if (!(level instanceof ServerLevel server)) return out;
        var container = dev.ryanhcode.sable.api.sublevel.SubLevelContainer.getContainer(server);
        if (container != null) out.addAll(container.getAllSubLevels());
        return out;
    }

    public static List<LevelChunk> plotChunks(Object sub) {
        List<LevelChunk> out = new ArrayList<>();
        try {
            Object plot = call(sub, "getPlot");
            for (Object holder : (Iterable<?>) call(plot, "getLoadedChunks")) {
                Object chunk = call(holder, "getChunk");
                if (chunk instanceof LevelChunk c) out.add(c);
            }
        } catch (ReflectiveOperationException e) {
            return out;
        }
        return out;
    }

    public static boolean isRemoved(Object sub) {
        try {
            return sub == null || (Boolean) call(sub, "isRemoved");
        } catch (ReflectiveOperationException e) {
            return true;
        }
    }

    public static Vector3d posePosition(Object sub) {
        try {
            Object pose = call(sub, "logicalPose");
            Object p = call(pose, "position");
            return new Vector3d((Vector3dc) p);
        } catch (ReflectiveOperationException | ClassCastException e) {
            return null;
        }
    }

    public static double mass(Object sub) {
        try {
            Object tracker = call(sub, "getMassTracker");
            return ((Number) call(tracker, "getMass")).doubleValue();
        } catch (ReflectiveOperationException e) {
            return Double.NaN;
        }
    }

    public static Vector3d centerOfMass(Object sub) {
        try {
            Object tracker = call(sub, "getMassTracker");
            Object com = call(tracker, "getCenterOfMass");
            return com == null ? null : new Vector3d((Vector3dc) com);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    public static double[] inertiaDiagonal(Object sub) {
        try {
            Object tracker = call(sub, "getMassTracker");
            org.joml.Matrix3dc m = (org.joml.Matrix3dc) call(tracker, "getInertiaTensor");
            return new double[]{m.m00(), m.m11(), m.m22()};
        } catch (ReflectiveOperationException | ClassCastException e) {
            return new double[]{Double.NaN, Double.NaN, Double.NaN};
        }
    }

    private static MethodHandle getHandle;
    private static MethodHandle linear;
    private static MethodHandle angular;
    private static MethodHandle addVelocity;

    private static void initHandles() throws ReflectiveOperationException {
        if (getHandle != null) return;
        MethodHandles.Lookup lookup = MethodHandles.publicLookup();
        Class<?> system = Class.forName("dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem");
        Class<?> serverSub = Class.forName("dev.ryanhcode.sable.sublevel.ServerSubLevel");
        Class<?> rigid = Class.forName("dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle");
        getHandle = lookup.findVirtual(system, "getPhysicsHandle", MethodType.methodType(rigid, serverSub));
        linear = lookup.findVirtual(rigid, "getLinearVelocity", MethodType.methodType(Vector3d.class, Vector3d.class));
        angular = lookup.findVirtual(rigid, "getAngularVelocity", MethodType.methodType(Vector3d.class, Vector3d.class));
        addVelocity = lookup.findVirtual(rigid, "addLinearAndAngularVelocity", MethodType.methodType(void.class, org.joml.Vector3dc.class, org.joml.Vector3dc.class));
    }

    private static Object handle(Level level, Object sub) throws Throwable {
        if (!(level instanceof net.minecraft.server.level.ServerLevel serverLevel) || sub == null) return null;
        dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer container = dev.ryanhcode.sable.api.sublevel.SubLevelContainer.getContainer(serverLevel);
        if (container == null) return null;
        Object physics = container.physicsSystem();
        initHandles();
        return getHandle.invoke(physics, sub);
    }

    public static Vector3d linearVelocity(Level level, Object sub) {
        try {
            Object h = handle(level, sub);
            if (h == null) return null;
            Vector3d out = new Vector3d();
            linear.invoke(h, out);
            return out;
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static Vector3d angularVelocity(Level level, Object sub) {
        try {
            Object h = handle(level, sub);
            if (h == null) return null;
            Vector3d out = new Vector3d();
            angular.invoke(h, out);
            return out;
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static boolean addVelocity(Level level, Object sub, Vector3d linearDelta, Vector3d angularDelta) {
        try {
            Object h = handle(level, sub);
            if (h == null) return false;
            addVelocity.invoke(h, (org.joml.Vector3dc) linearDelta, (org.joml.Vector3dc) angularDelta);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean turnTo(Level level, Object sub, org.joml.Quaterniondc rotation) {
        try {
            Vector3d position = posePosition(sub);
            Object h = handle(level, sub);
            if (h == null || position == null) return false;
            addVelocity(level, sub, linearVelocity(level, sub).negate(), angularVelocity(level, sub).negate());
            ((dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle) h).teleport(position, rotation);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean setName(Object sub, String name) {
        try {
            sub.getClass().getMethod("setName", String.class).invoke(sub, name);
            return true;
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }
}
