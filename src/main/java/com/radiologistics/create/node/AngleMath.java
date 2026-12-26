package com.radiologistics.create.node;

public final class AngleMath {
    public static final double EPS = 1e-9;
    private static final double SCALE = 1_000_000.0;

    private AngleMath() {}

    public static double toDouble(Object v) {
        if (v == null) return 0.0;
        double d;
        if (v instanceof Number n) {
            d = n.doubleValue();
        } else if (v instanceof Boolean b) {
            d = b ? 1.0 : 0.0;
        } else {
            String s = String.valueOf(v).trim().replace(',', '.');
            if (s.isEmpty()) return 0.0;
            try {
                d = Double.parseDouble(s);
            } catch (NumberFormatException e) {
                return 0.0;
            }
        }
        return Double.isFinite(d) ? d : 0.0;
    }

    public static double clean(double v) {
        if (!Double.isFinite(v)) return 0.0;
        if (Math.abs(v) >= 1.0e12) return v;
        double r = Math.round(v * SCALE) / SCALE;
        return r == 0.0 ? 0.0 : r;
    }

    public static Object number(double v) {
        double c = clean(v);
        if (c == Math.rint(c) && Math.abs(c) < 9.0e15) {
            return (long) c;
        }
        return c;
    }

    public static double cleanFine(double v) {
        if (!Double.isFinite(v)) return 0.0;
        if (Math.abs(v) >= 1.0e6) return v;
        double r = Math.round(v * 1.0e12) / 1.0e12;
        return r == 0.0 ? 0.0 : r;
    }

    public static Object numberFine(double v) {
        double c = cleanFine(v);
        if (c == Math.rint(c) && Math.abs(c) < 9.0e15) {
            return (long) c;
        }
        return c;
    }

    public static double sinDeg(double deg) {
        if (!Double.isFinite(deg)) return 0.0;
        return cleanFine(Math.sin(Math.toRadians(deg % 360.0)));
    }

    public static double cosDeg(double deg) {
        if (!Double.isFinite(deg)) return 0.0;
        return cleanFine(Math.cos(Math.toRadians(deg % 360.0)));
    }

    public static double tanDeg(double deg) {
        if (!Double.isFinite(deg)) return 0.0;
        double rad = Math.toRadians(deg % 360.0);
        double c = Math.cos(rad);
        if (Math.abs(c) < 1e-12) return 0.0;
        return cleanFine(Math.sin(rad) / c);
    }

    public static double ctgDeg(double deg) {
        if (!Double.isFinite(deg)) return 0.0;
        double rad = Math.toRadians(deg % 360.0);
        double s = Math.sin(rad);
        if (Math.abs(s) < 1e-12) return 0.0;
        return cleanFine(Math.cos(rad) / s);
    }

    public static double atan2Deg(double y, double x) {
        if (!Double.isFinite(y) || !Double.isFinite(x)) return 0.0;
        if (Math.abs(y) < 1e-12 && Math.abs(x) < 1e-12) return 0.0;
        if (Math.abs(y) < 1e-12) y = 0.0;
        if (Math.abs(x) < 1e-12) x = 0.0;
        return wrap180(Math.toDegrees(Math.atan2(y, x)));
    }

    public static double wrap180(double deg) {
        if (!Double.isFinite(deg)) return 0.0;
        double w = deg % 360.0;
        if (w <= -180.0) w += 360.0;
        else if (w > 180.0) w -= 360.0;
        double c = clean(w);
        return c == -180.0 ? 180.0 : c;
    }

    public static double clampPitch(double deg) {
        if (!Double.isFinite(deg)) return 0.0;
        return clean(Math.max(-90.0, Math.min(90.0, deg)));
    }

    public static double heading(double dx, double dz) {
        if (Math.abs(dx) < EPS && Math.abs(dz) < EPS) return 0.0;
        return wrap180(Math.toDegrees(Math.atan2(dx, -dz)));
    }

    public static double elevation(double dx, double dy, double dz) {
        double h = Math.hypot(dx, dz);
        if (h < EPS && Math.abs(dy) < EPS) return 0.0;
        return clampPitch(Math.toDegrees(Math.atan2(dy, h)));
    }

    public static double[] direction(double yawDeg, double pitchDeg) {
        double yaw = Math.toRadians(yawDeg);
        double pitch = Math.toRadians(pitchDeg);
        double cp = Math.cos(pitch);
        return new double[]{Math.sin(yaw) * cp, Math.sin(pitch), -Math.cos(yaw) * cp};
    }

    public static double fromMinecraftYaw(double mcYaw) {
        return wrap180(mcYaw + 180.0);
    }

    public static double fromMinecraftPitch(double mcPitch) {
        return clampPitch(-mcPitch);
    }

    public static double[] normalizeQuaternion(double qx, double qy, double qz, double qw) {
        double lenSq = qx * qx + qy * qy + qz * qz + qw * qw;
        if (!Double.isFinite(lenSq) || lenSq < 1e-12) {
            return new double[]{0.0, 0.0, 0.0, 1.0};
        }
        double inv = 1.0 / Math.sqrt(lenSq);
        return new double[]{qx * inv, qy * inv, qz * inv, qw * inv};
    }

