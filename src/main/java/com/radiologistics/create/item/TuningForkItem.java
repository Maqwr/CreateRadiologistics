package com.radiologistics.create.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class TuningForkItem extends Item {
    public TuningForkItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        boolean shift = net.neoforged.fml.loading.FMLEnvironment.dist == net.neoforged.api.distmarker.Dist.CLIENT && ClientHelper.isShiftDown();
        if (shift) {
            String key = "tooltip.radiologistics.tuning_fork";
            String translated = Component.translatable(key).getString();
            if (!translated.equals(key)) {
                for (String line : translated.split("\n")) {
                    tooltip.add(ModBlockItem.parseFormatting(line));
                }
            }
        } else {
            tooltip.add(Component.translatable("tooltip.radiologistics.hold_shift").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
