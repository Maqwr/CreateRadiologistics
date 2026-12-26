package com.radiologistics.create.link;

import com.radiologistics.create.block.CableMountBlock;
import com.radiologistics.create.block.MainComputerBlockEntity;
import com.radiologistics.create.block.WrenchHelper;
import com.radiologistics.create.registry.ModItems;
import com.radiologistics.create.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public final class LinkRequests {
    public static final double REACH = 40.0;
    public static final int MAX_MOUNTS = 64;
    public static final double CUT_SLACK = 3.0;

    private LinkRequests() {
    }

    public static boolean isRadioTool(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ModItems.TUNING_FORK.get());
    }

    public static boolean isCableTool(ItemStack stack) {
        return CableItems.isCable(stack);
    }

    public static boolean isLinkTool(ItemStack stack) {
        return isRadioTool(stack) || isCableTool(stack);
    }

    public static boolean isShears(ItemStack stack) {
        return !stack.isEmpty() && (stack.is(Tags.Items.TOOLS_SHEAR) || stack.getItem() instanceof ShearsItem);
    }

    public static boolean isWrench(ItemStack stack) {
        return !stack.isEmpty() && (stack.is(Tags.Items.TOOLS_WRENCH) || WrenchHelper.isWrench(stack));
    }

    public static boolean isCableCutter(ItemStack stack) {
        return isShears(stack) || isWrench(stack);
    }

    public static void handle(Player player, InteractionHand hand, BlockPos start, BlockPos end, List<BlockPos> route) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isLinkTool(stack)) {
            return;
        }
        boolean radio = isRadioTool(stack);
        Level level = player.level();
        if (!inReach(level, player, start) || !inReach(level, player, end)) {
            return;
        }
        BlockPos from = ScreenGroups.targetOf(level, start);
        BlockPos to = ScreenGroups.targetOf(level, end);
        if (from.equals(to)) {
            if (radio) {
                unlinkSingle(level, player, from);
            }
            return;
        }
        boolean fromComputer = ModuleLinker.isComputer(level, from);
        boolean toComputer = ModuleLinker.isComputer(level, to);
        if (fromComputer == toComputer) {
            message(player, "message.radiologistics.link.needs_computer", ChatFormatting.RED);
            return;
        }
        BlockPos computerPos = fromComputer ? from : to;
        BlockPos modulePos = fromComputer ? to : from;
        if (!ModuleLinker.isLinkTarget(level, modulePos)
            || !(level.getBlockEntity(computerPos) instanceof MainComputerBlockEntity computer)) {
            return;
        }
        if (radio) {
            if (ModuleLinker.isLinked(level, computer, modulePos)) {
                disconnect(level, player, computer, modulePos);
            } else {
                connectRadio(level, player, computer, modulePos);
            }
            return;
        }
        if (ModuleLinker.isLinked(level, computer, modulePos) || PortSocket.linkedComputer(level, modulePos) != null) {
            message(player, "message.radiologistics.link.already_linked", ChatFormatting.RED);
            return;
        }
        List<BlockPos> mounts = new ArrayList<>();
        for (BlockPos mount : route) {
            if (mounts.size() >= MAX_MOUNTS) {
                break;
            }
            if (!mounts.contains(mount) && inReach(level, player, mount) && level.getBlockState(mount).getBlock() instanceof CableMountBlock) {
                mounts.add(mount.immutable());
            }
        }
        if (fromComputer) {
            Collections.reverse(mounts);
        }
        connectCable(level, player, stack, computer, modulePos, mounts);
    }

    private static boolean inReach(Level level, Player player, BlockPos pos) {
        return level.isLoaded(pos) && MainComputerBlockEntity.getWorldPos(level, pos).distanceTo(player.getEyePosition()) <= REACH;
    }

    private static void unlinkSingle(Level level, Player player, BlockPos pos) {
        if (ModuleLinker.isComputer(level, pos)) {
            return;
        }
        MainComputerBlockEntity computer = PortSocket.linkedComputer(level, pos);
        if (computer != null) {
            if (computer.getPhysicalLink(pos).isCable()) {
                message(player, "message.radiologistics.link.cable_needs_tool", ChatFormatting.GRAY);
            } else {
                disconnect(level, player, computer, pos);
            }
        } else if (ModuleLinker.isLinkTarget(level, pos)) {
            message(player, "message.radiologistics.link.drag_hint", ChatFormatting.GRAY);
        }
    }

    public static void disconnect(Level level, Player player, MainComputerBlockEntity computer, BlockPos modulePos) {
        ModuleLink removed = ModuleLinker.disconnect(level, computer, modulePos, player);
        if (removed == null) {
            return;
        }
        if (removed.isCable()) {
            refund(player, removed);
            playCableEnds(level, computer.getBlockPos(), modulePos, ModSounds.CABLE_UNPLUG.get());
        } else {
            level.playSound(null, modulePos, ModSounds.RADIO_UNLINK.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
            level.playSound(null, computer.getBlockPos(), ModSounds.RADIO_UNLINK.get(), SoundSource.BLOCKS, 0.6f, 1.1f);
        }
    }

    public static void cut(Player player, BlockPos computerPos, BlockPos modulePos) {
        ItemStack stack = player.getMainHandItem();
        boolean shears = isShears(stack);
        if (!shears && !isWrench(stack)) {
            return;
        }
        Level level = player.level();
        if (!level.isLoaded(computerPos) || !level.isLoaded(modulePos)
            || !(level.getBlockEntity(computerPos) instanceof MainComputerBlockEntity computer)) {
            return;
        }
        ModuleLink link = computer.getPhysicalLinks().get(modulePos);
        if (link == null || !link.isCable()) {
            return;
        }
        List<Vec3> path = cablePath(level, computerPos, modulePos, link);
        Vec3 eye = player.getEyePosition();
        Vec3 closest = closestPoint(path, eye);
        if (closest.distanceTo(eye) > player.blockInteractionRange() + CUT_SLACK) {
            return;
        }
        ModuleLink removed = ModuleLinker.disconnect(level, computer, modulePos, player);
        if (removed == null) {
            return;
        }
        refund(player, removed);
        BlockPos at = BlockPos.containing(closest);
        if (shears) {
            level.playSound(null, at, ModSounds.CABLE_CUT.get(), SoundSource.BLOCKS, 0.7f, 1.0f);
            level.playSound(null, at, SoundEvents.SHEEP_SHEAR, SoundSource.BLOCKS, 0.45f, 1.3f);
            if (!player.getAbilities().instabuild) {
                stack.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
            }
        }
        playCableEnds(level, computerPos, modulePos, ModSounds.CABLE_UNPLUG.get());
    }

    public static List<Vec3> cablePath(Level level, BlockPos computerPos, BlockPos modulePos, ModuleLink link) {
        List<Vec3> points = new ArrayList<>();
        points.add(MainComputerBlockEntity.getWorldPos(level, modulePos));
        for (BlockPos mount : link.mounts()) {
            points.add(CableMountBlock.worldAnchor(level, mount));
        }
        points.add(MainComputerBlockEntity.getWorldPos(level, computerPos));
        return points;
    }

    public static Vec3 closestPoint(List<Vec3> path, Vec3 point) {
        Vec3 best = path.get(0);
        double bestDistance = best.distanceToSqr(point);
        for (int i = 0; i + 1 < path.size(); i++) {
            Vec3 a = path.get(i);
            Vec3 ab = path.get(i + 1).subtract(a);
            double lengthSqr = ab.lengthSqr();
            double t = lengthSqr < 1.0E-12 ? 0.0 : Math.max(0.0, Math.min(1.0, point.subtract(a).dot(ab) / lengthSqr));
            Vec3 candidate = a.add(ab.scale(t));
            double distance = candidate.distanceToSqr(point);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = candidate;
            }
        }
        return best;
    }

    private static void refund(Player player, ModuleLink removed) {
        if (removed.cableItems() > 0 && !player.getAbilities().instabuild) {
            player.getInventory().placeItemBackInInventory(CableItems.stack(removed.color(), removed.cableItems()));
        }
    }

    private static void playCableEnds(Level level, BlockPos computerPos, BlockPos modulePos, net.minecraft.sounds.SoundEvent sound) {
        level.playSound(null, modulePos, sound, SoundSource.BLOCKS, 0.8f, 1.0f);
        level.playSound(null, computerPos, sound, SoundSource.BLOCKS, 0.6f, 0.95f);
    }

    private static void connectRadio(Level level, Player player, MainComputerBlockEntity computer, BlockPos modulePos) {
        if (!PortSocket.canUseRadio(level.getBlockState(modulePos))) {
            message(player, "message.radiologistics.socket.needs_tube", ChatFormatting.RED);
            return;
        }
        if (!PortSocket.canUseRadio(computer.getBlockState())) {
            message(player, "message.radiologistics.socket.computer_needs_tube", ChatFormatting.RED);
            return;
        }
        double distance = MainComputerBlockEntity.getWorldPos(level, modulePos).distanceTo(MainComputerBlockEntity.getWorldPos(level, computer.getBlockPos()));
        if (distance > ModuleLink.MAX_RADIO_LENGTH) {
            tooLong(player, distance, ModuleLink.MAX_RADIO_LENGTH);
            return;
        }
        if (ModuleLinker.connect(level, computer, modulePos, ModuleLink.radio(), player)) {
            level.playSound(null, modulePos, ModSounds.RADIO_LINK.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
            level.playSound(null, computer.getBlockPos(), ModSounds.RADIO_LINK.get(), SoundSource.BLOCKS, 0.6f, 1.2f);
        }
    }

    private static void connectCable(Level level, Player player, ItemStack stack, MainComputerBlockEntity computer, BlockPos modulePos, List<BlockPos> mounts) {
        if (!PortSocket.canUseCable(level.getBlockState(modulePos)) || !PortSocket.canUseCable(computer.getBlockState())) {
            message(player, "message.radiologistics.socket.tube_blocks_cable", ChatFormatting.RED);
            return;
        }
        List<Vec3> points = new ArrayList<>();
        points.add(MainComputerBlockEntity.getWorldPos(level, modulePos));
        for (BlockPos mountPos : mounts) {
            points.add(CableMountBlock.worldAnchor(level, mountPos));
        }
        points.add(MainComputerBlockEntity.getWorldPos(level, computer.getBlockPos()));
        double length = ModuleLink.pathLength(points);
        if (length > ModuleLink.MAX_CABLE_LENGTH) {
            tooLong(player, length, ModuleLink.MAX_CABLE_LENGTH);
            return;
        }
        boolean creative = player.getAbilities().instabuild;
        int cost = ModuleLink.cableCost(length);
        if (!creative && countCable(player) < cost) {
            player.displayClientMessage(Component.translatable("message.radiologistics.link.not_enough_cable", cost).withStyle(ChatFormatting.RED), true);
            return;
        }
        int color = CableItems.colorOf(stack);
        if (ModuleLinker.connect(level, computer, modulePos, ModuleLink.cable(color, mounts, creative ? 0 : cost), player)) {
            if (!creative) {
                consumeCable(player, stack, cost);
            }
            playCableEnds(level, computer.getBlockPos(), modulePos, ModSounds.CABLE_PLUG.get());
        }
    }

    private static void tooLong(Player player, double length, double max) {
        player.displayClientMessage(Component.translatable("message.radiologistics.link.too_long",
            String.format(Locale.ROOT, "%.1f", length), (int) max).withStyle(ChatFormatting.RED), true);
    }

    private static void message(@Nullable Player player, String key, ChatFormatting color) {
        if (player != null) {
            player.displayClientMessage(Component.translatable(key).withStyle(color), true);
        }
    }

    private static int countCable(Player player) {
        int count = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (CableItems.isCable(stack)) {
                count += stack.getCount();
            }
        }
        ItemStack offhand = player.getOffhandItem();
        if (CableItems.isCable(offhand)) {
            count += offhand.getCount();
        }
        return count;
    }

    private static void consumeCable(Player player, ItemStack held, int amount) {
        int fromHeld = Math.min(amount, held.getCount());
        held.shrink(fromHeld);
        int left = amount - fromHeld;
        List<ItemStack> stacks = new ArrayList<>(player.getInventory().items);
        stacks.add(player.getOffhandItem());
        for (ItemStack stack : stacks) {
            if (left <= 0) {
                break;
            }
            if (stack != held && CableItems.isCable(stack)) {
                int take = Math.min(left, stack.getCount());
                stack.shrink(take);
                left -= take;
            }
        }
    }
}
