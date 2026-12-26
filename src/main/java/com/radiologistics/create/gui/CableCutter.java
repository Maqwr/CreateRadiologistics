package com.radiologistics.create.gui;

import com.radiologistics.create.Radiologistics;
import com.radiologistics.create.link.CableRope;
import com.radiologistics.create.link.LinkGeometry;
import com.radiologistics.create.link.LinkRequests;
import com.radiologistics.create.network.CableCutPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

@EventBusSubscriber(modid = Radiologistics.MODID, value = Dist.CLIENT)
public final class CableCutter {
    public record Hover(BlockPos computer, BlockPos module) {
    }

    private static final double PICK_RADIUS = CableRope.RADIUS + 0.09;
    @Nullable
    private static Hover hovered;

    private CableCutter() {
    }

    @Nullable
    public static Hover hovered() {
        return hovered;
    }

    public static boolean isActive(Player player) {
        return LinkRequests.isCableCutter(player.getMainHandItem());
    }

    public static void updateHover(Minecraft mc, List<ModuleLinkRenderer.CablePath> cables, float partial) {
        Player player = mc.player;
        if (player == null || !isActive(player) || cables.isEmpty()) {
            hovered = null;
            return;
        }
        Vec3 eye = player.getEyePosition(partial);
        Vec3 dir = player.getViewVector(partial);
        double reach = player.blockInteractionRange();
        HitResult hit = mc.hitResult;
        if (hit != null && hit.getType() == HitResult.Type.BLOCK) {
            reach = Math.min(reach, hit.getLocation().distanceTo(eye) + 0.05);
        }
        Hover best = null;
        double bestT = reach;
        for (ModuleLinkRenderer.CablePath cable : cables) {
            List<Vec3> points = cable.points();
            for (int i = 0; i + 1 < points.size(); i++) {
                double[] result = LinkGeometry.rayToSegment(eye, dir, points.get(i), points.get(i + 1));
                if (result[1] <= PICK_RADIUS && result[0] >= 0.0 && result[0] < bestT) {
                    bestT = result[0];
                    best = new Hover(cable.computer(), cable.module());
                }
            }
        }
        hovered = best;
    }

    @SubscribeEvent
    public static void onInteract(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem() || event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        Hover target = hovered;
        if (player == null || target == null || !isActive(player)) {
            return;
        }
        event.setCanceled(true);
        event.setSwingHand(true);
        PacketDistributor.sendToServer(new CableCutPacket(target.computer(), target.module()));
        hovered = null;
    }
}
