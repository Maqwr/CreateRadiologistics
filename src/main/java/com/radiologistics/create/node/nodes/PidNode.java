package com.radiologistics.create.node.nodes;

import com.radiologistics.create.node.AlgoNode;
import com.radiologistics.create.node.AngleMath;
import com.radiologistics.create.node.EvaluationContext;
import net.minecraft.nbt.CompoundTag;

import java.util.*;

public class PidNode extends AlgoNode {
    public static final double TICK_SECONDS = 0.05;
    public static final long MAX_GAP_TICKS = 40;

    private double iTerm = 0.0;
    private double prevError = 0.0;
    private boolean hasPrev = false;
    private long lastTick = 0L;

    private boolean pendingValid = false;
    private boolean pendingReset = false;
    private long pendingTick = 0L;
    private double pendingITerm = 0.0;
    private double pendingError = 0.0;

    public PidNode(String id, double x, double y) {
        super(id, x, y);
        defaultPortValues.put("kp", "1");
        defaultPortValues.put("ki", "0");
        defaultPortValues.put("kd", "0");
        defaultPortValues.put("angle", "false");
        defaultPortValues.put("reset", "false");
    }

    @Override
    public String getType() {
        return "pid";
    }

    @Override
    public List<String> getInputPorts() {
        return List.of("target", "current", "kp", "ki", "kd", "min", "max", "angle", "reset");
    }

    @Override
    public List<String> getOutputPorts() {
        return List.of("output", "error");
    }

    @Override
    public CompoundTag saveProperties() {
        return new CompoundTag();
    }

    @Override
    public void loadProperties(CompoundTag tag) {}

    public void resetState() {
        iTerm = 0.0;
        prevError = 0.0;
        hasPrev = false;
        pendingValid = false;
        pendingReset = false;
    }

    public double getIntegralTerm() {
        return iTerm;
    }

    private void commit(long tick) {
        if (!pendingValid || pendingTick == tick) return;
        if (pendingReset) {
            iTerm = 0.0;
            prevError = 0.0;
            hasPrev = false;
        } else {
            iTerm = pendingITerm;
            prevError = pendingError;
            hasPrev = true;
            lastTick = pendingTick;
        }
        pendingValid = false;
        pendingReset = false;
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    public static double[] limits(double min, double max) {
        double lo = Double.isFinite(min) ? min : Double.NEGATIVE_INFINITY;
        double hi = Double.isFinite(max) ? max : Double.POSITIVE_INFINITY;
        return lo <= hi ? new double[]{lo, hi} : new double[]{hi, lo};
    }

    public static double errorOf(double target, double current, boolean angleMode) {
        if (!Double.isFinite(target)) target = 0.0;
        if (!Double.isFinite(current)) current = 0.0;
        return angleMode ? AngleMath.wrap180(target - current) : target - current;
    }

    public double[] step(long tick, double target, double current, double kp, double ki, double kd,
                         double min, double max, boolean angleMode, boolean reset) {
        commit(tick);
        double error = errorOf(target, current, angleMode);
        if (reset) {
            pendingValid = true;
            pendingReset = true;
            pendingTick = tick;
            return new double[]{0.0, error};
        }

        double[] limits = limits(min, max);
        double dt = 0.0;
        if (hasPrev) {
            long gap = tick - lastTick;
            if (gap > 0 && gap <= MAX_GAP_TICKS) dt = gap * TICK_SECONDS;
        }

        double newI = ki == 0.0 ? 0.0 : iTerm + ki * error * dt;
        newI = clamp(newI, limits[0], limits[1]);
        if (!Double.isFinite(newI)) newI = 0.0;

        double derivative = 0.0;
        if (dt > 0.0) {
            double de = angleMode ? AngleMath.wrap180(error - prevError) : error - prevError;
            derivative = de / dt;
        }

        double out = kp * error + newI + kd * derivative;
        out = clamp(out, limits[0], limits[1]);
        if (!Double.isFinite(out)) out = 0.0;

        pendingValid = true;
        pendingReset = false;
        pendingTick = tick;
        pendingITerm = newI;
        pendingError = error;
        return new double[]{out, error};
    }

    private static double numberOr(Object v, double fallback) {
        if (v == null) return fallback;
        if (v instanceof String s && s.trim().isEmpty()) return fallback;
        return AngleMath.toDouble(v);
    }

    @Override
    public Object evaluate(String outputPort, Map<String, Object> inputValues, EvaluationContext context) {
        if (outputPort == null) return 0L;
        Map<String, Object> in = inputValues != null ? inputValues : Collections.emptyMap();
        double target = numberOr(in.get("target"), 0.0);
        double current = numberOr(in.get("current"), 0.0);
        double kp = numberOr(in.get("kp"), 1.0);
        double ki = numberOr(in.get("ki"), 0.0);
        double kd = numberOr(in.get("kd"), 0.0);
        double min = numberOr(in.get("min"), Double.NaN);
        double max = numberOr(in.get("max"), Double.NaN);
        boolean angleMode = ExpressionEvaluator.isTruthy(in.get("angle"));
        boolean reset = ExpressionEvaluator.isTruthy(in.get("reset"));

        double[] result;
        if (context == null || context.getLevel() == null) {
            double error = errorOf(target, current, angleMode);
            double[] limits = limits(min, max);
            double out = clamp(kp * error, limits[0], limits[1]);
            if (!Double.isFinite(out)) out = 0.0;
            result = new double[]{reset ? 0.0 : out, error};
        } else {
            result = step(context.getLevel().getGameTime(), target, current, kp, ki, kd, min, max, angleMode, reset);
        }

        return switch (outputPort.toLowerCase(Locale.ROOT)) {
            case "output" -> AngleMath.number(result[0]);
            case "error" -> AngleMath.number(result[1]);
            default -> 0L;
        };
    }
}
