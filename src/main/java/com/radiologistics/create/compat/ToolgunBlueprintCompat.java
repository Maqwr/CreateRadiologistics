package com.radiologistics.create.compat;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.Map;
import java.util.function.Consumer;

public final class ToolgunBlueprintCompat {
    public static final String ORIGINAL_ID_TAG = "RadiologisticsBlockEntityId";
    public static final Map<String, String> ALIASES = Map.of(
        "radiologistics:servo_bearing", "simulated:swivel_bearing",
        "radiologistics:servo_bearing_plate", "simulated:swivel_bearing_link_block"
    );

    private ToolgunBlueprintCompat() {}

    public static String aliasOf(String id) {
        if (id == null) return null;
        return ALIASES.getOrDefault(id, id);
    }

    public static boolean idEquals(String actual, Object expected) {
        if (actual == null) return expected == null;
        return actual.equals(expected) || aliasOf(actual).equals(expected);
    }

    public static CompoundTag disguise(CompoundTag plot) {
        forEachBlockEntity(plot, be -> {
            String id = be.getString("id");
            String alias = ALIASES.get(id);
            if (alias != null && !be.contains(ORIGINAL_ID_TAG)) {
                be.putString(ORIGINAL_ID_TAG, id);
                be.putString("id", alias);
            }
        });
        return plot;
    }

    public static CompoundTag restore(CompoundTag plot) {
        forEachBlockEntity(plot, be -> {
            if (be.contains(ORIGINAL_ID_TAG, Tag.TAG_STRING)) {
                be.putString("id", be.getString(ORIGINAL_ID_TAG));
                be.remove(ORIGINAL_ID_TAG);
            }
        });
        return plot;
    }

    private static void forEachBlockEntity(CompoundTag plot, Consumer<CompoundTag> action) {
        if (plot == null || !plot.contains("chunks", Tag.TAG_COMPOUND)) return;
        CompoundTag chunks = plot.getCompound("chunks");
        for (String key : chunks.getAllKeys()) {
            if (!chunks.contains(key, Tag.TAG_COMPOUND)) continue;
            ListTag list = chunks.getCompound(key).getList("block_entities", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                action.accept(list.getCompound(i));
            }
        }
    }
}
