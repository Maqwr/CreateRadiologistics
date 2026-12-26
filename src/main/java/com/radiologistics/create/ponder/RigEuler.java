package com.radiologistics.create.ponder;

import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class RigEuler {
    private RigEuler() {
    }

    public static Vector3f degrees(Quaternionf rotation, boolean yzSwapped) {
        Vector3f angles = new Vector3f();
        if (!yzSwapped) {
            new Quaternionf(rotation).normalize().getEulerAnglesXYZ(angles);
            return toDegrees(angles.x(), angles.y(), angles.z());
        }
        Matrix3f swap = new Matrix3f(1, 0, 0, 0, 0, 1, 0, 1, 0);
        Matrix3f mirrored = new Matrix3f(swap).mul(new Matrix3f().set(new Quaternionf(rotation).normalize())).mul(swap);
        new Quaternionf().setFromNormalized(mirrored).getEulerAnglesXYZ(angles);
        return toDegrees(-angles.x(), -angles.z(), -angles.y());
    }

    public static Quaternionf rebuild(Vector3f degrees, boolean yzSwapped) {
        float x = (float) Math.toRadians(degrees.x());
        float y = (float) Math.toRadians(degrees.y());
        float z = (float) Math.toRadians(degrees.z());
        Quaternionf q = new Quaternionf().rotateX(x);
        return yzSwapped ? q.rotateZ(z).rotateY(y) : q.rotateY(y).rotateZ(z);
    }

    private static Vector3f toDegrees(float x, float y, float z) {
        return new Vector3f((float) Math.toDegrees(x), (float) Math.toDegrees(y), (float) Math.toDegrees(z));
    }
}
