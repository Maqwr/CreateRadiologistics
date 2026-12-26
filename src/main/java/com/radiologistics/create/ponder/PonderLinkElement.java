package com.radiologistics.create.ponder;

import com.mojang.blaze3d.vertex.PoseStack;
import com.radiologistics.create.block.CableMountBlock;
import com.radiologistics.create.gui.LinkVisuals;
import com.radiologistics.create.link.CableRope;
import com.radiologistics.create.link.LinkGeometry;
import com.radiologistics.create.link.LinkPorts;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.PonderSceneElement;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.level.PonderLevel;
import net.createmod.ponder.foundation.PonderScene;
import net.createmod.ponder.foundation.element.PonderElementBase;
import net.createmod.ponder.foundation.element.WorldSectionElementImpl;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;

final class PonderLinkElement extends PonderElementBase implements PonderSceneElement {
    private static final int GROW_TICKS = 14;
    private static final int SMOOTHING = 2;
    private static final double ACTIVE_HOLD_TICKS = 15.0;
    private static final double ACTIVE_FADE_TICKS = 20.0;

    record Anchor(BlockPos pos, @Nullable ElementLink<WorldSectionElement> section) {
    }

    private record End(Vec3 point, @Nullable Vec3 normal) {
    }

    private final List<Anchor> anchors;
    private final boolean radio;
    private final int color;
    private final List<WorldSectionElementImpl> sections = new ArrayList<>();
    private final List<CableRope> ropes = new ArrayList<>();
    private int age;
    private int activeAt = -1000;
    private long lastFrame;
    @Nullable
    private PonderScene scene;

    PonderLinkElement(List<Anchor> anchors, boolean radio, int color) {
        this.anchors = List.copyOf(anchors);
        this.radio = radio;
        this.color = color;
        setVisible(true);
    }

    void pulse() {
        activeAt = age;
    }

    @Override
    public void tick(PonderScene scene) {
        this.scene = scene;
        age++;
    }

    @Override
    public void whileSkipping(PonderScene scene) {
        this.scene = scene;
        age++;
        ropes.clear();
    }

    @Override
    public void reset(PonderScene scene) {
        age = 0;
        activeAt = -1000;
        ropes.clear();
    }

    @Override
    public void renderFirst(PonderLevel level, MultiBufferSource buffer, GuiGraphics graphics, float partialTicks) {
    }

    @Override
    public void renderLayer(PonderLevel level, MultiBufferSource buffer, RenderType type, GuiGraphics graphics, float partialTicks) {
    }

    @Override
    public void renderLast(PonderLevel level, MultiBufferSource buffer, GuiGraphics graphics, float partialTicks) {
        if (scene == null || anchors.size() < 2) {
            return;
        }
        resolveSections();
        float grow = Math.min(1.0f, (age + partialTicks) / GROW_TICKS);
        PoseStack.Pose pose = graphics.pose().last();
        if (radio) {
            Vec3 a = transform(0, radioPort(level, 0, 1), partialTicks);
            Vec3 b = transform(1, radioPort(level, 1, 0), partialTicks);
            b = a.lerp(b, grow);
            Matrix4f inverse = new Matrix4f(pose.pose()).invert();
            Vector3f toViewer = inverse.transformDirection(new Vector3f(0, 0, 1));
            Vec3 view = new Vec3(toViewer.x(), toViewer.y(), toViewer.z());
            double time = (age + partialTicks) / 20.0;
            float activity = activityWeight(age + partialTicks - activeAt);
            LinkVisuals.Beam beam = new LinkVisuals.Beam(a, b, false, grow < 1.0f, false, activity);
            LinkVisuals.shell(buffer.getBuffer(LinkVisuals.shellType()), pose, Vec3.ZERO, view, beam, time);
            LinkVisuals.radio(buffer.getBuffer(LinkVisuals.radioType()), pose, Vec3.ZERO, view, beam, time);
            return;
        }
        long now = System.nanoTime();
        double dt = lastFrame == 0L ? 0.0 : Math.min(0.1, (now - lastFrame) / 1.0E9);
        lastFrame = now;
        boolean local = shared();
        Matrix4f frame = local ? matrix(0, partialTicks) : null;
        CableRope.Solid solid = local ? (x, y, z) -> {
            BlockPos probe = new BlockPos(x, y, z);
            return level.getBlockState(probe).isCollisionShapeFullBlock(level, probe);
        } : (x, y, z) -> false;
        List<End> ends = new ArrayList<>();
        for (int i = 0; i < anchors.size(); i++) {
            ends.add(cableEnd(level, i, local, partialTicks));
        }
        if (ropes.size() != ends.size() - 1) {
            ropes.clear();
            for (int i = 0; i + 1 < ends.size(); i++) {
                CableRope rope = CableRope.create(ends.get(i).point(), ends.get(i).normal(), ends.get(i + 1).point(), ends.get(i + 1).normal());
                rope.settle(60, solid);
                ropes.add(rope);
            }
        }
        List<Vec3> curve = new ArrayList<>();
        for (int i = 0; i < ropes.size(); i++) {
            CableRope rope = ropes.get(i);
            rope.update(ends.get(i).point(), ends.get(i).normal(), ends.get(i + 1).point(), ends.get(i + 1).normal());
            rope.advance(dt, solid);
            List<Vec3> points = rope.smoothPoints(SMOOTHING);
            curve.addAll(curve.isEmpty() ? points : points.subList(1, points.size()));
        }
        curve = cut(curve, grow);
        if (frame != null) {
            List<Vec3> moved = new ArrayList<>(curve.size());
            for (Vec3 point : curve) {
                moved.add(apply(frame, point));
            }
            curve = moved;
        }
        LinkVisuals.cable(buffer.getBuffer(LinkVisuals.cableType()), pose, Vec3.ZERO, curve, color, point -> LightTexture.FULL_BRIGHT);
    }

