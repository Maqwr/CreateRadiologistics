package com.radiologistics.create.link;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class LinkGeometry {
    public static final double SAG_PER_BLOCK = 0.035;
    public static final double MIN_SAG = 0.04;
    public static final double MAX_SAG = 1.2;

    private LinkGeometry() {
    }

    public static double sag(Vec3 a, Vec3 b) {
        double length = a.distanceTo(b);
        if (length < 1.0E-6) {
            return 0.0;
        }
        double horizontal = Math.sqrt((b.x - a.x) * (b.x - a.x) + (b.z - a.z) * (b.z - a.z));
        double sag = Math.min(MAX_SAG, MIN_SAG + SAG_PER_BLOCK * length);
        return sag * (horizontal / length);
    }

    public static int segments(Vec3 a, Vec3 b) {
        return Math.max(2, Math.min(64, (int) Math.ceil(a.distanceTo(b) * 3.0)));
    }

    public static List<Vec3> catenary(Vec3 a, Vec3 b) {
        return catenary(a, b, sag(a, b), segments(a, b));
    }

    public static List<Vec3> catenary(Vec3 a, Vec3 b, double sag, int segments) {
        List<Vec3> points = new ArrayList<>(segments + 1);
        for (int i = 0; i <= segments; i++) {
            double t = (double) i / segments;
            double drop = 4.0 * sag * t * (1.0 - t);
            points.add(new Vec3(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t - drop, a.z + (b.z - a.z) * t));
        }
        return points;
    }

    public static Vec3 exitPoint(Vec3 center, AABB localBox, Vec3 toward) {
        Vec3 dir = toward.subtract(center);
        double length = dir.length();
        if (length < 1.0E-6) {
            return center;
        }
        dir = dir.scale(1.0 / length);
        double hx = localBox.getXsize() / 2.0;
        double hy = localBox.getYsize() / 2.0;
        double hz = localBox.getZsize() / 2.0;
        double t = Double.MAX_VALUE;
        if (Math.abs(dir.x) > 1.0E-9) {
            t = Math.min(t, hx / Math.abs(dir.x));
        }
        if (Math.abs(dir.y) > 1.0E-9) {
            t = Math.min(t, hy / Math.abs(dir.y));
        }
        if (Math.abs(dir.z) > 1.0E-9) {
            t = Math.min(t, hz / Math.abs(dir.z));
        }
        t = Math.min(t, length);
        return center.add(dir.scale(t));
    }

    public static double pulseOffset(double timeSeconds, double speed, double spacing) {
        double offset = (timeSeconds * speed) % spacing;
        return offset < 0 ? offset + spacing : offset;
    }

    public static double[] rayToSegment(Vec3 origin, Vec3 dir, Vec3 a, Vec3 b) {
        Vec3 v = b.subtract(a);
        Vec3 w = origin.subtract(a);
        double uu = dir.dot(dir);
        double uv = dir.dot(v);
        double vv = v.dot(v);
        double uw = dir.dot(w);
        double vw = v.dot(w);
        double denom = uu * vv - uv * uv;
        double s = denom < 1.0E-12 ? 0.0 : (uu * vw - uv * uw) / denom;
        s = Math.max(0.0, Math.min(1.0, s));
        Vec3 onSegment = a.add(v.scale(s));
        double t = Math.max(0.0, onSegment.subtract(origin).dot(dir) / uu);
        Vec3 onRay = origin.add(dir.scale(t));
        return new double[] {t, onRay.distanceTo(onSegment)};
    }

    public static double rayToBox(Vec3 origin, Vec3 dir, Vec3 corner, Vec3 edgeX, Vec3 edgeY, Vec3 edgeZ) {
        Vec3 local = origin.subtract(corner);
        double near = Double.NEGATIVE_INFINITY;
        double far = Double.POSITIVE_INFINITY;
        for (Vec3 edge : new Vec3[] {edgeX, edgeY, edgeZ}) {
            double size = edge.length();
            if (size < 1.0E-9) {
                return -1.0;
            }
            Vec3 axis = edge.scale(1.0 / size);
            double start = local.dot(axis);
            double speed = dir.dot(axis);
            if (Math.abs(speed) < 1.0E-12) {
                if (start < 0.0 || start > size) {
                    return -1.0;
                }
                continue;
            }
            double t0 = -start / speed;
            double t1 = (size - start) / speed;
            near = Math.max(near, Math.min(t0, t1));
            far = Math.min(far, Math.max(t0, t1));
            if (near > far) {
                return -1.0;
            }
        }
        if (far < 0.0) {
            return -1.0;
        }
        return Math.max(0.0, near);
    }
}
