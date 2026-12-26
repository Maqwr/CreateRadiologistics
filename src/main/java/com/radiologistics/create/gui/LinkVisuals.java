package com.radiologistics.create.gui;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.radiologistics.create.Radiologistics;
import com.radiologistics.create.link.CableRope;
import com.radiologistics.create.link.LinkGeometry;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class LinkVisuals {
    public static final ResourceLocation CABLE_TEXTURE = ResourceLocation.fromNamespaceAndPath(Radiologistics.MODID, "textures/entity/signal_cable.png");
    public static final int INVALID_COLOR = 0xE04848;
    private static final int SIDES = 4;
    private static final double IDLE_PULSE_SPEED = 3.0;
    private static final double IDLE_PULSE_SPACING = 4.0;
    private static final double ACTIVE_PULSE_SPEED = 7.0;
    private static final double ACTIVE_PULSE_SPACING = 1.5;
    private static final double BEAM_STEP = 0.5;
    private static final double LINE_HALF_WIDTH = 0.012;
    private static final double PULSE_HALF_WIDTH = 0.018;
    private static final double PULSE_LENGTH = 0.6;
    private static final int LINE_COLOR = 0x4FB2FF;
    private static final int PULSE_COLOR = 0xE4F7FF;
    private static final int SHELL_BLUE = 0x3C8CFF;
    private static final int SHELL_CYAN = 0x8CF0FF;
    private static final int SHELL_VIOLET = 0xB48CFF;
    private static final double SHELL_HALF_WIDTH = 0.05;
    private static final double SHELL_STEP = 0.25;
    private static final double SHIMMER_SCALE = 1.6;
    private static final double SHIMMER_SPEED = 2.4;
    private static RenderType radioType;
    private static RenderType shellType;

    public interface Light {
        int at(Vec3 point);
    }

    public record Beam(Vec3 a, Vec3 b, boolean legacy, boolean preview, boolean invalid, float activity) {
    }

    private LinkVisuals() {
    }

    public static RenderType cableType() {
        return RenderType.entityCutoutNoCull(CABLE_TEXTURE);
    }

    public static RenderType radioType() {
        if (radioType == null) {
            radioType = RenderType.create("radiologistics_radio", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536, false, false,
                RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.POSITION_COLOR_SHADER)
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
                    .createCompositeState(false));
        }
        return radioType;
    }

    public static RenderType shellType() {
        if (shellType == null) {
            shellType = RenderType.create("radiologistics_radio_shell", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536, false, true,
                RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.POSITION_COLOR_SHADER)
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
                    .createCompositeState(false));
        }
        return shellType;
    }

    public static void cable(VertexConsumer consumer, PoseStack.Pose pose, Vec3 origin, List<Vec3> curve, int color, Light light) {
        int n = curve.size();
        if (n < 2) {
            return;
        }
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;
        Vec3[] tangents = new Vec3[n];
        for (int i = 0; i < n; i++) {
            Vec3 t = curve.get(Math.min(n - 1, i + 1)).subtract(curve.get(Math.max(0, i - 1)));
            tangents[i] = t.lengthSqr() < 1.0E-12 ? (i > 0 ? tangents[i - 1] : new Vec3(0, 1, 0)) : t.normalize();
        }
        Vec3 normal = perpendicular(tangents[0]);
        double corner = CableRope.RADIUS * Math.sqrt(2.0);
        Vec3[][] ring = new Vec3[n][SIDES];
        Vec3[][] normals = new Vec3[n][SIDES];
        float[] lengths = new float[n];
        int[] lights = new int[n];
        for (int i = 0; i < n; i++) {
            if (i > 0) {
                Vec3 projected = normal.subtract(tangents[i].scale(normal.dot(tangents[i])));
                normal = projected.lengthSqr() < 1.0E-10 ? perpendicular(tangents[i]) : projected.normalize();
            }
            Vec3 binormal = tangents[i].cross(normal);
            Vec3 center = curve.get(i).subtract(origin);
            for (int k = 0; k < SIDES; k++) {
                double angle = Math.PI * 2.0 * (k + 0.5) / SIDES;
                double face = Math.PI * 2.0 * (k + 1) / SIDES;
                ring[i][k] = center.add(normal.scale(Math.cos(angle) * corner)).add(binormal.scale(Math.sin(angle) * corner));
                normals[i][k] = normal.scale(Math.cos(face)).add(binormal.scale(Math.sin(face)));
            }
            lengths[i] = i == 0 ? 0.0f : lengths[i - 1] + (float) curve.get(i).distanceTo(curve.get(i - 1));
            lights[i] = light.at(curve.get(i));
        }
        for (int i = 0; i + 1 < n; i++) {
            for (int k = 0; k < SIDES; k++) {
                int k2 = (k + 1) % SIDES;
                float u0 = (float) k / SIDES;
                float u1 = (float) (k + 1) / SIDES;
                cableVertex(consumer, pose, ring[i][k], u0, lengths[i], r, g, b, lights[i], normals[i][k]);
                cableVertex(consumer, pose, ring[i][k2], u1, lengths[i], r, g, b, lights[i], normals[i][k]);
                cableVertex(consumer, pose, ring[i + 1][k2], u1, lengths[i + 1], r, g, b, lights[i + 1], normals[i + 1][k]);
                cableVertex(consumer, pose, ring[i + 1][k], u0, lengths[i + 1], r, g, b, lights[i + 1], normals[i + 1][k]);
            }
        }
        cap(consumer, pose, ring[0], tangents[0].scale(-1), r, g, b, lights[0]);
        cap(consumer, pose, ring[n - 1], tangents[n - 1], r, g, b, lights[n - 1]);
    }

    public static void radio(VertexConsumer consumer, PoseStack.Pose pose, Vec3 origin, @Nullable Vec3 view, Beam beam, double time) {
        Vec3 a = beam.a().subtract(origin);
        Vec3 b = beam.b().subtract(origin);
        double length = a.distanceTo(b);
        if (length < 1.0E-4) {
            return;
        }
        float strength = beam.legacy() ? 0.6f : 0.95f;
        line(consumer, pose, view, a, b, LINE_HALF_WIDTH, beam.invalid() ? INVALID_COLOR : LINE_COLOR, strength);
        if (!beam.preview()) {
            Vec3 dir = b.subtract(a).scale(1.0 / length);
            float active = beam.activity();
            if (active < 1.0f) {
                pulses(consumer, pose, view, a, dir, length, LinkGeometry.pulseOffset(time, IDLE_PULSE_SPEED, IDLE_PULSE_SPACING), IDLE_PULSE_SPACING, (1.0f - active) * strength);
            }
            if (active > 0.0f) {
                pulses(consumer, pose, view, a, dir, length, LinkGeometry.pulseOffset(time, ACTIVE_PULSE_SPEED, ACTIVE_PULSE_SPACING), ACTIVE_PULSE_SPACING, active * strength);
            }
        }
    }

    public static void shell(VertexConsumer consumer, PoseStack.Pose pose, Vec3 origin, @Nullable Vec3 view, Beam beam, double time) {
        Vec3 a = beam.a().subtract(origin);
        Vec3 b = beam.b().subtract(origin);
        double length = a.distanceTo(b);
        if (length < 1.0E-4) {
            return;
        }
        float strength = beam.legacy() ? 0.6f : 1.0f;
        Vec3 dir = b.subtract(a).scale(1.0 / length);
        int steps = Math.max(1, (int) Math.ceil(length / SHELL_STEP));
        Vec3 prev = null;
        Vec3 prevSide = null;
        int prevColor = 0;
        float prevAlpha = 0.0f;
        for (int i = 0; i <= steps; i++) {
            double s = length * i / steps;
            Vec3 p = a.add(dir.scale(s));
            Vec3 side = facingSide(dir, view != null ? view : p, SHELL_HALF_WIDTH);
            if (side == null) {
                prev = null;
                continue;
            }
            double wave = 0.5 + 0.5 * Math.sin(s * SHIMMER_SCALE - time * SHIMMER_SPEED);
            double drift = 0.5 + 0.5 * Math.sin(s * SHIMMER_SCALE * 0.43 + time * 1.3 + 1.7);
            int color = beam.invalid() ? INVALID_COLOR : mix(mix(SHELL_BLUE, SHELL_CYAN, (float) wave), SHELL_VIOLET, (float) (drift * 0.55));
            float alpha = (float) (0.16 + 0.16 * wave) * strength;
            if (prev != null) {
                shellVertex(consumer, pose, prev.subtract(prevSide), prevColor, prevAlpha);
                shellVertex(consumer, pose, prev.add(prevSide), prevColor, prevAlpha);
                shellVertex(consumer, pose, p.add(side), color, alpha);
                shellVertex(consumer, pose, p.subtract(side), color, alpha);
            }
            prev = p;
            prevSide = side;
            prevColor = color;
            prevAlpha = alpha;
        }
    }

    public static void ring(VertexConsumer consumer, PoseStack.Pose pose, Vec3 center, double radius, double halfWidth, int color, float alpha, @Nullable Vec3 view) {
        if (radius < 1.0E-3 || alpha <= 0.0f) {
            return;
        }
        int segments = Math.max(16, (int) Math.ceil(radius * 12));
        Vec3 prev = null;
        Vec3 prevSide = null;
        for (int i = 0; i <= segments; i++) {
            double angle = Math.PI * 2.0 * i / segments;
            Vec3 p = center.add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
            Vec3 tangent = new Vec3(-Math.sin(angle), 0, Math.cos(angle));
            Vec3 side = facingSide(tangent, view != null ? view : p, halfWidth);
            if (side == null) {
                side = new Vec3(Math.cos(angle), 0, Math.sin(angle)).scale(halfWidth);
            }
            if (prev != null) {
                shellVertex(consumer, pose, prev.subtract(prevSide), color, alpha);
                shellVertex(consumer, pose, prev.add(prevSide), color, alpha);
                shellVertex(consumer, pose, p.add(side), color, alpha);
                shellVertex(consumer, pose, p.subtract(side), color, alpha);
            }
            prev = p;
            prevSide = side;
        }
    }

    public static int mix(int a, int b, float t) {
        int r = Math.round(((a >> 16) & 0xFF) * (1 - t) + ((b >> 16) & 0xFF) * t);
        int g = Math.round(((a >> 8) & 0xFF) * (1 - t) + ((b >> 8) & 0xFF) * t);
        int bl = Math.round((a & 0xFF) * (1 - t) + (b & 0xFF) * t);
        return (r << 16) | (g << 8) | bl;
    }

    private static Vec3 perpendicular(Vec3 tangent) {
        Vec3 axis = Math.abs(tangent.y) < 0.9 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
        Vec3 side = axis.subtract(tangent.scale(axis.dot(tangent)));
        return side.normalize();
    }

    private static void cap(VertexConsumer consumer, PoseStack.Pose pose, Vec3[] ring, Vec3 normal, int r, int g, int b, int light) {
        int cr = r * 150 / 255;
        int cg = g * 150 / 255;
        int cb = b * 150 / 255;
        for (int k = 1; k + 1 < SIDES; k += 2) {
            int k2 = Math.min(SIDES - 1, k + 2);
            cableVertex(consumer, pose, ring[0], 0.0f, 0.0f, cr, cg, cb, light, normal);
            cableVertex(consumer, pose, ring[k], 0.1f, 0.0f, cr, cg, cb, light, normal);
            cableVertex(consumer, pose, ring[k + 1], 0.1f, 0.1f, cr, cg, cb, light, normal);
            cableVertex(consumer, pose, ring[k2], 0.0f, 0.1f, cr, cg, cb, light, normal);
        }
    }

    private static void cableVertex(VertexConsumer consumer, PoseStack.Pose pose, Vec3 p, float u, float v, int r, int g, int b, int light, Vec3 normal) {
        consumer.addVertex(pose, (float) p.x, (float) p.y, (float) p.z)
            .setColor(r, g, b, 255)
            .setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(light)
            .setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
    }

    private static void shellVertex(VertexConsumer consumer, PoseStack.Pose pose, Vec3 p, int color, float alpha) {
        consumer.addVertex(pose, (float) p.x, (float) p.y, (float) p.z)
            .setColor((color >> 16) & 0xFF, (color >> 8) & 0xFF, color & 0xFF, Math.max(0, Math.min(255, Math.round(alpha * 255.0f))));
    }

    private static void pulses(VertexConsumer consumer, PoseStack.Pose pose, @Nullable Vec3 view, Vec3 a, Vec3 dir, double length, double offset, double spacing, float weight) {
        for (double s = offset; s < length; s += spacing) {
            float fade = (float) Math.min(1.0, Math.min(s, length - s) / 0.6) * weight;
            Vec3 head = a.add(dir.scale(s));
            Vec3 tail = a.add(dir.scale(Math.max(0.0, s - PULSE_LENGTH)));
            line(consumer, pose, view, tail, head, PULSE_HALF_WIDTH, PULSE_COLOR, fade);
        }
    }

    @Nullable
    private static Vec3 facingSide(Vec3 dir, Vec3 eye, double halfWidth) {
        Vec3 side = dir.cross(eye);
        if (side.lengthSqr() < 1.0E-10) {
            return null;
        }
        return side.normalize().scale(halfWidth);
    }

    private static void line(VertexConsumer consumer, PoseStack.Pose pose, @Nullable Vec3 view, Vec3 a, Vec3 b, double halfWidth, int color, float alpha) {
        double length = a.distanceTo(b);
        if (length < 1.0E-6 || alpha <= 0.0f) {
            return;
        }
        Vec3 dir = b.subtract(a).scale(1.0 / length);
        int steps = Math.max(1, (int) Math.ceil(length / BEAM_STEP));
        Vec3 prev = null;
        Vec3 prevSide = null;
        for (int i = 0; i <= steps; i++) {
            Vec3 p = a.lerp(b, (double) i / steps);
            Vec3 side = facingSide(dir, view != null ? view : p, halfWidth);
            if (side == null) {
                prev = null;
                continue;
            }
            if (prev != null) {
                shellVertex(consumer, pose, prev.subtract(prevSide), color, alpha);
                shellVertex(consumer, pose, prev.add(prevSide), color, alpha);
                shellVertex(consumer, pose, p.add(side), color, alpha);
                shellVertex(consumer, pose, p.subtract(side), color, alpha);
            }
            prev = p;
            prevSide = side;
        }
    }
}
