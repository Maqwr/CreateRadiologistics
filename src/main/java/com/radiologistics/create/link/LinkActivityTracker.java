package com.radiologistics.create.link;

import net.minecraft.core.BlockPos;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class LinkActivityTracker {
    private final ArrayDeque<Set<BlockPos>> frames = new ArrayDeque<>();
    private final Map<String, Integer> fingerprints = new HashMap<>();
    private final Set<BlockPos> changed = new HashSet<>();

    public void enter() {
        frames.push(new HashSet<>());
    }

    public void touch(BlockPos pos) {
        if (pos == null || frames.isEmpty()) {
            return;
        }
        for (Set<BlockPos> frame : frames) {
            frame.add(pos.immutable());
        }
    }

    public void exit(String key, Object inputs, Object result) {
        if (frames.isEmpty()) {
            return;
        }
        Set<BlockPos> touched = frames.pop();
        if (touched.isEmpty()) {
            return;
        }
        int fingerprint = fingerprint(inputs, result);
        Integer previous = fingerprints.put(key, fingerprint);
        if (previous != null && previous != fingerprint) {
            changed.addAll(touched);
        }
    }

    public Set<BlockPos> drainChanged() {
        if (changed.isEmpty()) {
            return Set.of();
        }
        Set<BlockPos> result = new HashSet<>(changed);
        changed.clear();
        return result;
    }

    public boolean isTracking() {
        return !frames.isEmpty();
    }

    private static int fingerprint(Object inputs, Object result) {
        try {
            return Objects.hash(inputs, result);
        } catch (RuntimeException e) {
            return 0;
        }
    }
}
