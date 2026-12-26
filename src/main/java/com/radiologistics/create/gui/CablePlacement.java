package com.radiologistics.create.gui;

import com.radiologistics.create.Radiologistics;
import com.radiologistics.create.block.CableMountBlock;
import com.radiologistics.create.block.MainComputerBlockEntity;
import com.radiologistics.create.link.LinkRequests;
import com.radiologistics.create.link.ModuleLink;
import com.radiologistics.create.link.ModuleLinker;
import com.radiologistics.create.link.PortSocket;
import com.radiologistics.create.link.ScreenGroups;
import com.radiologistics.create.network.LinkRequestPacket;
import com.radiologistics.create.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@EventBusSubscriber(modid = Radiologistics.MODID, value = Dist.CLIENT)
public final class CablePlacement {
    public enum Kind { NONE, COMPUTER, MODULE, MOUNT }

    private static final double MAX_DISTANCE = 32.0;
    private static final int MESSAGE_HOLD = 40;
    @Nullable
    private static BlockPos start;
    private static final List<BlockPos> route = new ArrayList<>();
    private static InteractionHand hand = InteractionHand.MAIN_HAND;
    private static int infoTimer;
    private static int messageHold;

    private CablePlacement() {
    }

    @Nullable
    public static InteractionHand cableHand(Player player) {
        if (LinkRequests.isCableTool(player.getMainHandItem())) {
            return InteractionHand.MAIN_HAND;
        }
        if (LinkRequests.isCableTool(player.getOffhandItem())) {
            return InteractionHand.OFF_HAND;
        }
        return null;
    }

    @Nullable
    public static BlockPos start() {
        return start;
    }

    public static List<BlockPos> route() {
        return List.copyOf(route);
    }

    public static InteractionHand hand() {
        return hand;
    }

    @Nullable
    public static BlockPos focus(Player player) {
        if (start != null) {
            return start;
        }
        BlockPos pos = hitBlock(Minecraft.getInstance());
        if (pos == null || !(player.level() instanceof ClientLevel level)) {
            return null;
        }
        Kind kind = classify(level, pos);
        return kind == Kind.COMPUTER || kind == Kind.MODULE ? pos : null;
    }

    @Nullable
    public static BlockPos target(ClientLevel level) {
        if (start == null) {
            return null;
        }
        BlockPos pos = hitBlock(Minecraft.getInstance());
        if (pos == null || pos.equals(start)) {
            return null;
        }
        Kind kind = classify(level, pos);
        if (kind != Kind.COMPUTER && kind != Kind.MODULE) {
            return null;
        }
        if ((kind == Kind.COMPUTER) == (classify(level, start) == Kind.COMPUTER) || problem(level, pos, kind) != null) {
            return null;
        }
        return pos;
    }

    public static Vec3 handPoint(Player player, float partial) {
        Vec3 view = player.getViewVector(partial);
        Vec3 right = new Vec3(-view.z, 0.0, view.x);
        right = right.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : right.normalize();
        boolean rightSide = (hand == InteractionHand.MAIN_HAND) == (player.getMainArm() == HumanoidArm.RIGHT);
        return player.getEyePosition(partial).add(view.scale(0.85)).add(right.scale(rightSide ? 0.32 : -0.32)).add(0.0, -0.3, 0.0);
    }

    public static Kind classify(ClientLevel level, BlockPos pos) {
        if (ModuleLinker.isComputer(level, pos)) {
            return Kind.COMPUTER;
        }
        if (ModuleLinker.isLinkTarget(level, pos)) {
            return Kind.MODULE;
        }
        if (level.getBlockState(pos).getBlock() instanceof CableMountBlock) {
            return Kind.MOUNT;
        }
        return Kind.NONE;
    }

    public static double pathLength(ClientLevel level, Vec3 end) {
        if (start == null) {
            return 0.0;
        }
        List<Vec3> points = new ArrayList<>();
        points.add(MainComputerBlockEntity.getWorldPos(level, start));
        for (BlockPos mount : route) {
            points.add(CableMountBlock.worldAnchor(level, mount));
        }
        points.add(end);
        return ModuleLink.pathLength(points);
    }

    @Nullable
    private static String problem(ClientLevel level, BlockPos pos, Kind kind) {
        if (kind != Kind.MODULE && kind != Kind.COMPUTER) {
            return null;
        }
        if (!PortSocket.canUseCable(level.getBlockState(pos))) {
            return "message.radiologistics.socket.tube_blocks_cable";
        }
        if (kind == Kind.MODULE && isLinked(pos)) {
            return "message.radiologistics.link.already_linked";
        }
        return null;
    }

    private static boolean isLinked(BlockPos pos) {
        for (MainComputerBlockEntity computer : MainComputerBlockEntity.CLIENT_COMPUTERS) {
            if (!computer.isRemoved() && computer.getPhysicalLinks().containsKey(pos)) {
                return true;
            }
        }
        return false;
    }

