package com.radiologistics.create.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.radiologistics.create.Radiologistics;
import com.radiologistics.create.block.MainComputerBlockEntity;
import com.radiologistics.create.compat.SableIntegrationHelper;
import com.radiologistics.create.link.LinkPorts;
import com.radiologistics.create.link.LinkRequests;
import com.radiologistics.create.link.ModuleLink;
import com.radiologistics.create.link.ModuleLinker;
import com.radiologistics.create.link.PortSocket;
import com.radiologistics.create.link.ScreenGroups;
import com.radiologistics.create.network.LinkRequestPacket;
import com.radiologistics.create.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@EventBusSubscriber(modid = Radiologistics.MODID, value = Dist.CLIENT)
public final class PortMarkers {
    public enum Kind { COMPUTER, MODULE }

    public record Marker(BlockPos pos, Vec3 point, Kind kind, boolean usable) {
    }

    private record Candidate(BlockPos pos, Kind kind) {
    }

    private static final double RANGE = 24.0;
    private static final int SCAN_INTERVAL = 10;
    private static final double SIZE = 0.07;
    private static final int COLOR = 0x5CC6FF;
    private static final int HOVER_COLOR = 0xFFFFFF;
    private static final int DISABLED_COLOR = 0x7C828C;
    private static List<Candidate> candidates = List.of();
    private static List<Marker> markers = List.of();
    @Nullable
    private static Marker hovered;
    @Nullable
    private static BlockPos dragStart;
    private static InteractionHand dragHand = InteractionHand.MAIN_HAND;
    private static boolean active;
    private static int scanTimer;
    private static RenderType markerType;

    private PortMarkers() {
    }

    @Nullable
    public static InteractionHand toolHand(Player player) {
        if (LinkRequests.isRadioTool(player.getMainHandItem())) {
            return InteractionHand.MAIN_HAND;
        }
        if (LinkRequests.isRadioTool(player.getOffhandItem())) {
            return InteractionHand.OFF_HAND;
        }
        return null;
    }

    @Nullable
    public static BlockPos dragStart() {
        return dragStart;
    }

    public static InteractionHand dragHand() {
        return dragHand;
    }

    @Nullable
    public static Marker hovered() {
        return hovered;
    }

    @Nullable
    public static BlockPos focus() {
        if (dragStart != null) {
            return dragStart;
        }
        return hovered != null ? hovered.pos() : null;
    }

    private static void reset() {
        active = false;
        candidates = List.of();
        markers = List.of();
        hovered = null;
        cancelDrag();
    }

