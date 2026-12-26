package com.radiologistics.create.devtest;

import com.radiologistics.create.node.AlgoNode;
import com.radiologistics.create.node.NodeGraph;
import com.radiologistics.create.node.nodes.CommentNode;
import com.radiologistics.create.node.nodes.CustomNode;
import com.radiologistics.create.node.nodes.GyroscopeNode;
import com.radiologistics.create.node.nodes.GyroscopePositionNode;
import com.radiologistics.create.node.nodes.GyroscopeTargetNode;
import com.radiologistics.create.node.nodes.LinkInputNode;
import com.radiologistics.create.node.nodes.LinkOutputNode;
import com.radiologistics.create.node.nodes.NumberNode;
import com.radiologistics.create.node.nodes.RedstoneOutputNode;
import com.radiologistics.create.node.nodes.ServoBearingNode;
import com.radiologistics.create.node.nodes.SetVariableNode;
import com.radiologistics.create.node.nodes.TextNode;
import com.radiologistics.create.node.nodes.VariableNode;
import net.minecraft.nbt.CompoundTag;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class GraphBuilder {
    public record Ref(String node, String port, double constant) {
        public boolean isConstant() {
            return node == null;
        }
    }

    public record PidRef(Ref output, Ref error) {
    }

    private final NodeGraph graph = new NodeGraph();
    private final Map<String, Integer> depth = new LinkedHashMap<>();
    private final Map<String, Integer> fixedColumn = new HashMap<>();
    private int auto;

    public AlgoNode node(String type, String id, double x, double y) {
        AlgoNode n = AlgoNode.createNode(type, id, x, y);
        if (n == null) throw new IllegalArgumentException("Unknown node type " + type);
        if (graph.getNodes().containsKey(id)) throw new IllegalArgumentException("Duplicate node id " + id);
        graph.addNode(n);
        depth.putIfAbsent(id, 0);
        return n;
    }

    private String id(String name) {
        return name != null ? name : "n" + (++auto);
    }

    public GraphBuilder comment(String id, String text, double x, double y) {
        ((CommentNode) node("comment", id, x, y)).setComment(text);
        fixedColumn.put(id, -1);
        return this;
    }

    public GraphBuilder number(String id, double value, double x, double y) {
        ((NumberNode) node("number", id, x, y)).setValue(value);
        return this;
    }

    public GraphBuilder gyro(String id, double x, double y) {
        ((GyroscopeNode) node("gyroscope", id, x, y)).setGyroIndex(0);
        return this;
    }

    public GraphBuilder gyroPosition(String id, double x, double y) {
        ((GyroscopePositionNode) node("gyroscope_position", id, x, y)).setGyroIndex(0);
        return this;
    }

    public GraphBuilder gyroTarget(String id, double x, double y) {
        ((GyroscopeTargetNode) node("gyroscope_target", id, x, y)).setGyroIndex(0);
        return this;
    }

    public GraphBuilder servo(String id, int index, double x, double y) {
        ((ServoBearingNode) node("servo_bearing", id, x, y)).setBearingIndex(index);
        return this;
    }

    public GraphBuilder linkOut(String id, String f1, String f2, double x, double y) {
        LinkOutputNode n = (LinkOutputNode) node("link_output", id, x, y);
        n.setFreq1(f1);
        n.setFreq2(f2);
        return this;
    }

    public GraphBuilder redstoneOut(String id, String side, double x, double y) {
        ((RedstoneOutputNode) node("redstone_output", id, x, y)).setSide(side);
        return this;
    }

    public GraphBuilder linkIn(String id, String f1, String f2, double x, double y) {
        LinkInputNode n = (LinkInputNode) node("link_input", id, x, y);
        n.setFreq1(f1);
        n.setFreq2(f2);
        return this;
    }

    public GraphBuilder setVar(String id, String variable, double x, double y) {
        ((SetVariableNode) node("set_variable", id, x, y)).setVariableName(variable);
        return this;
    }

    public GraphBuilder getVar(String id, String variable, double x, double y) {
        ((VariableNode) node("variable", id, x, y)).setVariableName(variable);
        return this;
    }

    public GraphBuilder def(String id, String port, double value) {
        AlgoNode n = graph.getNodes().get(id);
        n.getDefaultPortValues().put(port, String.format(Locale.US, "%s", value));
        return this;
    }

    public GraphBuilder def(String id, String port, String value) {
        graph.getNodes().get(id).getDefaultPortValues().put(port, value);
        return this;
    }

    public GraphBuilder link(String from, String fromPort, String to, String toPort) {
        graph.addLink(from, fromPort, to, toPort);
        int d = depth.getOrDefault(from, 0) + 1;
        if (d > depth.getOrDefault(to, 0)) depth.put(to, d);
        return this;
    }

    public GraphBuilder variable(String name, double initial) {
        graph.getVariables().put(name, initial);
        graph.getVariableTypes().put(name, "number");
        return this;
    }

    public Ref ref(String node, String port) {
        return new Ref(node, port, 0);
    }

    public Ref k(double value) {
        return new Ref(null, null, value);
    }

    public GraphBuilder connect(Ref source, String to, String toPort) {
        if (source.isConstant()) def(to, toPort, source.constant());
        else link(source.node(), source.port(), to, toPort);
        return this;
    }

    public Ref param(String id, double value) {
        number(id, value, 0, 0);
        fixedColumn.put(id, 0);
        return ref(id, "value");
    }

    public Ref prev(String variable, double initial) {
        if (!graph.getVariables().containsKey(variable)) variable(variable, initial);
        String id = "get_" + variable;
        if (!graph.getNodes().containsKey(id)) getVar(id, variable, 0, 0);
        return ref(id, "value");
    }

    public GraphBuilder store(String variable, Ref value) {
        String id = "set_" + variable;
        setVar(id, variable, 0, 0);
        return connect(value, id, "value");
    }

    private Ref op(String type, String name, String[] ports, Ref... inputs) {
        String id = id(name);
        node(type, id, 0, 0);
        for (int i = 0; i < ports.length; i++) connect(inputs[i], id, ports[i]);
        return ref(id, "result");
    }

    public Ref add(String name, Ref a, Ref b) {
        return op("add", name, new String[]{"a", "b"}, a, b);
    }

    public Ref sub(String name, Ref a, Ref b) {
        return op("subtract", name, new String[]{"a", "b"}, a, b);
    }

    public Ref mul(String name, Ref a, Ref b) {
        return op("multiply", name, new String[]{"a", "b"}, a, b);
    }

    public Ref div(String name, Ref a, Ref b) {
        return op("divide", name, new String[]{"a", "b"}, a, b);
    }

    public Ref gt(String name, Ref a, Ref b) {
        return op("greater_than", name, new String[]{"a", "b"}, a, b);
    }

    public Ref lt(String name, Ref a, Ref b) {
        return op("less_than", name, new String[]{"a", "b"}, a, b);
    }

    public Ref and(String name, Ref a, Ref b) {
        return op("and", name, new String[]{"a", "b"}, a, b);
    }

    public Ref not(String name, Ref a) {
        return op("not", name, new String[]{"value"}, a);
    }

    public Ref abs(String name, Ref a) {
        return op("abs", name, new String[]{"number"}, a);
    }

    public Ref sqrt(String name, Ref a) {
        return op("sqrt", name, new String[]{"number"}, a);
    }

    public Ref square(String name, Ref a) {
        return op("square", name, new String[]{"number"}, a);
    }

    public Ref floor(String name, Ref a) {
        return op("floor", name, new String[]{"number"}, a);
    }

    public Ref atan2(String name, Ref y, Ref x) {
        return op("atan2", name, new String[]{"y", "x"}, y, x);
    }

    public Ref iff(String name, Ref condition, Ref whenTrue, Ref whenFalse) {
        return op("if", name, new String[]{"condition", "true_val", "false_val"}, condition, whenTrue, whenFalse);
    }

    public Ref or(String name, Ref a, Ref b) {
        return op("or", name, new String[]{"a", "b"}, a, b);
    }

    public Ref apply(String type, String name, String outPort, String[] ports, Ref... inputs) {
        String id = id(name);
        node(type, id, 0, 0);
        for (int i = 0; i < ports.length; i++) connect(inputs[i], id, ports[i]);
        return ref(id, outPort);
    }

    public Ref wire(String type, String name, String outPort, Object... pairs) {
        String id = id(name);
        node(type, id, 0, 0);
        feed(id, pairs);
        return ref(id, outPort);
    }

    public GraphBuilder feed(String id, Object... pairs) {
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            String port = (String) pairs[i];
            Object value = pairs[i + 1];
            if (value instanceof Ref r) connect(r, id, port);
            else if (value instanceof Number n) def(id, port, n.doubleValue());
            else if (value instanceof Boolean b) def(id, port, b ? "true" : "false");
            else def(id, port, String.valueOf(value));
        }
        return this;
    }

    public String custom(String name, List<String> inputs, List<String> outputs, String script, Object... pairs) {
        String id = id(name);
        CustomNode n = (CustomNode) node("custom", id, 0, 0);
        n.setSchema(new ArrayList<>(inputs), new ArrayList<>(outputs), script);
        feed(id, pairs);
        return id;
    }

    public GraphBuilder textVariable(String name, String value, String type) {
        graph.getVariables().put(name, value);
        graph.getVariableTypes().put(name, type);
        return this;
    }

    public Ref text(String name, String value) {
        String id = id(name);
        ((TextNode) node("text", id, 0, 0)).setText(value);
        return ref(id, "value");
    }

    public Ref max(String name, Ref a, Ref b) {
        Ref c = gt(name == null ? null : name + "_gt", a, b);
        return iff(name, c, a, b);
    }

    public Ref min(String name, Ref a, Ref b) {
        Ref c = lt(name == null ? null : name + "_lt", a, b);
        return iff(name, c, a, b);
    }

    public PidRef pid(String name, Ref target, Ref current, Ref kp, Ref ki, Ref kd, Ref min, Ref max, boolean angle, Ref reset) {
        String id = id(name);
        node("pid", id, 0, 0);
        connect(target, id, "target");
        connect(current, id, "current");
        connect(kp, id, "kp");
        connect(ki, id, "ki");
        connect(kd, id, "kd");
        connect(min, id, "min");
        connect(max, id, "max");
        if (angle) def(id, "angle", "true");
        if (reset != null) connect(reset, id, "reset");
        return new PidRef(ref(id, "output"), ref(id, "error"));
    }

    public Ref clamp(String name, Ref value, double lo, double hi) {
        return pid(name, value, k(0), k(1), k(0), k(0), k(lo), k(hi), false, null).output();
    }

    public Ref wrapError(String name, Ref target, Ref current) {
        return pid(name, target, current, k(1), k(0), k(0), k(-180), k(180), true, null).error();
    }

    public GraphBuilder column(String id, int column) {
        fixedColumn.put(id, column);
        return this;
    }

    public GraphBuilder label(String id, String text) {
        AlgoNode n = graph.getNodes().get(id);
        if (n == null) throw new IllegalArgumentException("Unknown node " + id);
        n.setLabel(text);
        return this;
    }

    public GraphBuilder autoLabels() {
        for (AlgoNode n : graph.getNodes().values()) {
            if (!n.getLabel().isBlank() || !isAuto(n.getId())) continue;
            String text = expression(n);
            if (text != null) n.setLabel(text);
        }
        return this;
    }

    private static boolean isAuto(String id) {
        return id.matches("n\\d+");
    }

    private String expression(AlgoNode n) {
        return switch (n.getType()) {
            case "add" -> operand(n, "a") + " + " + operand(n, "b");
            case "subtract" -> operand(n, "a") + " - " + operand(n, "b");
            case "multiply" -> operand(n, "a") + " * " + operand(n, "b");
            case "divide" -> operand(n, "a") + " / " + operand(n, "b");
            case "greater_than" -> operand(n, "a") + " > " + operand(n, "b");
            case "less_than" -> operand(n, "a") + " < " + operand(n, "b");
            case "and" -> operand(n, "a") + " and " + operand(n, "b");
            case "or" -> operand(n, "a") + " or " + operand(n, "b");
            case "not" -> "not " + operand(n, "value");
            case "abs" -> "|" + operand(n, "number") + "|";
            case "sqrt" -> "sqrt " + operand(n, "number");
            case "square" -> operand(n, "number") + " squared";
            case "floor" -> "floor " + operand(n, "number");
            case "if" -> operand(n, "condition") + " ? " + operand(n, "true_val") + " : " + operand(n, "false_val");
            case "pid" -> "limit " + operand(n, "target") + " to " + operand(n, "min") + ".." + operand(n, "max");
            default -> null;
        };
    }

    private String operand(AlgoNode n, String port) {
        for (NodeGraph.NodeLink l : graph.getLinks()) {
            if (l.toNode().equals(n.getId()) && l.toPort().equals(port)) {
                return isAuto(l.fromNode()) ? "(..)" : l.fromNode();
            }
        }
        String v = n.getDefaultPortValues().get(port);
        if (v == null) return "0";
        try {
            double d = Double.parseDouble(v);
            return d == Math.rint(d) ? String.valueOf((long) d) : String.format(Locale.US, "%.3f", d).replaceAll("0+$", "");
        } catch (NumberFormatException e) {
            return v;
        }
    }

    public static double height(AlgoNode n) {
        int header = n.getLabel().isBlank() ? 16 : 16 + (n.getLabel().length() > 24 ? 2 : 1) * 7 + 1;
        if (n instanceof CommentNode c) return header + commentLines(c.getComment()) * 10 + 13;
        int ports = Math.max(n.getInputPorts().size(), n.getOutputPorts().size());
        boolean noProps = switch (n.getType()) {
            case "add", "subtract", "multiply", "divide", "if", "or", "and", "floor", "sqrt", "square", "atan2",
                    "invert", "abs", "sin", "cos", "tan", "ctg", "equal", "not_equal", "greater_than", "less_than",
                    "pos_to_rot", "rot_to_pos", "distance", "gyroscope", "gyroscope_position", "servo_bearing" -> true;
            default -> false;
        };
        return header + 4 + ports * 14 + (noProps ? 0 : 20) + 6;
    }

    private static int commentLines(String text) {
        int lines = 1;
        int width = 0;
        for (String word : text.split(" ")) {
            int w = word.length() + 1;
            if (width + w > 19 && width > 0) {
                lines++;
                width = 0;
            }
            width += w;
        }
        return lines;
    }

    public GraphBuilder layout(double originX, double originY, double columnWidth, double gap) {
        Map<Integer, List<String>> columns = new java.util.TreeMap<>();
        for (String id : depth.keySet()) {
            int col = fixedColumn.containsKey(id) ? fixedColumn.get(id) : depth.getOrDefault(id, 0) + 1;
            columns.computeIfAbsent(col, c -> new ArrayList<>()).add(id);
        }
        Map<String, Double> centre = new HashMap<>();
        for (Map.Entry<Integer, List<String>> e : columns.entrySet()) {
            List<String> ids = new ArrayList<>(e.getValue());
            Map<String, Double> wanted = new HashMap<>();
            double last = originY;
            for (String id : ids) {
                double sum = 0;
                int count = 0;
                for (NodeGraph.NodeLink l : graph.getLinks()) {
                    if (l.toNode().equals(id) && centre.containsKey(l.fromNode())) {
                        sum += centre.get(l.fromNode());
                        count++;
                    }
                }
                if (count > 0) last = sum / count;
                wanted.put(id, last);
            }
            ids.sort((a, b) -> Double.compare(wanted.get(a), wanted.get(b)));
            double cursor = originY;
            for (String id : ids) {
                AlgoNode n = graph.getNodes().get(id);
                double h = height(n);
                double y = fixedColumn.containsKey(id) ? cursor : Math.max(cursor, wanted.get(id) - h / 2);
                n.setPos(originX + e.getKey() * columnWidth, y);
                centre.put(id, y + h / 2);
                cursor = y + h + gap;
            }
        }
        return this;
    }

    public NodeGraph graph() {
        return graph;
    }

    public CompoundTag build() {
        return graph.toNBT();
    }
}
