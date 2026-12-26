package com.radiologistics.create.link;

import com.radiologistics.create.block.AntennaBlockEntity;
import com.radiologistics.create.block.IComputerLinkable;
import com.radiologistics.create.block.MainComputerBlockEntity;
import com.radiologistics.create.block.RadioTransmitterBlockEntity;
import com.radiologistics.create.radio.RadioNetworkManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

public final class LinkRelocation {
    private LinkRelocation() {
    }

    public static BlockPos relocate(BlockPos stored, BlockPos oldOwner, BlockPos newOwner, Map<BlockPos, BlockPos> moved) {
        if (stored == null) {
            return null;
        }
        BlockPos original = stored.subtract(newOwner).offset(oldOwner);
        return moved.getOrDefault(original, original);
    }

    public static boolean relocateItem(CompoundTag tag, Map<BlockPos, BlockPos> moved) {
        BlockPos target = tag.contains("LinkedComputer") ? moved.get(BlockPos.of(tag.getLong("LinkedComputer"))) : null;
        if (target == null) {
            return false;
        }
        tag.putLong("LinkedComputer", target.asLong());
        return true;
    }

    private static void relocateTransmitters(Level level, Map<BlockPos, BlockPos> moved) {
        for (Map.Entry<BlockPos, BlockPos> entry : moved.entrySet()) {
            BlockEntity be = level.getBlockEntity(entry.getValue());
            if (be instanceof RadioTransmitterBlockEntity transmitter && transmitter.getLinkedAntennaPos() != null) {
                BlockPos antennaPos = relocate(transmitter.getLinkedAntennaPos(), entry.getKey(), entry.getValue(), moved);
                transmitter.setLinkedAntennaPos(antennaPos);
                if (MainComputerBlockEntity.resolveBlockEntity(level, antennaPos) instanceof AntennaBlockEntity antenna) {
                    antenna.setComputerPos(entry.getValue());
                    antenna.setChanged();
                }
            } else if (be instanceof AntennaBlockEntity antenna && antenna.getComputerPos() != null
                && MainComputerBlockEntity.resolveBlockEntity(level, antenna.getComputerPos()) instanceof RadioTransmitterBlockEntity transmitter) {
                transmitter.setLinkedAntennaPos(entry.getValue());
            }
        }
    }

    private static void relocateItems(Level level, Map<BlockPos, BlockPos> moved) {
        if (level.getServer() == null) {
            return;
        }
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                ItemStack stack = player.getInventory().getItem(slot);
                CustomData data = stack.get(DataComponents.CUSTOM_DATA);
                if (data == null) continue;
                CompoundTag tag = data.copyTag();
                if (relocateItem(tag, moved)) {
                    stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
                }
            }
        }
    }

    public static Map<BlockPos, BlockPos> moves(Iterable<BlockPos> blocks, Function<BlockPos, BlockPos> transform) {
        Map<BlockPos, BlockPos> moved = new HashMap<>();
        for (BlockPos pos : blocks) {
            BlockPos target = transform.apply(pos);
            if (target != null && !target.equals(pos)) {
                moved.put(pos.immutable(), target.immutable());
            }
        }
        return moved;
    }

    public static void afterMove(Level from, Level to, Iterable<BlockPos> blocks, Function<BlockPos, BlockPos> transform) {
        if (from == null || from.isClientSide()) {
            return;
        }
        Map<BlockPos, BlockPos> moved = moves(blocks, transform);
        if (moved.isEmpty()) {
            return;
        }
        Level target = to != null ? to : from;
        Set<MainComputerBlockEntity> done = new HashSet<>();
        for (Map.Entry<BlockPos, BlockPos> entry : moved.entrySet()) {
            BlockEntity be = target.getBlockEntity(entry.getValue());
            if (be instanceof MainComputerBlockEntity computer) {
                computer.relocateLinks(entry.getKey(), moved);
                done.add(computer);
            } else if (be instanceof IComputerLinkable module && module.getComputerPos() != null) {
                BlockPos computerPos = relocate(module.getComputerPos(), entry.getKey(), entry.getValue(), moved);
                if (!computerPos.equals(module.getComputerPos())) {
                    module.setComputerPos(computerPos);
                    module.setChanged();
                }
            }
        }
        relocateTransmitters(target, moved);
        if (!done.isEmpty()) {
            relocateItems(target, moved);
        }
        List<MainComputerBlockEntity> computers = new ArrayList<>(RadioNetworkManager.activeComputers);
        for (MainComputerBlockEntity computer : computers) {
            if (done.contains(computer) || computer.isRemoved() || (computer.getLevel() != from && computer.getLevel() != target)) {
                continue;
            }
            computer.relocateLinks(computer.getBlockPos(), moved);
        }
    }
}