    public static double[] rotate(double[] q, double vx, double vy, double vz) {
        double qx = q[0], qy = q[1], qz = q[2], qw = q[3];
        double tx = 2.0 * (qy * vz - qz * vy);
        double ty = 2.0 * (qz * vx - qx * vz);
        double tz = 2.0 * (qx * vy - qy * vx);
        return new double[]{
            vx + qw * tx + (qy * tz - qz * ty),
            vy + qw * ty + (qz * tx - qx * tz),
            vz + qw * tz + (qx * ty - qy * tx)
        };
    }

    public static double[] orientation(double qx, double qy, double qz, double qw, double forwardX, double forwardZ) {
        double[] q = normalizeQuaternion(qx, qy, qz, qw);
        double fLen = Math.hypot(forwardX, forwardZ);
        double fx0 = fLen < EPS ? 0.0 : forwardX / fLen;
        double fz0 = fLen < EPS ? -1.0 : forwardZ / fLen;

        double[] f = rotate(q, fx0, 0.0, fz0);
        double[] u = rotate(q, 0.0, 1.0, 0.0);
        double[] r = rotate(q, -fz0, 0.0, fx0);

        double horizontal = Math.hypot(f[0], f[2]);
        double pitch;
        double roll;
        double yaw;
        if (horizontal < 1e-7) {
            pitch = f[1] >= 0.0 ? 90.0 : -90.0;
            double s = f[1] >= 0.0 ? -1.0 : 1.0;
            yaw = heading(s * u[0], s * u[2]);
            roll = 0.0;
        } else {
            pitch = Math.toDegrees(Math.atan2(f[1], horizontal));
            yaw = heading(f[0], f[2]);
            double rollY = -r[1];
            double rollX = u[1];
            roll = (Math.abs(rollY) < EPS && Math.abs(rollX) < EPS) ? 0.0 : Math.toDegrees(Math.atan2(rollY, rollX));
        }
        return new double[]{clampPitch(pitch), wrap180(roll), wrap180(yaw)};
    }

    public static double[] attitude(double qx, double qy, double qz, double qw, double forwardX, double forwardZ, double yawDeg) {
        double[] q = normalizeQuaternion(qx, qy, qz, qw);
        double fLen = Math.hypot(forwardX, forwardZ);
        double fx0 = fLen < EPS ? 0.0 : forwardX / fLen;
        double fz0 = fLen < EPS ? -1.0 : forwardZ / fLen;

        double[] f = rotate(q, fx0, 0.0, fz0);
        double[] u = rotate(q, 0.0, 1.0, 0.0);
        double[] r = rotate(q, -fz0, 0.0, fx0);

        double sy = Math.sin(Math.toRadians(yawDeg));
        double cy = Math.cos(Math.toRadians(yawDeg));
        double pitch = Math.atan2(f[1], f[0] * sy - f[2] * cy);
        double sp = Math.sin(pitch);
        double cp = Math.cos(pitch);
        double uRight = u[0] * cy + u[2] * sy;
        double rRight = r[0] * cy + r[2] * sy;
        double uUp = -sp * sy * u[0] + cp * u[1] + sp * cy * u[2];
        double rUp = -sp * sy * r[0] + cp * r[1] + sp * cy * r[2];
        double roll = Math.atan2(uRight - rUp, uUp + rRight);
        return new double[]{wrap180(Math.toDegrees(pitch)), wrap180(Math.toDegrees(roll)), wrap180(yawDeg)};
    }

    public static double[] relativeToBody(double qx, double qy, double qz, double qw, double forwardX, double forwardZ,
                                          double dx, double dy, double dz) {
        if (!Double.isFinite(dx) || !Double.isFinite(dy) || !Double.isFinite(dz)) {
            return new double[]{0.0, 0.0, 0.0, 0.0};
        }
        double[] q = normalizeQuaternion(qx, qy, qz, qw);
        double[] inv = new double[]{-q[0], -q[1], -q[2], q[3]};
        double fLen = Math.hypot(forwardX, forwardZ);
        double fx0 = fLen < EPS ? 0.0 : forwardX / fLen;
        double fz0 = fLen < EPS ? -1.0 : forwardZ / fLen;

        double[] local = rotate(inv, dx, dy, dz);
        double fwd = local[0] * fx0 + local[2] * fz0;
        double up = local[1];
        double right = local[2] * fx0 - local[0] * fz0;

        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (distance < EPS) {
            return new double[]{0.0, 0.0, 0.0, 0.0};
        }
        double planar = Math.hypot(fwd, right);
        double yaw = (Math.abs(fwd) < EPS && Math.abs(right) < EPS) ? 0.0 : Math.toDegrees(Math.atan2(right, fwd));
        double pitch = Math.toDegrees(Math.atan2(up, planar));
        double bank = (Math.abs(right) < EPS && Math.abs(up) < EPS) ? 0.0 : Math.toDegrees(Math.atan2(right, up));
        return new double[]{wrap180(yaw), clampPitch(pitch), wrap180(bank), clean(distance)};
    }
}
