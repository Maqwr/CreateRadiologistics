package com.radiologistics.create.ponder;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class PonderBuild {
    public static final Map<String, PonderBuild> ALL = new ConcurrentHashMap<>();
    public static final java.util.Set<String> MISSING = ConcurrentHashMap.newKeySet();

    public record Link(List<BlockPos> path, boolean radio) {
    }

    public record Glue(AABB box, boolean honey) {
    }

    public final String id;
    public final List<Link> links = new ArrayList<>();
    public final List<Glue> glue = new ArrayList<>();
    public final Map<String, BlockPos> marks = new LinkedHashMap<>();

    private PonderBuild(String id) {
        this.id = id;
    }

    static PonderBuild start(String id) {
        PonderBuild build = new PonderBuild(id);
        ALL.put(id, build);
        return build;
    }

    public BlockPos mark(String name) {
        BlockPos pos = marks.get(name);
        if (pos == null) {
            throw new IllegalArgumentException(id + " has no mark " + name);
        }
        return pos;
    }
}