    private static void cancelDrag() {
        dragStart = null;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.level == null) {
            reset();
            return;
        }
        InteractionHand hand = toolHand(player);
        if (hand == null) {
            reset();
            return;
        }
        if (!active) {
            active = true;
            scanTimer = 0;
            cancelDrag();
        }
        if (--scanTimer <= 0) {
            candidates = scan(mc.level, player);
            scanTimer = SCAN_INTERVAL;
        }
        if (dragStart == null) {
            return;
        }
        if (hand != dragHand || mc.screen != null) {
            cancelDrag();
            return;
        }
        if (!mc.options.keyUse.isDown()) {
            release();
        }
    }

    private static void release() {
        Marker target = hovered;
        BlockPos start = dragStart;
        if (start != null && target != null && target.usable()) {
            PacketDistributor.sendToServer(new LinkRequestPacket(dragHand == InteractionHand.OFF_HAND, start, target.pos(), List.of()));
        } else if (start != null) {
            play(ModSounds.LINK_CANCEL.get(), 1.0f, 0.45f);
        }
        cancelDrag();
    }

    @SubscribeEvent
    public static void onInteract(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) {
            return;
        }
        InteractionHand hand = toolHand(player);
        if (hand == null) {
            return;
        }
        if (dragStart != null) {
            event.setCanceled(true);
            event.setSwingHand(false);
            return;
        }
        Marker marker = hovered;
        if (marker == null) {
            return;
        }
        event.setCanceled(true);
        event.setSwingHand(false);
        if (!marker.usable()) {
            message(player, marker.kind() == Kind.COMPUTER ? "message.radiologistics.socket.computer_needs_tube" : "message.radiologistics.socket.needs_tube", ChatFormatting.RED);
            play(ModSounds.LINK_CANCEL.get(), 1.0f, 0.45f);
            return;
        }
        dragStart = marker.pos();
        dragHand = hand;
        play(ModSounds.FORK_RING.get(), 1.0f, 0.9f);
    }

    private static void message(Player player, String key, ChatFormatting color) {
        player.displayClientMessage(Component.translatable(key).withStyle(color), true);
    }

    private static void play(SoundEvent sound, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }

    private static List<Candidate> scan(ClientLevel level, Player player) {
        List<Candidate> out = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        Vec3 eye = player.getEyePosition();
        int minCx = SectionPos.blockToSectionCoord(eye.x - RANGE);
        int maxCx = SectionPos.blockToSectionCoord(eye.x + RANGE);
        int minCz = SectionPos.blockToSectionCoord(eye.z - RANGE);
        int maxCz = SectionPos.blockToSectionCoord(eye.z + RANGE);
        double rangeSqr = RANGE * RANGE;
        for (int cx = minCx; cx <= maxCx; cx++) {
            for (int cz = minCz; cz <= maxCz; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunk(cx, cz, false);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    BlockPos pos = be.getBlockPos();
                    if (Vec3.atCenterOf(pos).distanceToSqr(eye) <= rangeSqr) {
                        addEndpoint(level, pos, out, seen);
                    }
                }
            }
        }
        for (MainComputerBlockEntity computer : MainComputerBlockEntity.CLIENT_COMPUTERS) {
            if (computer.isRemoved() || computer.getLevel() != level) {
                continue;
            }
            if (MainComputerBlockEntity.getWorldPos(level, computer.getBlockPos()).distanceToSqr(eye) <= rangeSqr) {
                addEndpoint(level, computer.getBlockPos(), out, seen);
            }
            for (java.util.Map.Entry<BlockPos, ModuleLink> entry : computer.getPhysicalLinks().entrySet()) {
                if (MainComputerBlockEntity.getWorldPos(level, entry.getKey()).distanceToSqr(eye) <= rangeSqr) {
                    addEndpoint(level, entry.getKey(), out, seen);
                }
            }
        }
        return out;
    }

    private static void addEndpoint(ClientLevel level, BlockPos pos, List<Candidate> out, Set<BlockPos> seen) {
        if (seen.contains(pos)) {
            return;
        }
        if (ModuleLinker.isComputer(level, pos)) {
            seen.add(pos);
            out.add(new Candidate(pos.immutable(), Kind.COMPUTER));
        } else if (ModuleLinker.isLinkTarget(level, pos)) {
            seen.add(pos);
            out.add(new Candidate(pos.immutable(), Kind.MODULE));
        }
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
    private static Marker markerOf(ClientLevel level, Candidate candidate) {
        BlockPos pos = candidate.pos();
        BlockState state = level.getBlockState(pos);
        Vec3 local = LinkPorts.localRadioPort(state);
        if (local == null) {
            AABB box = new AABB(0, 0, 0, 1, 1, 1);
            VoxelShape shape = state.getShape(level, pos);
            if (!shape.isEmpty()) {
                box = shape.bounds();
            }
            local = box.getCenter();
        }
        Vec3 point = SableIntegrationHelper.projectOutOfSubLevel(level, Vec3.atLowerCornerOf(pos).add(local));
        boolean usable = PortSocket.canUseRadio(state) || (candidate.kind() == Kind.MODULE && isLinked(pos));
        return new Marker(pos, point, candidate.kind(), usable);
    }

    private static void refresh(Minecraft mc, ClientLevel level, Camera camera) {
        List<Candidate> list = new ArrayList<>(candidates);
        HitResult hit = mc.hitResult;
        if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = ScreenGroups.targetOf(level, blockHit.getBlockPos());
            boolean known = false;
            for (Candidate candidate : list) {
                if (candidate.pos().equals(pos)) {
                    known = true;
                    break;
                }
            }
            if (!known) {
                List<Candidate> extra = new ArrayList<>();
                addEndpoint(level, pos, extra, new HashSet<>());
                list.addAll(extra);
            }
        }
        List<Marker> built = new ArrayList<>(list.size());
        for (Candidate candidate : list) {
            Marker marker = markerOf(level, candidate);
            if (marker != null) {
                built.add(marker);
            }
        }
        markers = built;
        Vec3 eye = camera.getPosition();
        Vector3f look = camera.getLookVector();
        Vec3 dir = new Vec3(look.x(), look.y(), look.z());
        Marker best = null;
        double bestScore = 1.0;
        for (Marker marker : built) {
            Vec3 v = marker.point().subtract(eye);
            double t = v.dot(dir);
            if (t < 0.2 || t > RANGE + 8.0) {
                continue;
            }
            double perp = v.subtract(dir.scale(t)).length();
            double radius = 0.14 + t * 0.014;
            double score = perp / radius;
            if (score < bestScore) {
                bestScore = score;
                best = marker;
            }
        }
        Marker previous = hovered;
        hovered = best;
        if (best != null && (previous == null || !previous.pos().equals(best.pos()))) {
            play(ModSounds.PORT_HOVER.get(), 1.0f, 0.35f);
        }
    }

    private static RenderType markerType() {
        if (markerType == null) {
            markerType = RenderType.create("radiologistics_port_marker", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 2048, false, false,
                RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.POSITION_COLOR_SHADER)
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setDepthTestState(RenderStateShard.NO_DEPTH_TEST)
                    .createCompositeState(false));
        }
        return markerType;
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || !active) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) {
            return;
        }
        Camera camera = event.getCamera();
        refresh(mc, level, camera);
        if (markers.isEmpty()) {
            return;
        }
        Vec3 cam = camera.getPosition();
        Vector3f leftVector = camera.getLeftVector();
        Vector3f upVector = camera.getUpVector();
        Vec3 left = new Vec3(leftVector.x(), leftVector.y(), leftVector.z());
        Vec3 up = new Vec3(upVector.x(), upVector.y(), upVector.z());
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        modelView.mul(event.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        PoseStack.Pose pose = new PoseStack().last();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer consumer = buffers.getBuffer(markerType());
        for (Marker marker : markers) {
            drawMarker(consumer, pose, cam, left, up, marker);
        }
        buffers.endBatch(markerType());
        modelView.popMatrix();
        RenderSystem.applyModelViewMatrix();
    }

    private static void drawMarker(VertexConsumer consumer, PoseStack.Pose pose, Vec3 cam, Vec3 left, Vec3 up, Marker marker) {
        Vec3 center = marker.point().subtract(cam);
        double scale = Math.max(1.0, center.length() / 8.0);
        boolean highlighted = marker.pos().equals(dragStart) || (hovered != null && hovered.pos().equals(marker.pos()));
        double size = SIZE * scale * (highlighted ? 1.35 : 1.0);
        int color = !marker.usable() ? DISABLED_COLOR : highlighted ? HOVER_COLOR : COLOR;
        float alpha = marker.usable() ? 0.9f : 0.45f;
        Vec3 l = left.scale(size);
        Vec3 u = up.scale(size);
        vertex(consumer, pose, center.add(u), color, alpha);
        vertex(consumer, pose, center.add(l), color, alpha);
        vertex(consumer, pose, center.subtract(u), color, alpha);
        vertex(consumer, pose, center.subtract(l), color, alpha);
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, Vec3 p, int color, float alpha) {
        consumer.addVertex(pose, (float) p.x, (float) p.y, (float) p.z)
            .setColor((color >> 16) & 0xFF, (color >> 8) & 0xFF, color & 0xFF, Math.max(0, Math.min(255, Math.round(alpha * 255.0f))));
    }
}
