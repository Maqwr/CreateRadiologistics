package com.radiologistics.create.devtest;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import org.joml.Vector3d;

import java.util.Locale;

public final class PlaneSession {
    public enum State { PLACING, CONFIGURING, LINKING, ASSEMBLING, SPOOLING, READY, FAILED }

    private final ServerLevel level;
    private final TestPlane plane;
    private final CompoundTag scheme;
    private final String tag;
    private State state = State.PLACING;
    private int stateTicks;
    private String failure = "";

    public PlaneSession(ServerLevel level, BlockPos origin, CompoundTag scheme, String tag) {
        this.level = level;
        this.plane = new TestPlane(level, origin);
        this.scheme = scheme;
        this.tag = tag;
    }

    public TestPlane plane() {
        return plane;
    }

    public State state() {
        return state;
    }

    public String failure() {
        return failure;
    }

    private void go(State next) {
        state = next;
        stateTicks = 0;
    }

    private void fail(String why) {
        failure = why;
        FlightRecorder.LOG.error("[{}] setup failed: {}", tag, why);
        go(State.FAILED);
    }

    public State tick() {
        stateTicks++;
        if (state == State.SPOOLING || state == State.READY) plane.relocate();
        switch (state) {
            case PLACING -> {
                plane.place();
                go(State.CONFIGURING);
            }
            case CONFIGURING -> {
                plane.configure(scheme);
                go(State.LINKING);
            }
            case LINKING -> {
                if (plane.configureLinks()) {
                    go(State.ASSEMBLING);
                } else if (stateTicks > 40) {
                    fail("redstone link frequencies could not be set: " + plane.lastError());
                }
            }
            case ASSEMBLING -> {
                if (stateTicks < 2) return state;
                if (!plane.assemble()) {
                    fail("assembly: " + plane.lastError());
                    return state;
                }
                Object sub = plane.subLevel();
                Vector3d com = SableProbe.centerOfMass(sub);
                BlockPos plotOrigin = plane.live(BlockPos.ZERO);
                double[] inertia = SableProbe.inertiaDiagonal(sub);
                FlightRecorder.LOG.info("[{}] assembled mass={} com=({}, {}, {}) inertia=({}, {}, {})", tag,
                        fmt(SableProbe.mass(sub)),
                        com == null ? "?" : fmt(com.x - plotOrigin.getX()),
                        com == null ? "?" : fmt(com.y - plotOrigin.getY()),
                        com == null ? "?" : fmt(com.z - plotOrigin.getZ()),
                        fmt(inertia[0]), fmt(inertia[1]), fmt(inertia[2]));
                if (!plane.fuel()) {
                    fail("portable engine not found");
                    return state;
                }
                if (!plane.linkRadar()) {
                    fail(plane.lastError());
                    return state;
                }
                go(State.SPOOLING);
            }
            case SPOOLING -> {
                boolean all = true;
                for (int i = 0; i < TestPlane.BEARING_NAMES.length; i++) {
                    var b = plane.bearing(i);
                    if (b == null || !b.isAssembled()) all = false;
                }
                if (all && stateTicks > 10) {
                    FlightRecorder.LOG.info("[{}] all control surfaces assembled after {} ticks", tag, stateTicks);
                    go(State.READY);
                } else if (stateTicks > 100) {
                    fail("control surfaces did not assemble");
                }
            }
            default -> {
            }
        }
        return state;
    }

    static String fmt(double v) {
        return String.format(Locale.US, "%.3f", v);
    }
}
