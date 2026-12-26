package com.radiologistics.create.gui;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.radiologistics.create.Radiologistics;
import com.radiologistics.create.block.CableMountBlock;
import com.radiologistics.create.block.MainComputerBlockEntity;
import com.radiologistics.create.compat.SableIntegrationHelper;
import com.radiologistics.create.link.CableItems;
import com.radiologistics.create.link.CableRope;
import com.radiologistics.create.link.LinkGeometry;
import com.radiologistics.create.link.LinkPorts;
import com.radiologistics.create.link.ModuleLink;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@EventBusSubscriber(modid = Radiologistics.MODID, value = Dist.CLIENT)
public final class ModuleLinkRenderer {
    private static final AABB FULL_BLOCK = new AABB(0, 0, 0, 1, 1, 1);
    private static final int SMOOTHING = 2;
    private static final int SETTLE_STEPS = 45;
    private static final int MAX_SETTLES_PER_FRAME = 8;
    private static final double MAX_DISTANCE = 160.0;
    private static final double ACTIVE_HOLD_TICKS = 15.0;
    private static final double ACTIVE_FADE_TICKS = 20.0;
    private static final Map<SpanKey, CableRope> ROPES = new HashMap<>();
    private static final BlockPos.MutableBlockPos PROBE = new BlockPos.MutableBlockPos();
    private static List<CablePath> visibleCables = List.of();
    private static long lastFrame;
    private static int settles;
    @Nullable
    private static BlockPos previewTarget;

    public record CablePath(BlockPos computer, BlockPos module, List<Vec3> points) {
    }

    private record SpanKey(BlockPos owner, BlockPos a, @Nullable BlockPos b) {
    }

    private record End(Vec3 point, @Nullable Vec3 normal) {
    }

    private record Cable(List<Vec3> points, int color, @Nullable BlockPos computer, @Nullable BlockPos module) {
    }


    private ModuleLinkRenderer() {
    }

