package com.radiologistics.create.link;

import com.radiologistics.create.Radiologistics;
import com.radiologistics.create.block.MainComputerBlockEntity;
import com.radiologistics.create.radio.RadioNetworkManager;
import com.radiologistics.create.registry.ModItems;
import com.radiologistics.create.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;

@EventBusSubscriber(modid = Radiologistics.MODID)
public final class PortSocket {
    public static final BooleanProperty TUBE = BooleanProperty.create("tube");
    public static final double GRAB_RADIUS = 0.3;

    private PortSocket() {
    }

    public static boolean supportsTube(BlockState state) {
        return state.hasProperty(TUBE) && LinkPorts.localPort(state) != null;
    }

    public static boolean hasTube(BlockState state) {
        return state.hasProperty(TUBE) && state.getValue(TUBE);
    }

    public static boolean isTube(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ModItems.VACUUM_TUBE.get());
    }

    public static boolean canUseRadio(BlockState state) {
        return !supportsTube(state) || hasTube(state);
    }

    public static boolean canUseCable(BlockState state) {
        return !hasTube(state);
    }

    @Nullable
    public static MainComputerBlockEntity linkedComputer(Level level, BlockPos modulePos) {
        for (MainComputerBlockEntity computer : new ArrayList<>(RadioNetworkManager.activeComputers)) {
            if (computer.getLevel() == level && !computer.isRemoved() && computer.getPhysicalLinks().containsKey(modulePos)) {
                return computer;
            }
        }
        return null;
    }

    public static boolean isNearSocket(BlockState state, BlockPos pos, Vec3 hit) {
        Vec3 socket = LinkPorts.localPort(state);
        if (socket == null) {
            return false;
        }
        Vec3 local = hit.subtract(Vec3.atLowerCornerOf(pos));
        Vec3 tube = LinkPorts.localRadioPort(state.setValue(TUBE, true));
        return distanceToSegment(local, socket, tube) <= GRAB_RADIUS;
    }

    static double distanceToSegment(Vec3 point, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double lengthSqr = ab.lengthSqr();
        if (lengthSqr < 1.0E-12) {
            return point.distanceTo(a);
        }
        double t = Math.max(0.0, Math.min(1.0, point.subtract(a).dot(ab) / lengthSqr));
        return point.distanceTo(a.add(ab.scale(t)));
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        Level level = event.getLevel();
        BlockPos pos = ScreenGroups.targetOf(level, event.getPos());
        BlockState state = level.getBlockState(pos);
        if (!supportsTube(state)) {
            return;
        }
        ItemStack stack = player.getItemInHand(event.getHand());
        if (isTube(stack) && !hasTube(state)) {
            event.setCanceled(true);
            event.setCancellationResult(insert(level, pos, state, player, stack));
            return;
        }
        if (event.getHand() == InteractionHand.MAIN_HAND && stack.isEmpty() && player.isSecondaryUseActive()
            && hasTube(state) && isNearSocket(state, pos, event.getHitVec().getLocation())) {
            event.setCanceled(true);
            event.setCancellationResult(remove(level, pos, state, player));
        }
    }

    private static InteractionResult insert(Level level, BlockPos pos, BlockState state, Player player, ItemStack stack) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        MainComputerBlockEntity computer = linkedComputer(level, pos);
        if (computer != null && computer.getPhysicalLink(pos).isCable() || hasCables(level, pos)) {
            player.displayClientMessage(Component.translatable("message.radiologistics.socket.cable_plugged").withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        level.setBlock(pos, state.setValue(TUBE, true), 3);
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        playInsert(level, pos);
        player.displayClientMessage(Component.translatable("message.radiologistics.socket.tube_inserted").withStyle(ChatFormatting.AQUA), true);
        return InteractionResult.CONSUME;
    }

    private static boolean hasCables(Level level, BlockPos pos) {
        if (!(MainComputerBlockEntity.resolveBlockEntity(level, pos) instanceof MainComputerBlockEntity computer)) {
            return false;
        }
        for (ModuleLink link : computer.getPhysicalLinks().values()) {
            if (link.isCable()) {
                return true;
            }
        }
        return false;
    }

    private static InteractionResult remove(Level level, BlockPos pos, BlockState state, Player player) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (level.getBlockEntity(pos) instanceof MainComputerBlockEntity hub) {
            for (java.util.Map.Entry<BlockPos, ModuleLink> entry : new ArrayList<>(hub.getPhysicalLinks().entrySet())) {
                if (!entry.getValue().isCable() && !entry.getValue().isLegacy()) {
                    ModuleLinker.disconnect(level, hub, entry.getKey(), null);
                }
            }
        }
        MainComputerBlockEntity computer = linkedComputer(level, pos);
        if (computer != null && !computer.getPhysicalLink(pos).isCable() && !computer.getPhysicalLink(pos).isLegacy()) {
            ModuleLinker.disconnect(level, computer, pos, null);
        }
        level.setBlock(pos, state.setValue(TUBE, false), 3);
        ItemStack tube = new ItemStack(ModItems.VACUUM_TUBE.get());
        if (!player.getInventory().add(tube)) {
            player.drop(tube, false);
        }
        level.playSound(null, pos, ModSounds.TUBE_REMOVE.get(), SoundSource.BLOCKS, 0.8f, 1.0f);
        player.displayClientMessage(Component.translatable("message.radiologistics.socket.tube_removed").withStyle(ChatFormatting.GRAY), true);
        return InteractionResult.CONSUME;
    }

    private static void playInsert(Level level, BlockPos pos) {
        level.playSound(null, pos, ModSounds.TUBE_INSERT.get(), SoundSource.BLOCKS, 0.8f, 1.0f);
    }
}