    @Nullable
    private static BlockPos hitBlock(Minecraft mc) {
        HitResult hit = mc.hitResult;
        if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK) {
            return mc.level == null ? blockHit.getBlockPos() : ScreenGroups.targetOf(mc.level, blockHit.getBlockPos());
        }
        return null;
    }

    @SubscribeEvent
    public static void onInteract(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        ClientLevel level = mc.level;
        if (player == null || level == null) {
            return;
        }
        InteractionHand held = start != null ? hand : cableHand(player);
        if (held == null || !LinkRequests.isCableTool(player.getItemInHand(held))) {
            return;
        }
        BlockPos pos = hitBlock(mc);
        Kind kind = pos == null ? Kind.NONE : classify(level, pos);
        if (start == null) {
            if (kind == Kind.NONE) {
                return;
            }
            event.setCanceled(true);
            event.setSwingHand(false);
            if (kind == Kind.MOUNT) {
                fail(player, "message.radiologistics.link.start_at_port");
                return;
            }
            String problem = problem(level, pos, kind);
            if (problem != null) {
                fail(player, problem);
                return;
            }
            start = pos.immutable();
            hand = held;
            route.clear();
            infoTimer = 0;
            messageHold = 0;
            play(ModSounds.CABLE_GRAB, 1.0f, 0.7f);
            event.setSwingHand(true);
            return;
        }
        if (pos == null) {
            event.setCanceled(true);
            event.setSwingHand(false);
            cancel(player);
            return;
        }
        if (kind == Kind.NONE) {
            return;
        }
        event.setCanceled(true);
        event.setSwingHand(false);
        if (kind == Kind.MOUNT) {
            toggleMount(pos);
            event.setSwingHand(true);
            return;
        }
        if (pos.equals(start)) {
            cancel(player);
            return;
        }
        if ((kind == Kind.COMPUTER) == (classify(level, start) == Kind.COMPUTER)) {
            fail(player, "message.radiologistics.link.needs_computer");
            return;
        }
        String problem = problem(level, pos, kind);
        if (problem != null) {
            fail(player, problem);
            return;
        }
        PacketDistributor.sendToServer(new LinkRequestPacket(hand == InteractionHand.OFF_HAND, start, pos.immutable(), List.copyOf(route)));
        event.setSwingHand(true);
        reset();
    }

    private static void toggleMount(BlockPos pos) {
        int index = route.indexOf(pos);
        if (index >= 0) {
            while (route.size() > index) {
                route.remove(route.size() - 1);
            }
            play(ModSounds.MOUNT_UNHOOK, 1.0f, 0.6f);
        } else if (route.size() < LinkRequests.MAX_MOUNTS) {
            route.add(pos.immutable());
            play(ModSounds.MOUNT_HOOK, 1.0f, 0.6f);
        }
        infoTimer = 0;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (start == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        ClientLevel level = mc.level;
        if (player == null || level == null) {
            reset();
            return;
        }
        if (!LinkRequests.isCableTool(player.getItemInHand(hand))) {
            reset();
            return;
        }
        Kind kind = classify(level, start);
        if (kind != Kind.COMPUTER && kind != Kind.MODULE) {
            cancel(player);
            return;
        }
        route.removeIf(mount -> !(level.getBlockState(mount).getBlock() instanceof CableMountBlock));
        Vec3 origin = MainComputerBlockEntity.getWorldPos(level, start);
        if (origin.distanceTo(player.getEyePosition()) > MAX_DISTANCE) {
            cancel(player);
            return;
        }
        if (messageHold > 0) {
            messageHold--;
            return;
        }
        if (--infoTimer > 0) {
            return;
        }
        infoTimer = 5;
        BlockPos target = target(level);
        Vec3 end = target != null ? MainComputerBlockEntity.getWorldPos(level, target) : handPoint(player, 1.0f);
        double length = pathLength(level, end);
        boolean tooLong = length > ModuleLink.MAX_CABLE_LENGTH;
        player.displayClientMessage(Component.translatable("message.radiologistics.link.cable_length",
                String.format(Locale.ROOT, "%.1f", length), (int) ModuleLink.MAX_CABLE_LENGTH, ModuleLink.cableCost(length))
            .withStyle(tooLong ? ChatFormatting.RED : ChatFormatting.GRAY), true);
    }

    private static void fail(Player player, String key) {
        player.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.RED), true);
        messageHold = MESSAGE_HOLD;
        play(ModSounds.CABLE_CANCEL, 1.0f, 0.5f);
    }

    private static void cancel(Player player) {
        reset();
        player.displayClientMessage(Component.empty(), true);
        play(ModSounds.CABLE_CANCEL, 1.0f, 0.5f);
    }

    private static void reset() {
        start = null;
        route.clear();
        messageHold = 0;
    }

    private static void play(DeferredHolder<SoundEvent, SoundEvent> sound, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound.get(), pitch, volume));
    }
}
