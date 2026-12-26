package com.radiologistics.create.ponder;

import com.mojang.blaze3d.vertex.PoseStack;
import com.radiologistics.create.gui.LinkVisuals;
import net.createmod.ponder.api.element.PonderSceneElement;
import net.createmod.ponder.api.level.PonderLevel;
import net.createmod.ponder.foundation.PonderScene;
import net.createmod.ponder.foundation.element.PonderElementBase;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

final class PonderWaveElement extends PonderElementBase implements PonderSceneElement {
    private static final int PERIOD = 14;
    private static final float SPEED = 0.16f;
    private final Vec3 center;
    private final int color;
    private final float reach;
    private final List<Integer> rings = new ArrayList<>();
    private boolean active;
    private int age;

    PonderWaveElement(Vec3 center, int color, float reach) {
        this.center = center;
        this.color = color;
        this.reach = reach;
        setVisible(true);
    }

    void setActive(boolean active) {
        this.active = active;
    }

    @Override
    public void tick(PonderScene scene) {
        if (active && age % PERIOD == 0) {
            rings.add(0);
        }
        age++;
        for (int i = 0; i < rings.size(); i++) {
            rings.set(i, rings.get(i) + 1);
        }
        rings.removeIf(ring -> ring * SPEED > reach);
    }

    @Override
    public void whileSkipping(PonderScene scene) {
        tick(scene);
    }

    @Override
    public void reset(PonderScene scene) {
        rings.clear();
        active = false;
        age = 0;
    }

    @Override
    public void renderFirst(PonderLevel level, MultiBufferSource buffer, GuiGraphics graphics, float partialTicks) {
    }

    @Override
    public void renderLayer(PonderLevel level, MultiBufferSource buffer, RenderType type, GuiGraphics graphics, float partialTicks) {
    }

    @Override
    public void renderLast(PonderLevel level, MultiBufferSource buffer, GuiGraphics graphics, float partialTicks) {
        if (rings.isEmpty()) {
            return;
        }
        PoseStack.Pose pose = graphics.pose().last();
        Vector3f toViewer = new Matrix4f(pose.pose()).invert().transformDirection(new Vector3f(0, 0, 1));
        Vec3 view = new Vec3(toViewer.x(), toViewer.y(), toViewer.z());
        for (int ring : rings) {
            float radius = (ring + partialTicks) * SPEED;
            float fade = Math.max(0.0f, 1.0f - radius / reach);
            fade = fade * Math.min(1.0f, radius * 2.0f);
            LinkVisuals.ring(buffer.getBuffer(LinkVisuals.shellType()), pose, center, radius, 0.09, color, 0.28f * fade, view);
            LinkVisuals.ring(buffer.getBuffer(LinkVisuals.radioType()), pose, center, radius, 0.018, LinkVisuals.mix(color, 0xFFFFFF, 0.55f), 0.9f * fade, view);
        }
    }
}
