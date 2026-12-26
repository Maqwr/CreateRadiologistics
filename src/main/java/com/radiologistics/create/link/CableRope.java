package com.radiologistics.create.link;

import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class CableRope {
    public static final double STUB = 0.22;
    public static final double SAG_BASE = 0.5;
    public static final double SAG_PER_BLOCK = 0.09;
    public static final double MAX_SAG = 1.8;
    public static final double GRAVITY = 12.0;
    public static final double DAMPING = 0.975;
    public static final double STEP = 1.0 / 60.0;
    public static final int ITERATIONS = 30;
    public static final double BEND = 0.12;
    public static final double END_BEND = 0.5;
    public static final double MIN_SEGMENT = 0.25;
    public static final int MIN_FREE_SEGMENTS = 6;
    public static final int MAX_FREE_SEGMENTS = 40;
    public static final double RADIUS = 1.0 / 16.0;
    private static final int MAX_STEPS_PER_ADVANCE = 6;

    public interface Solid {
        boolean isSolid(int x, int y, int z);
    }

    private double[] x;
    private double[] y;
    private double[] z;
    private double[] px;
    private double[] py;
    private double[] pz;
    private double[] lx;
    private double[] ly;
    private double[] lz;
    private int segments;
    private double segment;
    private double accumulator;
    private boolean startStub;
    private boolean endStub;

    private CableRope() {
    }

    public static CableRope create(Vec3 a, @Nullable Vec3 normalA, Vec3 b, @Nullable Vec3 normalB) {
        CableRope rope = new CableRope();
        rope.build(a, normalA, b, normalB);
        return rope;
    }

    public static double targetSag(double distance, double horizontal) {
        if (distance < 1.0E-6) {
            return 0.0;
        }
        double sag = Math.min(MAX_SAG, SAG_BASE + SAG_PER_BLOCK * distance);
        return sag * (0.35 + 0.65 * Math.min(1.0, horizontal / distance));
    }

    public static double restLength(Vec3 a, Vec3 b) {
        double distance = a.distanceTo(b);
        double horizontal = Math.sqrt((b.x - a.x) * (b.x - a.x) + (b.z - a.z) * (b.z - a.z));
        double sag = targetSag(distance, horizontal);
        return distance + 8.0 * sag * sag / (3.0 * Math.max(distance, 0.05));
    }

    public static int segmentsFor(double rest) {
        return Math.max(MIN_FREE_SEGMENTS, Math.min(MAX_FREE_SEGMENTS, (int) Math.ceil(rest / MIN_SEGMENT)));
    }

    private static Vec3 stubPoint(Vec3 end, @Nullable Vec3 normal, Vec3 other) {
        if (normal != null) {
            return end.add(normal.scale(STUB));
        }
        Vec3 dir = other.subtract(end);
        double length = dir.length();
        if (length < 1.0E-6) {
            return end.add(0, -STUB, 0);
        }
        return end.add(dir.scale(Math.min(STUB, length * 0.25) / length));
    }

    private void build(Vec3 a, @Nullable Vec3 normalA, Vec3 b, @Nullable Vec3 normalB) {
        startStub = normalA != null;
        endStub = normalB != null;
        Vec3 sa = stubPoint(a, normalA, b);
        Vec3 sb = stubPoint(b, normalB, a);
        double rest = restLength(sa, sb);
        segments = segmentsFor(rest);
        segment = rest / segments;
        double distance = sa.distanceTo(sb);
        double horizontal = Math.sqrt((sb.x - sa.x) * (sb.x - sa.x) + (sb.z - sa.z) * (sb.z - sa.z));
        double sag = targetSag(distance, horizontal);
        int count = segments + 3;
        allocate(count);
        set(0, a);
        for (int i = 0; i <= segments; i++) {
            double t = (double) i / segments;
            set(1 + i, new Vec3(sa.x + (sb.x - sa.x) * t, sa.y + (sb.y - sa.y) * t - 4.0 * sag * t * (1.0 - t), sa.z + (sb.z - sa.z) * t));
        }
        set(count - 1, b);
        accumulator = 0.0;
    }

    private void allocate(int count) {
        x = new double[count];
        y = new double[count];
        z = new double[count];
        px = new double[count];
        py = new double[count];
        pz = new double[count];
        lx = new double[count];
        ly = new double[count];
        lz = new double[count];
    }

    private void set(int i, Vec3 p) {
        x[i] = px[i] = lx[i] = p.x;
        y[i] = py[i] = ly[i] = p.y;
        z[i] = pz[i] = lz[i] = p.z;
    }

    public int size() {
        return x.length;
    }

    public int freeSegments() {
        return segments;
    }

    public double segmentLength() {
        return segment;
    }

    public Vec3 point(int i) {
        return new Vec3(x[i], y[i], z[i]);
    }

    public boolean isPinned(int i) {
        int last = x.length - 1;
        return i == 0 || i == last || (i == 1 && startStub) || (i == last - 1 && endStub);
    }

    public void update(Vec3 a, @Nullable Vec3 normalA, Vec3 b, @Nullable Vec3 normalB) {
        int last = x.length - 1;
        Vec3 oldStart = point(0);
        Vec3 oldEnd = point(last);
        if (a.distanceTo(oldEnd) + b.distanceTo(oldStart) + 1.0E-6 < a.distanceTo(oldStart) + b.distanceTo(oldEnd)) {
            reverse();
        }
        startStub = normalA != null;
        endStub = normalB != null;
        set(0, a);
        set(last, b);
        Vec3 sa = stubPoint(a, normalA, b);
        Vec3 sb = stubPoint(b, normalB, a);
        if (startStub) {
            set(1, sa);
        }
        if (endStub) {
            set(last - 1, sb);
        }
        double rest = restLength(sa, sb);
        int wanted = segmentsFor(rest);
        if (Math.abs(wanted - segments) >= Math.max(2, segments / 5)) {
            resample(wanted);
        }
        segment = rest / segments;
    }

    private void reverse() {
        reverseArray(x);
        reverseArray(y);
        reverseArray(z);
        reverseArray(px);
        reverseArray(py);
        reverseArray(pz);
        reverseArray(lx);
        reverseArray(ly);
        reverseArray(lz);
        boolean stub = startStub;
        startStub = endStub;
        endStub = stub;
    }

    private static void reverseArray(double[] values) {
        for (int i = 0, j = values.length - 1; i < j; i++, j--) {
            double t = values[i];
            values[i] = values[j];
            values[j] = t;
        }
    }

    private void resample(int wanted) {
        int count = x.length;
        double[] arc = new double[segments + 1];
        for (int i = 1; i <= segments; i++) {
            int k = i + 1;
            arc[i] = arc[i - 1] + Math.sqrt(sq(x[k] - x[k - 1]) + sq(y[k] - y[k - 1]) + sq(z[k] - z[k - 1]));
        }
        double total = arc[segments];
        double[][] source = {x, y, z, px, py, pz};
        double[][] target = new double[6][wanted + 3];
        for (int c = 0; c < 6; c++) {
            target[c][0] = source[c][0];
            target[c][wanted + 2] = source[c][count - 1];
        }
        int seg = 0;
        for (int j = 0; j <= wanted; j++) {
            double s = total * j / wanted;
            while (seg < segments - 1 && arc[seg + 1] < s) {
                seg++;
            }
            double span = arc[seg + 1] - arc[seg];
            double t = span < 1.0E-9 ? 0.0 : Math.max(0.0, Math.min(1.0, (s - arc[seg]) / span));
            for (int c = 0; c < 6; c++) {
                double v0 = source[c][seg + 1];
                double v1 = source[c][seg + 2];
                target[c][j + 1] = v0 + (v1 - v0) * t;
            }
        }
        x = target[0];
        y = target[1];
        z = target[2];
        px = target[3];
        py = target[4];
        pz = target[5];
        lx = x.clone();
        ly = y.clone();
        lz = z.clone();
        segments = wanted;
    }

    private static double sq(double v) {
        return v * v;
    }

    public void advance(double seconds, @Nullable Solid solid) {
        accumulator += Math.max(0.0, Math.min(0.1, seconds));
        int steps = 0;
        while (accumulator >= STEP && steps < MAX_STEPS_PER_ADVANCE) {
            step(solid);
            accumulator -= STEP;
            steps++;
        }
        accumulator = Math.min(accumulator, STEP);
    }

    public void settle(int steps, @Nullable Solid solid) {
        for (int i = 0; i < steps; i++) {
            step(solid);
        }
        accumulator = 0.0;
        lx = x.clone();
        ly = y.clone();
        lz = z.clone();
    }

    public void step(@Nullable Solid solid) {
        int count = x.length;
        double drop = GRAVITY * STEP * STEP;
        for (int i = 0; i < count; i++) {
            lx[i] = x[i];
            ly[i] = y[i];
            lz[i] = z[i];
            if (isPinned(i)) {
                px[i] = x[i];
                py[i] = y[i];
                pz[i] = z[i];
                continue;
            }
            double vx = (x[i] - px[i]) * DAMPING;
            double vy = (y[i] - py[i]) * DAMPING;
            double vz = (z[i] - pz[i]) * DAMPING;
            px[i] = x[i];
            py[i] = y[i];
            pz[i] = z[i];
            x[i] += vx;
            y[i] += vy - drop;
            z[i] += vz;
        }
        int last = count - 1;
        for (int iteration = 0; iteration < ITERATIONS; iteration++) {
            constrain(0, 1, STUB);
            for (int i = 1; i < last - 1; i++) {
                constrain(i, i + 1, segment);
            }
            constrain(last - 1, last, STUB);
            bend();
        }
        if (solid != null) {
            collide(solid);
        }
    }

    private void constrain(int i, int j, double rest) {
        double wi = isPinned(i) ? 0.0 : 1.0;
        double wj = isPinned(j) ? 0.0 : 1.0;
        double w = wi + wj;
        if (w == 0.0) {
            return;
        }
        double dx = x[j] - x[i];
        double dy = y[j] - y[i];
        double dz = z[j] - z[i];
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (length < 1.0E-9) {
            return;
        }
        double c = (length - rest) / length;
        double ci = c * wi / w;
        double cj = c * wj / w;
        x[i] += dx * ci;
        y[i] += dy * ci;
        z[i] += dz * ci;
        x[j] -= dx * cj;
        y[j] -= dy * cj;
        z[j] -= dz * cj;
    }

    private void bend() {
        int count = x.length;
        for (int a = 0; a + 2 < count; a++) {
            int m = a + 1;
            int b = a + 2;
            boolean pa = isPinned(a);
            boolean pm = isPinned(m);
            boolean pb = isPinned(b);
            if (pm) {
                if (pa && !pb) {
                    guide(a, m, b);
                } else if (pb && !pa) {
                    guide(b, m, a);
                }
                continue;
            }
            double dx = ((x[a] + x[b]) * 0.5 - x[m]) * BEND;
            double dy = ((y[a] + y[b]) * 0.5 - y[m]) * BEND;
            double dz = ((z[a] + z[b]) * 0.5 - z[m]) * BEND;
            double wa = pa ? 0.0 : 1.0;
            double wb = pb ? 0.0 : 1.0;
            double total = 2.0 + wa + wb;
            double km = 4.0 / total;
            double ka = 2.0 * wa / total;
            double kb = 2.0 * wb / total;
            x[m] += dx * km;
            y[m] += dy * km;
            z[m] += dz * km;
            x[a] -= dx * ka;
            y[a] -= dy * ka;
            z[a] -= dz * ka;
            x[b] -= dx * kb;
            y[b] -= dy * kb;
            z[b] -= dz * kb;
        }
    }

    private void guide(int from, int pivot, int free) {
        double dx = x[pivot] - x[from];
        double dy = y[pivot] - y[from];
        double dz = z[pivot] - z[from];
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (length < 1.0E-9) {
            return;
        }
        double reach = Math.sqrt(sq(x[free] - x[pivot]) + sq(y[free] - y[pivot]) + sq(z[free] - z[pivot]));
        double tx = x[pivot] + dx / length * reach;
        double ty = y[pivot] + dy / length * reach;
        double tz = z[pivot] + dz / length * reach;
        x[free] += (tx - x[free]) * END_BEND;
        y[free] += (ty - y[free]) * END_BEND;
        z[free] += (tz - z[free]) * END_BEND;
    }

    private void collide(Solid solid) {
        for (int i = 0; i < x.length; i++) {
            if (isPinned(i)) {
                continue;
            }
            int bx = (int) Math.floor(x[i]);
            int bz = (int) Math.floor(z[i]);
            double bottom = y[i] - RADIUS;
            int cy = (int) Math.floor(bottom);
            if (solid.isSolid(bx, cy, bz) && cy + 1.0 - bottom <= 0.5 && !solid.isSolid(bx, cy + 1, bz)) {
                y[i] = cy + 1.0 + RADIUS;
                py[i] = y[i];
                px[i] += (x[i] - px[i]) * 0.5;
                pz[i] += (z[i] - pz[i]) * 0.5;
                continue;
            }
            int by = (int) Math.floor(y[i]);
            if (solid.isSolid(bx, by, bz)) {
                pushOut(i, bx, by, bz, solid);
            }
        }
    }

    private void pushOut(int i, int bx, int by, int bz, Solid solid) {
        double best = Double.MAX_VALUE;
        int axis = -1;
        double value = 0.0;
        double[][] options = {
            {0, bx - RADIUS, x[i] - bx, solid.isSolid(bx - 1, by, bz) ? 1 : 0},
            {0, bx + 1 + RADIUS, bx + 1 - x[i], solid.isSolid(bx + 1, by, bz) ? 1 : 0},
            {1, by - RADIUS, y[i] - by, solid.isSolid(bx, by - 1, bz) ? 1 : 0},
            {1, by + 1 + RADIUS, by + 1 - y[i], solid.isSolid(bx, by + 1, bz) ? 1 : 0},
            {2, bz - RADIUS, z[i] - bz, solid.isSolid(bx, by, bz - 1) ? 1 : 0},
            {2, bz + 1 + RADIUS, bz + 1 - z[i], solid.isSolid(bx, by, bz + 1) ? 1 : 0}
        };
        for (double[] option : options) {
            if (option[3] == 0 && option[2] < best) {
                best = option[2];
                axis = (int) option[0];
                value = option[1];
            }
        }
        if (axis == 0) {
            x[i] = value;
            px[i] = value;
        } else if (axis == 1) {
            y[i] = value;
            py[i] = value;
        } else if (axis == 2) {
            z[i] = value;
            pz[i] = value;
        }
    }

    public List<Vec3> points(float alpha) {
        double t = Math.max(0.0, Math.min(1.0, alpha));
        List<Vec3> out = new ArrayList<>(x.length);
        for (int i = 0; i < x.length; i++) {
            if (isPinned(i)) {
                out.add(new Vec3(x[i], y[i], z[i]));
            } else {
                out.add(new Vec3(lx[i] + (x[i] - lx[i]) * t, ly[i] + (y[i] - ly[i]) * t, lz[i] + (z[i] - lz[i]) * t));
            }
        }
        return out;
    }

    public float alpha() {
        return (float) (accumulator / STEP);
    }

    public List<Vec3> smoothPoints(int subdivisions) {
        return smooth(points(alpha()), subdivisions);
    }

    public static List<Vec3> smooth(List<Vec3> points, int subdivisions) {
        int n = points.size();
        if (n < 3 || subdivisions <= 1) {
            return new ArrayList<>(points);
        }
        List<Vec3> out = new ArrayList<>((n - 1) * subdivisions + 1);
        for (int i = 0; i + 1 < n; i++) {
            Vec3 p0 = points.get(Math.max(0, i - 1));
            Vec3 p1 = points.get(i);
            Vec3 p2 = points.get(i + 1);
            Vec3 p3 = points.get(Math.min(n - 1, i + 2));
            for (int s = 0; s < subdivisions; s++) {
                double t = (double) s / subdivisions;
                out.add(catmullRom(p0, p1, p2, p3, t));
            }
        }
        out.add(points.get(n - 1));
        return out;
    }

    private static Vec3 catmullRom(Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, double t) {
        double t2 = t * t;
        double t3 = t2 * t;
        return new Vec3(
            0.5 * (2 * p1.x + (-p0.x + p2.x) * t + (2 * p0.x - 5 * p1.x + 4 * p2.x - p3.x) * t2 + (-p0.x + 3 * p1.x - 3 * p2.x + p3.x) * t3),
            0.5 * (2 * p1.y + (-p0.y + p2.y) * t + (2 * p0.y - 5 * p1.y + 4 * p2.y - p3.y) * t2 + (-p0.y + 3 * p1.y - 3 * p2.y + p3.y) * t3),
            0.5 * (2 * p1.z + (-p0.z + p2.z) * t + (2 * p0.z - 5 * p1.z + 4 * p2.z - p3.z) * t2 + (-p0.z + 3 * p1.z - 3 * p2.z + p3.z) * t3));
    }
}
