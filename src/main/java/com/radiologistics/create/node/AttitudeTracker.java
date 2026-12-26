package com.radiologistics.create.node;

public final class AttitudeTracker {
    public static final double HOLD_CONE = 5.0;
    public static final double BLEND_CONE = 10.0;
    private static final long STALE_TICKS = 40L;

    private double heading = Double.NaN;
    private long lastTick;
    private boolean overTop;

    public boolean isOverTop() {
        return overTop;
    }

    public void setOverTop(boolean overTop) {
        this.overTop = overTop;
        this.heading = Double.NaN;
    }

    public double[] update(double qx, double qy, double qz, double qw, double forwardX, double forwardZ, long tick) {
        double[] direct = AngleMath.orientation(qx, qy, qz, qw, forwardX, forwardZ);
        boolean upright = Math.abs(direct[1]) <= 90.0;
        double reversed = AngleMath.wrap180(direct[2] + 180.0);
        long gap = tick - lastTick;
        if (!Double.isFinite(heading) || gap < 0 || gap > STALE_TICKS) {
            heading = overTop && !upright ? reversed : direct[2];
        }
        lastTick = tick;

        boolean flip = Math.abs(AngleMath.wrap180(direct[2] - heading)) > 90.0;
        double fromVertical = 90.0 - Math.abs(direct[0]);
        if (fromVertical >= BLEND_CONE) {
            overTop = flip && !upright;
            heading = overTop ? reversed : direct[2];
            return overTop ? AngleMath.attitude(qx, qy, qz, qw, forwardX, forwardZ, heading) : direct;
        }

        double t = Math.max(0.0, (fromVertical - HOLD_CONE) / (BLEND_CONE - HOLD_CONE));
        double weight = t * t * (3.0 - 2.0 * t);
        double nearest = flip ? reversed : direct[2];
        double held = AngleMath.wrap180(heading + weight * AngleMath.wrap180(nearest - heading));
        return AngleMath.attitude(qx, qy, qz, qw, forwardX, forwardZ, held);
    }
}
