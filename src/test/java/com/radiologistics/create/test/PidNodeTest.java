package com.radiologistics.create.test;

import com.radiologistics.create.node.AlgoNode;
import com.radiologistics.create.node.EvaluationContext;
import com.radiologistics.create.node.NodeGraph;
import com.radiologistics.create.node.nodes.NumberViewerNode;
import com.radiologistics.create.node.nodes.PidNode;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class PidNodeTest {

    private static final double NO = Double.NaN;

    private static double num(Object o) {
        assertTrue(o instanceof Number, "Expected a number but got " + o);
        return ((Number) o).doubleValue();
    }

    @Test
    public void portsAndDefaults() {
        AlgoNode created = AlgoNode.createNode("pid", "p", 0, 0);
        assertTrue(created instanceof PidNode);
        assertEquals(List.of("target", "current", "kp", "ki", "kd", "min", "max", "angle", "reset"), created.getInputPorts());
        assertEquals(List.of("output", "error"), created.getOutputPorts());
        assertEquals("1", created.getDefaultPortValues().get("kp"));
        assertEquals("0", created.getDefaultPortValues().get("ki"));
        assertEquals("0", created.getDefaultPortValues().get("kd"));
        assertEquals("false", created.getDefaultPortValues().get("angle"));
        assertEquals("false", created.getDefaultPortValues().get("reset"));

        created.getDefaultPortValues().put("kp", "2.5");
        created.getDefaultPortValues().put("max", "15");
        AlgoNode copy = AlgoNode.fromNBT(created.toNBT());
        assertTrue(copy instanceof PidNode);
        assertEquals("2.5", copy.getDefaultPortValues().get("kp"));
        assertEquals("15", copy.getDefaultPortValues().get("max"));
    }

    @Test
    public void proportionalOnly() {
        PidNode pid = new PidNode("p", 0, 0);
        double[] r = pid.step(0, 10, 4, 2, 0, 0, NO, NO, false, false);
        assertEquals(12.0, r[0], 1e-12);
        assertEquals(6.0, r[1], 1e-12);
        r = pid.step(1, -3, 2, 0.5, 0, 0, NO, NO, false, false);
        assertEquals(-2.5, r[0], 1e-12);
        assertEquals(-5.0, r[1], 1e-12);
    }

    @Test
    public void integralAccumulatesPerSecond() {
        PidNode pid = new PidNode("p", 0, 0);
        double[] r = pid.step(100, 2, 0, 0, 1, 0, NO, NO, false, false);
        assertEquals(0.0, r[0], 1e-12);
        for (int t = 101; t <= 120; t++) {
            r = pid.step(t, 2, 0, 0, 1, 0, NO, NO, false, false);
        }
        assertEquals(2.0, r[0], 1e-9);
    }

    @Test
    public void repeatedEvaluationInOneTickDoesNotDoubleCount() {
        PidNode pid = new PidNode("p", 0, 0);
        pid.step(0, 1, 0, 0, 1, 1, NO, NO, false, false);
        double[] a = pid.step(1, 1, 0, 0, 1, 1, NO, NO, false, false);
        double[] b = pid.step(1, 1, 0, 0, 1, 1, NO, NO, false, false);
        double[] c = pid.step(1, 1, 0, 0, 1, 1, NO, NO, false, false);
        assertArrayEquals(a, b, 1e-12);
        assertArrayEquals(a, c, 1e-12);
        assertEquals(0.05, a[0], 1e-12);

        double[] changed = pid.step(1, 3, 0, 0, 1, 1, NO, NO, false, false);
        assertEquals(0.15 + 40.0, changed[0], 1e-9);
        double[] next = pid.step(2, 3, 0, 0, 1, 1, NO, NO, false, false);
        assertEquals(0.3, next[0], 1e-9);
    }

    @Test
    public void derivativeReactsToErrorChange() {
        PidNode pid = new PidNode("p", 0, 0);
        assertEquals(0.0, pid.step(0, 0, 0, 0, 0, 1, NO, NO, false, false)[0], 1e-12);
        assertEquals(20.0, pid.step(1, 1, 0, 0, 0, 1, NO, NO, false, false)[0], 1e-9);
        assertEquals(0.0, pid.step(2, 1, 0, 0, 0, 1, NO, NO, false, false)[0], 1e-9);
        assertEquals(10.0, pid.step(4, 2, 0, 0, 0, 1, NO, NO, false, false)[0], 1e-9);
    }

    @Test
    public void angleModeWrapsErrorAndDerivative() {
        PidNode plain = new PidNode("p", 0, 0);
        assertEquals(340.0, plain.step(0, 170, -170, 1, 0, 0, NO, NO, false, false)[1], 1e-9);

        PidNode pid = new PidNode("a", 0, 0);
        double[] r = pid.step(0, 170, -170, 1, 0, 0, NO, NO, true, false);
        assertEquals(-20.0, r[1], 1e-9);
        assertEquals(-20.0, r[0], 1e-9);
        assertEquals(10.0, pid.step(1, -175, 175, 1, 0, 0, NO, NO, true, false)[1], 1e-9);

        PidNode d = new PidNode("d", 0, 0);
        d.step(0, 179, 0, 0, 0, 1, NO, NO, true, false);
        double[] across = d.step(1, -179, 0, 0, 0, 1, NO, NO, true, false);
        assertEquals(-179.0, across[1], 1e-9);
        assertEquals(2.0 / 0.05, across[0], 1e-6);
    }

    @Test
    public void limitsClampOutputAndPreventWindup() {
        PidNode pid = new PidNode("p", 0, 0);
        double[] r = null;
        for (int t = 0; t < 100; t++) {
            r = pid.step(t, 5, 0, 0, 10, 0, -1, 1, false, false);
        }
        assertEquals(1.0, r[0], 1e-12);
        assertEquals(1.0, pid.getIntegralTerm(), 1e-12);
        r = pid.step(100, -5, 0, 0, 10, 0, -1, 1, false, false);
        assertEquals(-1.0, r[0], 1e-12);

        PidNode onlyMax = new PidNode("m", 0, 0);
        assertEquals(15.0, onlyMax.step(0, 100, 0, 1, 0, 0, NO, 15, false, false)[0], 1e-12);
        assertEquals(-100.0, onlyMax.step(1, -100, 0, 1, 0, 0, NO, 15, false, false)[0], 1e-12);

        PidNode swapped = new PidNode("s", 0, 0);
        assertEquals(5.0, swapped.step(0, 100, 0, 1, 0, 0, 5, -5, false, false)[0], 1e-12);
        assertEquals(-5.0, swapped.step(1, -100, 0, 1, 0, 0, 5, -5, false, false)[0], 1e-12);
    }

    @Test
    public void resetClearsState() {
        PidNode pid = new PidNode("p", 0, 0);
        for (int t = 0; t <= 20; t++) {
            pid.step(t, 1, 0, 0, 1, 0, NO, NO, false, false);
        }
        assertEquals(1.0, pid.step(21, 1, 0, 0, 1, 0, NO, NO, false, false)[0], 0.05 + 1e-9);
        double[] held = pid.step(22, 1, 0, 2, 1, 0, NO, NO, false, true);
        assertEquals(0.0, held[0], 1e-12);
        assertEquals(1.0, held[1], 1e-12);
        double[] after = pid.step(23, 1, 0, 2, 1, 0, NO, NO, false, false);
        assertEquals(2.0, after[0], 1e-12);
        assertEquals(0.0, pid.getIntegralTerm(), 1e-12);
        assertEquals(2.05, pid.step(24, 1, 0, 2, 1, 0, NO, NO, false, false)[0], 1e-9);
    }

    @Test
    public void longPauseSkipsIntegrationAndDerivative() {
        PidNode pid = new PidNode("p", 0, 0);
        pid.step(0, 1, 0, 0, 1, 1, NO, NO, false, false);
        pid.step(1, 1, 0, 0, 1, 1, NO, NO, false, false);
        double before = pid.step(2, 1, 0, 0, 1, 1, NO, NO, false, false)[0];
        double[] resumed = pid.step(500, 5, 0, 0, 1, 1, NO, NO, false, false);
        assertEquals(before, resumed[0], 1e-9);
        double[] next = pid.step(501, 5, 0, 0, 1, 1, NO, NO, false, false);
        assertEquals(0.1 + 0.25, next[0], 1e-9);
    }

    @Test
    public void kiZeroClearsIntegral() {
        PidNode pid = new PidNode("p", 0, 0);
        for (int t = 0; t < 10; t++) pid.step(t, 1, 0, 0, 1, 0, NO, NO, false, false);
        assertEquals(0.0, pid.step(10, 1, 0, 0, 0, 0, NO, NO, false, false)[0], 1e-12);
        assertEquals(0.0, pid.step(11, 1, 0, 0, 1, 0, NO, NO, false, false)[0], 0.05 + 1e-9);
    }

    @Test
    public void evaluateUsesGameTimeAndInputs() {
        PidNode pid = new PidNode("p", 0, 0);
        Map<String, Object> in = new HashMap<>(Map.of(
                "target", 10L, "current", "4", "kp", "1", "ki", "0", "kd", "0",
                "min", "", "max", "", "angle", "false", "reset", false));
        assertEquals(6.0, num(pid.evaluate("output", in, null)), 1e-12);
        assertEquals(6.0, num(pid.evaluate("error", in, new EvaluationContext(null, null, null, null))), 1e-12);
        assertEquals(0L, pid.evaluate("unknown", in, null));

        Level level = org.mockito.Mockito.mock(Level.class);
        EvaluationContext ctx = new EvaluationContext(level, BlockPos.ZERO, null, null);
        in.put("kp", 0);
        in.put("ki", "2");
        org.mockito.Mockito.when(level.getGameTime()).thenReturn(1000L);
        assertEquals(0.0, num(pid.evaluate("output", in, ctx)), 1e-12);
        org.mockito.Mockito.when(level.getGameTime()).thenReturn(1001L);
        assertEquals(0.6, num(pid.evaluate("output", in, ctx)), 1e-9);
        assertEquals(6.0, num(pid.evaluate("error", in, ctx)), 1e-9);
        assertEquals(0.6, num(pid.evaluate("output", in, ctx)), 1e-9);
        in.put("max", "1");
        org.mockito.Mockito.when(level.getGameTime()).thenReturn(1002L);
        assertEquals(1.0, num(pid.evaluate("output", in, ctx)), 1e-9);
        in.put("reset", "true");
        org.mockito.Mockito.when(level.getGameTime()).thenReturn(1003L);
        assertEquals(0.0, num(pid.evaluate("output", in, ctx)), 1e-12);
        in.put("angle", true);
        in.put("target", 170);
        in.put("current", -170);
        assertEquals(-20.0, num(pid.evaluate("error", in, ctx)), 1e-9);
    }

    @Test
    public void worksInsideGraphWithInlineValues() {
        NodeGraph graph = new NodeGraph();
        PidNode pid = new PidNode("pid", 0, 0);
        pid.getDefaultPortValues().put("target", "10");
        pid.getDefaultPortValues().put("current", "4");
        pid.getDefaultPortValues().put("kp", "0.5");
        graph.addNode(pid);
        NumberViewerNode viewer = new NumberViewerNode("view", 0, 0);
        graph.addNode(viewer);
        graph.addLink("pid", "output", "view", "value");

        Level level = org.mockito.Mockito.mock(Level.class);
        org.mockito.Mockito.when(level.getGameTime()).thenReturn(5L);
        graph.evaluate(new EvaluationContext(level, BlockPos.ZERO, null, graph));
        assertEquals(3.0, viewer.getLastValue(), 1e-12);
    }
}
