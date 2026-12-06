package com.radiologistics.create.node.nodes;

import com.radiologistics.create.node.AlgoNode;
import net.minecraft.nbt.CompoundTag;

import java.util.*;

public class EqualNode extends AlgoNode {
    public EqualNode(String id, double x, double y) {
        super(id, x, y);
    }

    @Override
    public String getType() { return "equal"; }

    @Override
    public List<String> getInputPorts() { return List.of("a", "b"); }

    @Override
    public List<String> getOutputPorts() { return List.of("result"); }

    @Override
    public CompoundTag saveProperties() {
        return new CompoundTag();
    }

    @Override
    public void loadProperties(CompoundTag tag) {}

    @Override
    public Object evaluate(String outputPort, Map<String, Object> inputValues, com.radiologistics.create.node.EvaluationContext context) {
        Object a = inputValues.get("a");
        if (a == null) a = inputValues.get("in1");
        if (a == null) a = inputValues.get("val1");

        Object b = inputValues.get("b");
        if (b == null) b = inputValues.get("in2");
        if (b == null) b = inputValues.get("val2");

        if (a == null || b == null) {
            return false;
        }

        Double numA = tryParseDouble(a);
        Double numB = tryParseDouble(b);
        if (numA != null && numB != null) {
            return Math.abs(numA - numB) < 0.0001;
        }

        Boolean boolA = tryParseBoolean(a);
        Boolean boolB = tryParseBoolean(b);
        if (boolA != null && boolB != null) {
            return boolA.equals(boolB);
        }

        String strA = String.valueOf(a).trim();
        String strB = String.valueOf(b).trim();
        if (strA.isEmpty() || strB.isEmpty()) {
            return strA.equals(strB);
        }
        return strA.equalsIgnoreCase(strB);
    }

    private static Double tryParseDouble(Object v) {
        if (v == null) return null;
        if (v instanceof Number n) return n.doubleValue();
        String str = String.valueOf(v).trim().replace(",", ".");
        if (str.isEmpty()) return null;
        try {
            return Double.parseDouble(str);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static Boolean tryParseBoolean(Object v) {
        if (v == null) return null;
        if (v instanceof Boolean b) return b;
        String str = String.valueOf(v).trim().toLowerCase(Locale.ROOT);
        if (str.equals("true")) return true;
        if (str.equals("false")) return false;
        return null;
    }
}