    public static List<CablePath> visibleCables() {
        return visibleCables;
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            ROPES.clear();
            visibleCables = List.of();
            return;
        }
        long now = System.nanoTime();
        double dt = lastFrame == 0L || mc.isPaused() ? 0.0 : Math.min(0.1, (now - lastFrame) / 1.0E9);
        lastFrame = now;
        settles = 0;
        CableRope.Solid solid = (x, y, z) -> {
            PROBE.set(x, y, z);
            return level.getBlockState(PROBE).isCollisionShapeFullBlock(level, PROBE);
        };
        Camera camera = event.getCamera();
        Vec3 cam = camera.getPosition();
        Frustum frustum = event.getFrustum();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Set<SpanKey> alive = new HashSet<>();
        List<Cable> cables = new ArrayList<>();
        List<LinkVisuals.Beam> beams = new ArrayList<>();
        List<CablePath> hoverable = new ArrayList<>();
        for (MainComputerBlockEntity computer : MainComputerBlockEntity.CLIENT_COMPUTERS) {
            if (computer.isRemoved() || computer.getLevel() != level) {
                continue;
            }
            BlockPos computerPos = computer.getBlockPos();
            for (Map.Entry<BlockPos, ModuleLink> entry : computer.getPhysicalLinks().entrySet()) {
                ModuleLink link = entry.getValue();
                BlockPos modulePos = entry.getKey();
                if (link.isCable()) {
                    List<BlockPos> nodes = new ArrayList<>();
                    nodes.add(modulePos);
                    nodes.addAll(link.mounts());
                    nodes.add(computerPos);
                    List<End> ends = ends(level, nodes, null);
                    for (int i = 0; i + 1 < nodes.size(); i++) {
                        alive.add(new SpanKey(modulePos, nodes.get(i), nodes.get(i + 1)));
                    }
                    if (!isVisible(ends, cam, frustum)) {
                        continue;
                    }
                    List<Vec3> curve = curve(modulePos, nodes, ends, dt, solid);
                    cables.add(new Cable(curve, link.color(), computerPos, modulePos));
                    hoverable.add(new CablePath(computerPos, modulePos, curve));
                } else {
                    Vec3 a = radioAnchor(level, modulePos, computerPos);
                    Vec3 b = radioAnchor(level, computerPos, modulePos);
                    if (isVisible(List.of(new End(a, null), new End(b, null)), cam, frustum)) {
                        double age = level.getGameTime() + partial - computer.getLinkActivityTime(modulePos);
                        beams.add(new LinkVisuals.Beam(a, b, link.isLegacy(), false, false, activityWeight(age)));
                    }
                }
            }
        }
        Cable preview = previewCable(mc, level, partial, dt, solid, alive);
        if (preview != null) {
            cables.add(preview);
        }
        LinkVisuals.Beam radioPreview = previewBeam(mc, level, partial);
        if (radioPreview != null) {
            beams.add(radioPreview);
        }
        ROPES.keySet().retainAll(alive);
        visibleCables = hoverable;
        CableCutter.updateHover(mc, hoverable, partial);
        if (cables.isEmpty() && beams.isEmpty()) {
            return;
        }
        PoseStack.Pose pose = event.getPoseStack().last();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        if (!cables.isEmpty()) {
            RenderType cableType = LinkVisuals.cableType();
            VertexConsumer consumer = buffers.getBuffer(cableType);
            CableCutter.Hover hover = CableCutter.hovered();
            for (Cable cable : cables) {
                int color = cable.color();
                if (hover != null && hover.module().equals(cable.module()) && hover.computer().equals(cable.computer())) {
                    color = LinkVisuals.mix(color, 0xFFFFFF, 0.45f);
                }
                LinkVisuals.cable(consumer, pose, cam, cable.points(), color, point -> lightAt(level, point));
            }
            buffers.endBatch(cableType);
        }
        if (!beams.isEmpty()) {
            double time = (level.getGameTime() + partial) / 20.0;
            VertexConsumer shell = buffers.getBuffer(LinkVisuals.shellType());
            for (LinkVisuals.Beam beam : beams) {
                LinkVisuals.shell(shell, pose, cam, null, beam, time);
            }
            buffers.endBatch(LinkVisuals.shellType());
            VertexConsumer consumer = buffers.getBuffer(LinkVisuals.radioType());
            for (LinkVisuals.Beam beam : beams) {
                LinkVisuals.radio(consumer, pose, cam, null, beam, time);
            }
            buffers.endBatch(LinkVisuals.radioType());
        }
    }

    private static List<Vec3> curve(BlockPos owner, List<BlockPos> nodes, List<End> ends, double dt, CableRope.Solid solid) {
        List<Vec3> curve = new ArrayList<>();
        for (int i = 0; i + 1 < ends.size(); i++) {
            BlockPos b = i + 1 < nodes.size() ? nodes.get(i + 1) : null;
            CableRope rope = rope(new SpanKey(owner, nodes.get(i), b), ends.get(i), ends.get(i + 1), solid);
            rope.advance(dt, solid);
            List<Vec3> points = rope.smoothPoints(SMOOTHING);
            curve.addAll(curve.isEmpty() ? points : points.subList(1, points.size()));
        }
        return curve;
    }

    private static CableRope rope(SpanKey key, End a, End b, CableRope.Solid solid) {
        CableRope rope = ROPES.get(key);
        if (rope == null) {
            rope = CableRope.create(a.point(), a.normal(), b.point(), b.normal());
            if (settles < MAX_SETTLES_PER_FRAME) {
                settles++;
                rope.settle(SETTLE_STEPS, solid);
            }
            ROPES.put(key, rope);
        } else {
            rope.update(a.point(), a.normal(), b.point(), b.normal());
        }
        return rope;
    }

    @Nullable
    private static Cable previewCable(Minecraft mc, ClientLevel level, float partial, double dt, CableRope.Solid solid, Set<SpanKey> alive) {
        Player player = mc.player;
        BlockPos start = CablePlacement.start();
        if (player == null || start == null) {
            previewTarget = null;
            return null;
        }
        List<BlockPos> nodes = new ArrayList<>();
        nodes.add(start);
        nodes.addAll(CablePlacement.route());
        BlockPos last = nodes.get(nodes.size() - 1);
        BlockPos target = CablePlacement.target(level);
        End tail;
        Vec3 measureEnd;
        SpanKey handKey = new SpanKey(start, last, null);
        if (target != null) {
            SpanKey targetKey = new SpanKey(start, last, target);
            if (!ROPES.containsKey(targetKey) && ROPES.containsKey(handKey)) {
                ROPES.put(targetKey, ROPES.remove(handKey));
            }
            nodes.add(target);
            tail = null;
            measureEnd = MainComputerBlockEntity.getWorldPos(level, target);
        } else {
            if (previewTarget != null && !ROPES.containsKey(handKey)) {
                CableRope moved = ROPES.remove(new SpanKey(start, last, previewTarget));
                if (moved != null) {
                    ROPES.put(handKey, moved);
                }
            }
            tail = new End(CablePlacement.handPoint(player, partial), null);
            measureEnd = tail.point();
        }
        previewTarget = target;
        List<End> ends = ends(level, nodes, tail);
        List<BlockPos> keys = new ArrayList<>(nodes);
        for (int i = 0; i + 1 < ends.size(); i++) {
            alive.add(new SpanKey(start, keys.get(i), i + 1 < keys.size() ? keys.get(i + 1) : null));
        }
        List<Vec3> curve = curve(start, keys, ends, dt, solid);
        boolean tooLong = CablePlacement.pathLength(level, measureEnd) > ModuleLink.MAX_CABLE_LENGTH;
        int color = tooLong ? LinkVisuals.INVALID_COLOR : CableItems.colorOf(player.getItemInHand(CablePlacement.hand()));
        return new Cable(curve, color, null, null);
    }

    @Nullable
    private static LinkVisuals.Beam previewBeam(Minecraft mc, ClientLevel level, float partial) {
        Player player = mc.player;
        BlockPos start = PortMarkers.dragStart();
        if (player == null || start == null) {
            return null;
        }
        PortMarkers.Marker target = PortMarkers.hovered();
        Vec3 a;
        Vec3 b;
        if (target != null && !target.pos().equals(start)) {
            a = radioAnchor(level, start, target.pos());
            b = radioAnchor(level, target.pos(), start);
        } else {
            Vec3 eye = player.getEyePosition(partial);
            Vec3 origin = radioAnchor(level, start, BlockPos.containing(eye));
            double reach = Math.max(1.5, origin.distanceTo(eye));
            a = origin;
            b = eye.add(player.getViewVector(partial).scale(reach));
        }
        boolean invalid = a.distanceTo(b) > ModuleLink.MAX_RADIO_LENGTH;
        return new LinkVisuals.Beam(a, b, false, true, invalid, 0.0f);
    }

    private static List<End> ends(ClientLevel level, List<BlockPos> nodes, @Nullable End tail) {
        List<End> ends = new ArrayList<>(nodes.size() + 1);
        int count = nodes.size() + (tail != null ? 1 : 0);
        for (int i = 0; i < nodes.size(); i++) {
            BlockPos node = nodes.get(i);
            Vec3 toward;
            if (i + 1 < nodes.size()) {
                toward = MainComputerBlockEntity.getWorldPos(level, nodes.get(i + 1));
            } else if (tail != null) {
                toward = tail.point();
            } else {
                toward = MainComputerBlockEntity.getWorldPos(level, nodes.get(Math.max(0, i - 1)));
            }
            ends.add(endOf(level, node, toward, i == 0 || i == count - 1));
        }
        if (tail != null) {
            ends.add(tail);
        }
        return ends;
    }

    private static End endOf(ClientLevel level, BlockPos pos, Vec3 toward, boolean terminal) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof CableMountBlock) {
            return new End(CableMountBlock.worldAnchor(level, pos), null);
        }
        Vec3 port = LinkPorts.localPort(state);
        Vec3 normal = LinkPorts.portNormal(state);
        if (port != null) {
            Vec3 local = Vec3.atLowerCornerOf(pos).add(port);
            Vec3 world = SableIntegrationHelper.projectOutOfSubLevel(level, local);
            Vec3 worldNormal = null;
            if (normal != null) {
                Vec3 tip = SableIntegrationHelper.projectOutOfSubLevel(level, local.add(normal));
                Vec3 dir = tip.subtract(world);
                worldNormal = dir.lengthSqr() < 1.0E-8 ? null : dir.normalize();
            }
            return new End(world, worldNormal);
        }
        AABB box = FULL_BLOCK;
        VoxelShape shape = state.getShape(level, pos);
        if (!shape.isEmpty()) {
            box = shape.bounds();
        }
        Vec3 center = SableIntegrationHelper.projectOutOfSubLevel(level,
            new Vec3(pos.getX() + (box.minX + box.maxX) / 2.0, pos.getY() + (box.minY + box.maxY) / 2.0, pos.getZ() + (box.minZ + box.maxZ) / 2.0));
        return new End(terminal ? LinkGeometry.exitPoint(center, box, toward) : center, null);
    }

    private static Vec3 radioAnchor(ClientLevel level, BlockPos pos, BlockPos other) {
        BlockState state = level.getBlockState(pos);
        Vec3 port = LinkPorts.localRadioPort(state);
        if (port != null) {
            return SableIntegrationHelper.projectOutOfSubLevel(level, Vec3.atLowerCornerOf(pos).add(port));
        }
        AABB box = FULL_BLOCK;
        VoxelShape shape = state.getShape(level, pos);
        if (!shape.isEmpty()) {
            box = shape.bounds();
        }
        Vec3 center = SableIntegrationHelper.projectOutOfSubLevel(level,
            new Vec3(pos.getX() + (box.minX + box.maxX) / 2.0, pos.getY() + (box.minY + box.maxY) / 2.0, pos.getZ() + (box.minZ + box.maxZ) / 2.0));
        return LinkGeometry.exitPoint(center, box, MainComputerBlockEntity.getWorldPos(level, other));
    }

    private static boolean isVisible(List<End> ends, Vec3 cam, Frustum frustum) {
        AABB box = null;
        for (End end : ends) {
            AABB single = new AABB(end.point(), end.point());
            box = box == null ? single : box.minmax(single);
        }
        if (box == null) {
            return false;
        }
        box = box.inflate(2.0);
        if (box.distanceToSqr(cam) > MAX_DISTANCE * MAX_DISTANCE) {
            return false;
        }
        return frustum.isVisible(box);
    }

    private static int lightAt(ClientLevel level, Vec3 point) {
        BlockPos pos = BlockPos.containing(point);
        int here = LevelRenderer.getLightColor(level, pos);
        int above = LevelRenderer.getLightColor(level, pos.above());
        return LightTexture.pack(Math.max(LightTexture.block(here), LightTexture.block(above)), Math.max(LightTexture.sky(here), LightTexture.sky(above)));
    }

    private static float activityWeight(double ageTicks) {
        if (ageTicks <= ACTIVE_HOLD_TICKS) {
            return ageTicks < -ACTIVE_FADE_TICKS ? 0.0f : 1.0f;
        }
        return (float) Math.max(0.0, 1.0 - (ageTicks - ACTIVE_HOLD_TICKS) / ACTIVE_FADE_TICKS);
    }
}
