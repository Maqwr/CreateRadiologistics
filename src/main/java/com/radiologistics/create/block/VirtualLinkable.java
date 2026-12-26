package com.radiologistics.create.block;

import com.radiologistics.create.node.AlgoNode;
import com.radiologistics.create.node.nodes.LinkInputNode;
import com.simibubi.create.content.redstone.link.IRedstoneLinkable;
import com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency;
import net.createmod.catnip.data.Couple;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class VirtualLinkable implements IRedstoneLinkable {
    private final MainComputerBlockEntity computer;
    private final String nodeId;
    private final Couple<Frequency> networkKey;
    private final boolean isListening;
    private int receivedStrength = 0;
    private int transmittedStrength = 0;

    public VirtualLinkable(MainComputerBlockEntity computer, String nodeId, String freq1, String freq2, boolean isListening) {
        this(computer, nodeId, freq1, -1, freq2, -1, isListening);
    }

    public VirtualLinkable(MainComputerBlockEntity computer, String nodeId, String freq1, int freqColor1, String freq2, int freqColor2, boolean isListening) {
        this.computer = computer;
        this.nodeId = nodeId;
        this.isListening = isListening;

        String loc1 = (freq1 == null || freq1.isEmpty()) ? "minecraft:air" : (freq1.contains(":") ? freq1 : "minecraft:" + freq1);
        String loc2 = (freq2 == null || freq2.isEmpty()) ? "minecraft:air" : (freq2.contains(":") ? freq2 : "minecraft:" + freq2);
        Item item1 = BuiltInRegistries.ITEM.get(ResourceLocation.parse(loc1));
        Item item2 = BuiltInRegistries.ITEM.get(ResourceLocation.parse(loc2));
        ItemStack stack1 = (item1 != null && item1 != net.minecraft.world.item.Items.AIR) ? new ItemStack(item1) : ItemStack.EMPTY;
        ItemStack stack2 = (item2 != null && item2 != net.minecraft.world.item.Items.AIR) ? new ItemStack(item2) : ItemStack.EMPTY;
        if (!stack1.isEmpty() && freqColor1 != -1) {
            stack1.set(net.minecraft.core.component.DataComponents.DYED_COLOR, new net.minecraft.world.item.component.DyedItemColor(freqColor1, true));
        }
        if (!stack2.isEmpty() && freqColor2 != -1) {
            stack2.set(net.minecraft.core.component.DataComponents.DYED_COLOR, new net.minecraft.world.item.component.DyedItemColor(freqColor2, true));
        }
        this.networkKey = Couple.create(Frequency.of(stack1), Frequency.of(stack2));
    }

    public void updatePowerFromNetwork() {
        if (!isListening || computer == null || computer.getLevel() == null || computer.getLevel().isClientSide()) return;
        net.minecraft.world.level.Level level = computer.getLevel();
        java.util.Set<IRedstoneLinkable> network = com.simibubi.create.Create.REDSTONE_LINK_NETWORK_HANDLER.getNetworkOf(level, this);
        int maxPower = 0;
        if (network != null) {
            for (IRedstoneLinkable other : network) {
                if (other != null && other != this && !other.isListening() && other.isAlive()) {
                    if (com.simibubi.create.Create.REDSTONE_LINK_NETWORK_HANDLER.withinRange(other, this)) {
                        maxPower = Math.max(maxPower, other.getTransmittedStrength());
                    }
                }
            }
        }
        this.receivedStrength = maxPower;
        AlgoNode node = computer.getGraph().getNodes().get(nodeId);
        if (node instanceof LinkInputNode lin) {
            lin.setReceivedStrength(maxPower);
        }
    }

    public MainComputerBlockEntity getComputer() {
        return computer;
    }

    public String getNodeId() {
        return nodeId;
    }

    public int getReceivedStrength() {
        return receivedStrength;
    }

    public void setTransmittedStrength(int strength) {
        this.transmittedStrength = strength;
    }

    @Override
    public BlockPos getLocation() {
        return computer.getBlockPos();
    }

    @Override
    public boolean isAlive() {
        return !computer.isRemoved();
    }

    @Override
    public void setReceivedStrength(int strength) {
        if (this.receivedStrength == strength) return;
        this.receivedStrength = strength;
        if (isListening && computer != null) {
            AlgoNode node = computer.getGraph().getNodes().get(nodeId);
            if (node instanceof LinkInputNode lin) {
                lin.setReceivedStrength(strength);
            }
            computer.evaluateGraph();
        }
    }

    @Override
    public int getTransmittedStrength() {
        return transmittedStrength;
    }

    @Override
    public Couple<Frequency> getNetworkKey() {
        return networkKey;
    }

    @Override
    public boolean isListening() {
        return isListening;
    }

    public net.minecraft.world.level.Level getLevel() {
        return computer.getLevel();
    }
}
