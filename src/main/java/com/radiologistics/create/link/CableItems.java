package com.radiologistics.create.link;

import com.radiologistics.create.registry.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;

public final class CableItems {
    private CableItems() {}

    public static boolean isCable(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ModItems.WIRE.get());
    }

    public static int colorOf(ItemStack stack) {
        DyedItemColor dyed = stack.get(DataComponents.DYED_COLOR);
        return dyed != null ? dyed.rgb() & 0xFFFFFF : ModuleLink.DEFAULT_CABLE_COLOR;
    }

    public static ItemStack stack(int color, int count) {
        ItemStack stack = new ItemStack(ModItems.WIRE.get(), Math.max(1, count));
        if ((color & 0xFFFFFF) != ModuleLink.DEFAULT_CABLE_COLOR) {
            stack.set(DataComponents.DYED_COLOR, new DyedItemColor(color & 0xFFFFFF, true));
        }
        return stack;
    }
}
