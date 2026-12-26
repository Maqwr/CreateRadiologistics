package com.radiologistics.create.link;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

public final class ModuleLink {
    public enum Kind {
        CABLE("cable"),
        RADIO("radio");

        private final String id;

        Kind(String id) {
            this.id = id;
        }

        public String id() {
            return id;
        }

        public static Kind byId(String id) {
            for (Kind kind : values()) {
                if (kind.id.equals(id)) {
                    return kind;
                }
            }
            return RADIO;
        }
    }

    public static final double MAX_CABLE_LENGTH = 24.0;
    public static final double MAX_RADIO_LENGTH = 16.0;
    public static final double BREAK_SLACK = 1.5;
    public static final double BLOCKS_PER_CABLE = 2.0;
    public static final int DEFAULT_CABLE_COLOR = 0x4F6272;
    public static final int RADIO_COLOR = 0x45B8FF;
    public static final String LIST_KEY = "physicalLinks";

    private static final ModuleLink RADIO_LINK = new ModuleLink(Kind.RADIO, RADIO_COLOR, false, List.of(), 0);
    private static final ModuleLink LEGACY_LINK = new ModuleLink(Kind.RADIO, RADIO_COLOR, true, List.of(), 0);

    private final Kind kind;
    private final int color;
    private final boolean legacy;
    private final List<BlockPos> mounts;
    private final int cableItems;

    private ModuleLink(Kind kind, int color, boolean legacy, List<BlockPos> mounts, int cableItems) {
        this.kind = kind;
        this.color = color & 0xFFFFFF;
        this.legacy = legacy;
        this.mounts = Collections.unmodifiableList(new ArrayList<>(mounts));
        this.cableItems = Math.max(0, cableItems);
    }

    public static ModuleLink cable(int color, List<BlockPos> mounts, int cableItems) {
        return new ModuleLink(Kind.CABLE, color, false, mounts, cableItems);
    }

    public static ModuleLink radio() {
        return RADIO_LINK;
    }

    public static ModuleLink legacy() {
        return LEGACY_LINK;
    }

    public Kind kind() {
        return kind;
    }

    public boolean isCable() {
        return kind == Kind.CABLE;
    }

    public int color() {
        return color;
    }

    public boolean isLegacy() {
        return legacy;
    }

    public List<BlockPos> mounts() {
        return mounts;
    }

    public int cableItems() {
        return cableItems;
    }

    public ModuleLink relocated(Function<BlockPos, BlockPos> relocate) {
        if (mounts.isEmpty()) {
            return this;
        }
        List<BlockPos> moved = new ArrayList<>(mounts.size());
        for (BlockPos mount : mounts) {
            moved.add(relocate.apply(mount));
        }
        return moved.equals(mounts) ? this : new ModuleLink(kind, color, legacy, moved, cableItems);
    }

    public boolean passesThrough(BlockPos mount) {
        return mounts.contains(mount);
    }

    public double maxLength() {
        if (legacy) {
            return Double.POSITIVE_INFINITY;
        }
        return kind == Kind.CABLE ? MAX_CABLE_LENGTH : MAX_RADIO_LENGTH;
    }

    public boolean isOverstretched(double straightDistance) {
        return straightDistance > maxLength() + BREAK_SLACK;
    }

    public static double pathLength(List<Vec3> points) {
        double length = 0;
        for (int i = 1; i < points.size(); i++) {
            length += points.get(i - 1).distanceTo(points.get(i));
        }
        return length;
    }

    public static int cableCost(double length) {
        return Math.max(1, (int) Math.ceil(length / BLOCKS_PER_CABLE - 1.0E-9));
    }

    public CompoundTag save(BlockPos origin) {
        CompoundTag tag = new CompoundTag();
        tag.putString("kind", kind.id());
        if (kind == Kind.CABLE) {
            tag.putInt("color", color);
            tag.putInt("items", cableItems);
        }
        if (legacy) {
            tag.putBoolean("legacy", true);
        }
        if (!mounts.isEmpty()) {
            ListTag list = new ListTag();
            for (BlockPos mount : mounts) {
                list.add(offsetTag(origin, mount));
            }
            tag.put("mounts", list);
        }
        return tag;
    }

    public static ModuleLink load(CompoundTag tag, BlockPos origin) {
        Kind kind = Kind.byId(tag.getString("kind"));
        boolean legacy = tag.getBoolean("legacy");
        if (kind == Kind.RADIO) {
            return legacy ? LEGACY_LINK : RADIO_LINK;
        }
        List<BlockPos> mounts = new ArrayList<>();
        ListTag list = tag.getList("mounts", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            mounts.add(fromOffsetTag(origin, list.getCompound(i)));
        }
        int color = tag.contains("color") ? tag.getInt("color") : DEFAULT_CABLE_COLOR;
        return new ModuleLink(Kind.CABLE, color, legacy, mounts, tag.getInt("items"));
    }

    public static ListTag saveAll(Collection<BlockPos> linkedModules, Function<BlockPos, ModuleLink> links, BlockPos origin) {
        ListTag list = new ListTag();
        for (BlockPos modulePos : new LinkedHashSet<>(linkedModules)) {
            if (modulePos != null) {
                CompoundTag linkTag = links.apply(modulePos).save(origin);
                linkTag.put("module", offsetTag(origin, modulePos));
                list.add(linkTag);
            }
        }
        return list;
    }

    public static Map<BlockPos, ModuleLink> loadAll(CompoundTag tag, BlockPos origin, Collection<BlockPos> linkedModules) {
        Map<BlockPos, ModuleLink> result = new LinkedHashMap<>();
        boolean present = tag.contains(LIST_KEY, Tag.TAG_LIST);
        if (present) {
            ListTag list = tag.getList(LIST_KEY, Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag linkTag = list.getCompound(i);
                result.put(fromOffsetTag(origin, linkTag.getCompound("module")), load(linkTag, origin));
            }
        }
        for (BlockPos modulePos : linkedModules) {
            if (modulePos != null && !result.containsKey(modulePos)) {
                result.put(modulePos, present ? RADIO_LINK : LEGACY_LINK);
            }
        }
        return result;
    }

    public static CompoundTag offsetTag(BlockPos origin, BlockPos pos) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("dx", pos.getX() - origin.getX());
        tag.putInt("dy", pos.getY() - origin.getY());
        tag.putInt("dz", pos.getZ() - origin.getZ());
        return tag;
    }

    public static BlockPos fromOffsetTag(BlockPos origin, CompoundTag tag) {
        return new BlockPos(origin.getX() + tag.getInt("dx"), origin.getY() + tag.getInt("dy"), origin.getZ() + tag.getInt("dz"));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ModuleLink other)) return false;
        return kind == other.kind && color == other.color && legacy == other.legacy && cableItems == other.cableItems && mounts.equals(other.mounts);
    }

    @Override
    public int hashCode() {
        return Objects.hash(kind, color, legacy, mounts, cableItems);
    }
}
