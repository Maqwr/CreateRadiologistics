package com.radiologistics.create.gui;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.radiologistics.create.Radiologistics;
import com.radiologistics.create.compat.SableIntegrationHelper;
import com.radiologistics.create.link.LinkGeometry;
import com.radiologistics.create.link.LinkPorts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashSet;
import java.util.Set;

@EventBusSubscriber(modid = Radiologistics.MODID, value = Dist.CLIENT)
public final class PortHighlight {
    private static final double SHELL = 0.6 / 16.0;
    private static final double STEP = 0.2;
    private static final double HIT_SLACK = 0.05;
    private static final int ALPHA = 92;
    private static RenderType shellType;

    private record Shell(BlockPos pos, Vec3[] corners, double distance) {
    }

    private PortHighlight() {
    }

    private static RenderType shellType() {
        if (shellType == null) {
            shellType = RenderType.create("radiologistics_socket_shell", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 256, false, true,
                RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.POSITION_COLOR_SHADER)
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .setCullState(RenderStateShard.CULL)
                    .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
                    .createCompositeState(false));
        }
        return shellType;
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        Player player = mc.player;
        if (level == null || player == null || player.isSpectator() || mc.options.hideGui) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Shell shell = find(level, player, mc.hitResult, partial);
        if (shell == null) {
            return;
        }
        Vec3 cam = event.getCamera().getPosition();
        PoseStack.Pose pose = event.getPoseStack().last();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer consumer = buffers.getBuffer(shellType());
        Vec3[] c = new Vec3[8];
        for (int i = 0; i < 8; i++) {
            c[i] = shell.corners()[i].subtract(cam);
        }
        face(consumer, pose, c[0], c[1], c[3], c[2]);
        face(consumer, pose, c[4], c[6], c[7], c[5]);
        face(consumer, pose, c[0], c[4], c[5], c[1]);
        face(consumer, pose, c[2], c[3], c[7], c[6]);
        face(consumer, pose, c[0], c[2], c[6], c[4]);
        face(consumer, pose, c[1], c[5], c[7], c[3]);
        buffers.endBatch(shellType());
    }

    @Nullable
    private static Shell find(ClientLevel level, Player player, @Nullable HitResult hit, float partial) {
        Vec3 eye = player.getEyePosition(partial);
        Vec3 dir = player.getViewVector(partial);
        double limit = player.blockInteractionRange();
        Set<BlockPos> cells = new LinkedHashSet<>();
        if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK) {
            cells.add(blockHit.getBlockPos());
            double distance = blockHit.getLocation().distanceTo(eye);
            if (distance < limit) {
                limit = distance + HIT_SLACK;
            }
        }
        for (double t = 0.0; t <= limit + STEP; t += STEP) {
            BlockPos cell = BlockPos.containing(eye.add(dir.scale(t)));
            cells.add(cell);
            for (Direction side : Direction.values()) {
                cells.add(cell.relative(side));
            }
        }
        Shell best = null;
        for (BlockPos pos : cells) {
            AABB box = LinkPorts.localSocketBox(level.getBlockState(pos));
            if (box == null) {
                continue;
            }
            Vec3[] corners = corners(level, pos, box.inflate(SHELL));
            double distance = LinkGeometry.rayToBox(eye, dir, corners[0], corners[4].subtract(corners[0]), corners[2].subtract(corners[0]), corners[1].subtract(corners[0]));
            if (distance >= 0.0 && distance <= limit && (best == null || distance < best.distance())) {
                best = new Shell(pos.immutable(), corners, distance);
            }
        }
        return best;
    }

    private static Vec3[] corners(ClientLevel level, BlockPos pos, AABB box) {
        Vec3[] out = new Vec3[8];
        for (int i = 0; i < 8; i++) {
            double x = (i & 4) != 0 ? box.maxX : box.minX;
            double y = (i & 2) != 0 ? box.maxY : box.minY;
            double z = (i & 1) != 0 ? box.maxZ : box.minZ;
            out[i] = SableIntegrationHelper.projectOutOfSubLevel(level, new Vec3(pos.getX() + x, pos.getY() + y, pos.getZ() + z));
        }
        return out;
    }

    private static void face(VertexConsumer consumer, PoseStack.Pose pose, Vec3 a, Vec3 b, Vec3 c, Vec3 d) {
        vertex(consumer, pose, a);
        vertex(consumer, pose, b);
        vertex(consumer, pose, c);
        vertex(consumer, pose, d);
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, Vec3 p) {
        consumer.addVertex(pose, (float) p.x, (float) p.y, (float) p.z).setColor(255, 255, 255, ALPHA);
    }
}
