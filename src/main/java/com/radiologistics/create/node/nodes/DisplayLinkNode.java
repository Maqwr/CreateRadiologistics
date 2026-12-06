package com.radiologistics.create.node.nodes;

import com.radiologistics.create.node.AlgoNode;
import com.radiologistics.create.node.EvaluationContext;
import net.minecraft.nbt.CompoundTag;
import java.util.*;

public class DisplayLinkNode extends AlgoNode {
    private int linkIndex = 0;
    private String lastText = "";

    public DisplayLinkNode(String id, double x, double y) {
        super(id, x, y);
    }

    @Override
    public String getType() { return "display_link"; }

    @Override
    public List<String> getInputPorts() { return Collections.emptyList(); }

    @Override
    public List<String> getOutputPorts() { return List.of("value"); }

    public int getLinkIndex() {
        return linkIndex;
    }

    public void setLinkIndex(int linkIndex) {
        this.linkIndex = Math.max(0, linkIndex);
    }

    public String getLastText() {
        return lastText;
    }

    public void setLastText(String lastText) {
        this.lastText = lastText != null ? lastText : "";
    }

    @Override
    public CompoundTag saveProperties() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("linkIndex", linkIndex);
        tag.putString("lastText", lastText != null ? lastText : "");
        return tag;
    }

    @Override
    public void loadProperties(CompoundTag tag) {
        if (tag.contains("linkIndex")) {
            linkIndex = tag.getInt("linkIndex");
        }
        if (tag.contains("lastText")) {
            lastText = tag.getString("lastText");
        }
    }

    @Override
    public Object evaluate(String outputPort, Map<String, Object> inputValues, EvaluationContext context) {
        if (context != null && context.getComputer() != null) {
            String text = context.getComputer().getDisplayLinkText(linkIndex);
            if (text != null) {
                this.lastText = text;
                return text;
            }
        }
        return this.lastText != null ? this.lastText : "";
    }
}