    private boolean shared() {
        ElementLink<WorldSectionElement> first = anchors.get(0).section();
        for (Anchor anchor : anchors) {
            if (anchor.section() != first) {
                return false;
            }
        }
        return true;
    }

    private void resolveSections() {
        sections.clear();
        for (Anchor anchor : anchors) {
            WorldSectionElement element = anchor.section() == null ? scene.getBaseWorldSection() : scene.resolve(anchor.section());
            sections.add(element instanceof WorldSectionElementImpl impl ? impl : null);
        }
    }

    private Matrix4f matrix(int index, float partialTicks) {
        WorldSectionElementImpl section = sections.get(index);
        if (section == null) {
            return new Matrix4f();
        }
        PoseStack stack = new PoseStack();
        section.transformMS(stack, partialTicks);
        return new Matrix4f(stack.last().pose());
    }

    private static Vec3 apply(Matrix4f matrix, Vec3 point) {
        Vector4f v = matrix.transform(new Vector4f((float) point.x, (float) point.y, (float) point.z, 1.0f));
        return new Vec3(v.x(), v.y(), v.z());
    }

    private Vec3 transform(int index, Vec3 local, float partialTicks) {
        return apply(matrix(index, partialTicks), local);
    }

    private Vec3 transformDirection(int index, Vec3 local, float partialTicks) {
        Vector3f v = matrix(index, partialTicks).transformDirection(new Vector3f((float) local.x, (float) local.y, (float) local.z));
        return new Vec3(v.x(), v.y(), v.z());
    }

    private End cableEnd(PonderLevel level, int index, boolean local, float partialTicks) {
        BlockPos pos = anchors.get(index).pos();
        BlockState state = level.getBlockState(pos);
        Vec3 point;
        Vec3 normal = null;
        if (state.getBlock() instanceof CableMountBlock) {
            point = CableMountBlock.localAnchor(pos, state.getValue(CableMountBlock.FACING));
        } else {
            Vec3 port = LinkPorts.localPort(state);
            if (port != null) {
                point = Vec3.atLowerCornerOf(pos).add(port);
                normal = LinkPorts.portNormal(state);
            } else {
                int other = index == 0 ? 1 : index - 1;
                point = exit(level, pos, anchors.get(other).pos());
            }
        }
        if (local) {
            return new End(point, normal);
        }
        return new End(transform(index, point, partialTicks), normal == null ? null : transformDirection(index, normal, partialTicks).normalize());
    }

    private Vec3 radioPort(PonderLevel level, int index, int other) {
        BlockPos pos = anchors.get(index == 0 ? 0 : anchors.size() - 1).pos();
        BlockPos toward = anchors.get(other == 0 ? 0 : anchors.size() - 1).pos();
        Vec3 port = LinkPorts.localRadioPort(level.getBlockState(pos));
        if (port != null) {
            return Vec3.atLowerCornerOf(pos).add(port);
        }
        return exit(level, pos, toward);
    }

    private static Vec3 exit(PonderLevel level, BlockPos pos, BlockPos toward) {
        BlockState state = level.getBlockState(pos);
        AABB box = new AABB(0, 0, 0, 1, 1, 1);
        VoxelShape shape = state.getShape(level, pos);
        if (!shape.isEmpty()) {
            box = shape.bounds();
        }
        Vec3 center = new Vec3(pos.getX() + (box.minX + box.maxX) / 2.0, pos.getY() + (box.minY + box.maxY) / 2.0, pos.getZ() + (box.minZ + box.maxZ) / 2.0);
        return LinkGeometry.exitPoint(center, box, Vec3.atCenterOf(toward));
    }

    private static List<Vec3> cut(List<Vec3> curve, float fraction) {
        if (fraction >= 1.0f || curve.size() < 2) {
            return curve;
        }
        double total = 0.0;
        for (int i = 1; i < curve.size(); i++) {
            total += curve.get(i).distanceTo(curve.get(i - 1));
        }
        double keep = total * fraction;
        List<Vec3> result = new ArrayList<>();
        result.add(curve.get(0));
        double walked = 0.0;
        for (int i = 1; i < curve.size(); i++) {
            double step = curve.get(i).distanceTo(curve.get(i - 1));
            if (walked + step >= keep) {
                double t = step < 1.0E-9 ? 0.0 : (keep - walked) / step;
                result.add(curve.get(i - 1).lerp(curve.get(i), t));
                return result;
            }
            walked += step;
            result.add(curve.get(i));
        }
        return result;
    }

    private static float activityWeight(double ageTicks) {
        if (ageTicks <= ACTIVE_HOLD_TICKS) {
            return ageTicks < 0 ? 0.0f : 1.0f;
        }
        return (float) Math.max(0.0, 1.0 - (ageTicks - ACTIVE_HOLD_TICKS) / ACTIVE_FADE_TICKS);
    }
}
