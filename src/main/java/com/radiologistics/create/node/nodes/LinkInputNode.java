package com.radiologistics.create.node.nodes;

import com.radiologistics.create.node.AlgoNode;
import com.radiologistics.create.node.EvaluationContext;
import com.radiologistics.create.block.VirtualLinkable;
import net.minecraft.nbt.CompoundTag;

import java.util.*;

public class LinkInputNode extends AlgoNode {
    private String freq1 = "minecraft:dirt";
    private String freq2 = "minecraft:dirt";
    private int freqColor1 = -1;
    private int freqColor2 = -1;
    private int receivedStrength = 0;

    public LinkInputNode(String id, double x, double y) {
        super(id, x, y);
    }

    public String getFreq1() {
        return freq1;
    }

    public void setFreq1(String freq1) {
        this.freq1 = freq1;
    }

    public String getFreq2() {
        return freq2;
    }

    public void setFreq2(String freq2) {
        this.freq2 = freq2;
    }

    public int getFreqColor1() {
        return freqColor1;
    }

    public void setFreqColor1(int freqColor1) {
        this.freqColor1 = freqColor1;
    }

    public int getFreqColor2() {
        return freqColor2;
    }

    public void setFreqColor2(int freqColor2) {
        this.freqColor2 = freqColor2;
    }

    public int getReceivedStrength() {
        return receivedStrength;
    }

    public void setReceivedStrength(int receivedStrength) {
        this.receivedStrength = receivedStrength;
    }

    @Override
    public String getType() {
        return "link_input";
    }

    @Override
    public List<String> getInputPorts() {
        return Collections.emptyList();
    }

    @Override
    public List<String> getOutputPorts() {
        return List.of("value");
    }

    @Override
    public CompoundTag saveProperties() {
        CompoundTag tag = new CompoundTag();
        tag.putString("freq1", freq1);
        tag.putString("freq2", freq2);
        if (freqColor1 != -1) tag.putInt("freqColor1", freqColor1);
        if (freqColor2 != -1) tag.putInt("freqColor2", freqColor2);
        tag.putInt("receivedStrength", receivedStrength);
        return tag;
    }

    @Override
    public void loadProperties(CompoundTag tag) {
        freq1 = tag.contains("freq1") ? tag.getString("freq1") : "minecraft:dirt";
        freq2 = tag.contains("freq2") ? tag.getString("freq2") : "minecraft:dirt";
        freqColor1 = tag.contains("freqColor1") ? tag.getInt("freqColor1") : -1;
        freqColor2 = tag.contains("freqColor2") ? tag.getInt("freqColor2") : -1;
        if (tag.contains("receivedStrength")) {
            receivedStrength = tag.getInt("receivedStrength");
        }
    }

    @Override
    public Object evaluate(String outputPort, Map<String, Object> inputValues, EvaluationContext context) {
        if (context != null && context.getLevel() != null && !context.getLevel().isClientSide() && context.getComputer() != null) {
            VirtualLinkable linkable = context.getComputer().getVirtualLinkable(id);
            if (linkable != null) {
                this.receivedStrength = linkable.getReceivedStrength();
                return (double) this.receivedStrength;
            }
        }
        return (double) this.receivedStrength;
    }
}
