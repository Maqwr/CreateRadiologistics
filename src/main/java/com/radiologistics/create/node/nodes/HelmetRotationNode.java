package com.radiologistics.create.node.nodes;

import com.radiologistics.create.node.AlgoNode;
import com.radiologistics.create.node.AngleMath;
import com.radiologistics.create.node.EvaluationContext;
import com.radiologistics.create.item.PilotHelmetItem;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import java.util.*;

public class HelmetRotationNode extends AlgoNode {
    public HelmetRotationNode(String id, double x, double y) {
        super(id, x, y);
    }

    @Override
    public String getType() { return "helmet_rotation"; }

    @Override
    public List<String> getInputPorts() { return Collections.emptyList(); }

    @Override
    public List<String> getOutputPorts() { return List.of("pitch", "yaw"); }

    @Override
    public CompoundTag saveProperties() { return new CompoundTag(); }

    @Override
    public void loadProperties(CompoundTag tag) {}

    @Override
    public Object evaluate(String outputPort, Map<String, Object> inputValues, EvaluationContext context) {
        if (context != null && context.getComputer() != null && outputPort != null) {
            BlockPos computerPos = context.getComputer().getBlockPos();
            Player player = getLinkedWearer(context.getLevel(), computerPos);
            if (player != null) {
                if (outputPort.equals("pitch")) return AngleMath.number(AngleMath.fromMinecraftPitch(player.getXRot()));
                if (outputPort.equals("yaw")) return AngleMath.number(AngleMath.fromMinecraftYaw(player.getYRot()));
            }
        }
        return 0L;
    }

    private Player getLinkedWearer(net.minecraft.world.level.Level level, BlockPos computerPos) {
        if (level == null || computerPos == null) return null;
        if (level.isClientSide()) {
            Player lp = com.radiologistics.create.item.ClientHelper.getLocalPlayer();
            if (lp != null && isPlayerLinked(lp, computerPos)) {
                return lp;
            }
            return null;
        }
        net.minecraft.server.MinecraftServer server = level.getServer();
        if (server != null) {
            for (net.minecraft.server.level.ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (isPlayerLinked(p, computerPos)) {
                    return p;
                }
            }
        }
        return null;
    }

    private boolean isPlayerLinked(Player p, BlockPos computerPos) {
        if (p == null || computerPos == null) return false;
        ItemStack head = p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD);
        return isLinked(head, computerPos);
    }

    private boolean isLinked(net.minecraft.world.item.ItemStack head, BlockPos computerPos) {
        if (head == null || head.isEmpty() || !(head.getItem() instanceof PilotHelmetItem)) return false;
        net.minecraft.world.item.component.CustomData customData = head.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        if (customData != null) {
            CompoundTag tag = customData.copyTag();
            if (tag.contains("LinkedComputer")) {
                return BlockPos.of(tag.getLong("LinkedComputer")).equals(computerPos);
            }
        }
        return false;
    }
}
