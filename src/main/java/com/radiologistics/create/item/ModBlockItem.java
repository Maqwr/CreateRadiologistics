package com.radiologistics.create.item;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.Item;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.MutableComponent;

public class ModBlockItem extends BlockItem {
    public ModBlockItem(Block block, Item.Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);

        boolean isShiftDown = false;
        if (net.neoforged.fml.loading.FMLEnvironment.dist == net.neoforged.api.distmarker.Dist.CLIENT) {
            isShiftDown = ClientHelper.isShiftDown();
        }

        if (isShiftDown) {
            String blockId = getBlock().getDescriptionId();
            if (blockId.startsWith("block.")) {
                String key = "tooltip." + blockId.substring(6);
                String translated = net.minecraft.network.chat.Component.translatable(key).getString();
                if (!translated.equals(key)) {
                    for (String line : translated.split("\n")) {
                        tooltipComponents.add(parseFormatting(line));
                    }
                }
            }
        } else {
            tooltipComponents.add(Component.translatable("tooltip.radiologistics.hold_shift").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    public static Component parseFormatting(String text) {
        if (!text.contains("§")) {
            return Component.literal(text).withStyle(ChatFormatting.GRAY);
        }
        MutableComponent root = Component.literal("");
        String[] parts = text.split("§");
        if (!parts[0].isEmpty()) {
            root.append(Component.literal(parts[0]).withStyle(ChatFormatting.GRAY));
        }
        ChatFormatting currentStyle = ChatFormatting.GRAY;
        for (int i = 1; i < parts.length; i++) {
            String part = parts[i];
            if (part.isEmpty()) continue;
            char code = part.charAt(0);
            ChatFormatting format = getFormatByCode(code);
            if (format != null) {
                currentStyle = format;
            }
            if (part.length() > 1) {
                root.append(Component.literal(part.substring(1)).withStyle(currentStyle));
            }
        }
        return root;
    }

    private static ChatFormatting getFormatByCode(char code) {
        return switch (code) {
            case '0' -> ChatFormatting.BLACK;
            case '1' -> ChatFormatting.DARK_BLUE;
            case '2' -> ChatFormatting.DARK_GREEN;
            case '3' -> ChatFormatting.DARK_AQUA;
            case '4' -> ChatFormatting.DARK_RED;
            case '5' -> ChatFormatting.DARK_PURPLE;
            case '6' -> ChatFormatting.GOLD;
            case '7' -> ChatFormatting.GRAY;
            case '8' -> ChatFormatting.DARK_GRAY;
            case '9' -> ChatFormatting.BLUE;
            case 'a' -> ChatFormatting.GREEN;
            case 'b' -> ChatFormatting.AQUA;
            case 'c' -> ChatFormatting.RED;
            case 'd' -> ChatFormatting.LIGHT_PURPLE;
            case 'e' -> ChatFormatting.YELLOW;
            case 'f' -> ChatFormatting.WHITE;
            case 'r' -> ChatFormatting.RESET;
            default -> null;
        };
    }
}
