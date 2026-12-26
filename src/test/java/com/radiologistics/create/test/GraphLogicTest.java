package com.radiologistics.create.test;

import com.radiologistics.create.node.NodeGraph;
import com.radiologistics.create.node.nodes.*;
import com.radiologistics.create.radio.RadioNetworkManager;
import com.radiologistics.create.block.MainComputerBlockEntity;
import com.radiologistics.create.node.EvaluationContext;
import net.minecraft.core.BlockPos;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class GraphLogicTest {

    @BeforeAll
    public static void initBootstrap() {
        try {
            Class<?> bClass = Class.forName("net.minecraft.server.Bootstrap");
            for (java.lang.reflect.Field f : bClass.getDeclaredFields()) {
                if (f.getType() == boolean.class && java.lang.reflect.Modifier.isStatic(f.getModifiers())) {
                    f.setAccessible(true);
                    f.set(null, true);
                    System.out.println("Set static boolean field " + f.getName() + " in Bootstrap to true!");
                }
            }
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }

    @BeforeEach
    public void setup() {
        
        RadioNetworkManager.clearChannels();
    }

    @Test
    public void testBasicGraphEvaluation() {
        NodeGraph graph = new NodeGraph();

        
        TextNode textNode1 = new TextNode("text1", 0, 0);
        textNode1.setText("hello");
        graph.addNode(textNode1);

        
        TextNode textNode2 = new TextNode("text2", 0, 100);
        textNode2.setText("hello");
        graph.addNode(textNode2);

        
        EqualNode equalNode = new EqualNode("equal1", 150, 50);
        graph.addNode(equalNode);

        
        graph.addLink("text1", "value", "equal1", "a");
        graph.addLink("text2", "value", "equal1", "b");

        
        RedstoneOutputNode redstoneNode = new RedstoneOutputNode("redstone1", 300, 50);
        redstoneNode.setSide("north");
        graph.addNode(redstoneNode);

        
        graph.addLink("equal1", "result", "redstone1", "power");

        
        graph.evaluate(new com.radiologistics.create.node.EvaluationContext(null, null, null, graph));

        
        
        assertEquals(15, redstoneNode.getPowerLevel());

        
        textNode2.setText("world");
        graph.evaluate(new com.radiologistics.create.node.EvaluationContext(null, null, null, graph));

        
        assertEquals(0, redstoneNode.getPowerLevel());
    }

    @Test
    public void testSignalNodeAndIfNode() {
        NodeGraph graph = new NodeGraph();

        
        SignalNode signalNode = new SignalNode("sig1", 0, 0);
        graph.addNode(signalNode);
        TextNode channelText = new TextNode("chan", 0, -50);
        channelText.setText("42");
        graph.addNode(channelText);
        graph.addLink("chan", "value", "sig1", "channel");

        
        TextNode targetText = new TextNode("target", 0, 80);
        targetText.setText("docked");
        graph.addNode(targetText);

        
        EqualNode equalNode = new EqualNode("equal", 150, 40);
        graph.addNode(equalNode);
        graph.addLink("sig1", "value", "equal", "a");
        graph.addLink("target", "value", "equal", "b");

        
        TextNode trueText = new TextNode("t_val", 100, 160);
        trueText.setText("15");
        graph.addNode(trueText);

        TextNode falseText = new TextNode("f_val", 100, 220);
        falseText.setText("2");
        graph.addNode(falseText);

        IfNode ifNode = new IfNode("if_node", 280, 100);
        graph.addNode(ifNode);
        graph.addLink("equal", "result", "if_node", "condition");
        graph.addLink("t_val", "value", "if_node", "true_val");
        graph.addLink("f_val", "value", "if_node", "false_val");

        
        RedstoneOutputNode redstoneNode = new RedstoneOutputNode("redstone", 400, 100);
        graph.addNode(redstoneNode);
        graph.addLink("if_node", "result", "redstone", "power");

        
        RadioNetworkManager.setSignalForTesting("42", "docked");
        graph.evaluate(new com.radiologistics.create.node.EvaluationContext(null, null, null, graph));
        
        assertEquals(15, redstoneNode.getPowerLevel());

        
        RadioNetworkManager.setSignalForTesting("42", "flying");
        graph.evaluate(new com.radiologistics.create.node.EvaluationContext(null, null, null, graph));
        
        assertEquals(2, redstoneNode.getPowerLevel());
    }

    @Test
    public void testLoopProtection() {
        NodeGraph graph = new NodeGraph();

        
        
        
        
        IfNode ifNode = new IfNode("if1", 0, 0);
        EqualNode equalNode = new EqualNode("equal1", 150, 0);
        graph.addNode(ifNode);
        graph.addNode(equalNode);

        graph.addLink("if1", "result", "equal1", "a");
        graph.addLink("equal1", "result", "if1", "condition");

        RedstoneOutputNode redstone = new RedstoneOutputNode("redstone1", 300, 0);
        graph.addNode(redstone);
        graph.addLink("if1", "result", "redstone1", "power");

        
        assertDoesNotThrow(() -> {
            graph.evaluate(new com.radiologistics.create.node.EvaluationContext(null, null, null, graph));
        });
    }

    @Test
    public void testVariablesGetAndSet() {
        NodeGraph graph = new NodeGraph();

        
        graph.getVariables().put("speed", "120");

        
        VariableNode speedNode = new VariableNode("var1", 0, 0);
        speedNode.setVariableName("speed");
        graph.addNode(speedNode);

        
        SetVariableNode setNode = new SetVariableNode("set1", 150, 0);
        setNode.setVariableName("new_speed");
        graph.addNode(setNode);

        
        graph.addLink("var1", "value", "set1", "value");

        
        graph.evaluate(new com.radiologistics.create.node.EvaluationContext(null, null, null, graph));

        
        assertEquals("120", graph.getVariables().get("new_speed"));
    }

    @Test
    public void testVariablesGetAndSetWithEvent() {
        NodeGraph graph = new NodeGraph();

        graph.getVariables().put("speed", "120");

        VariableNode speedNode = new VariableNode("var1", 0, 0);
        speedNode.setVariableName("speed");
        graph.addNode(speedNode);

        SetVariableNode setNode = new SetVariableNode("set1", 150, 0);
        setNode.setVariableName("new_speed");
        graph.addNode(setNode);

        BoolNode eventNode = new BoolNode("event1", 0, 100);
        eventNode.setValue(false);
        graph.addNode(eventNode);

        
        graph.addLink("var1", "value", "set1", "value");
        graph.addLink("event1", "value", "set1", "event");

        
        graph.evaluate(new com.radiologistics.create.node.EvaluationContext(null, null, null, graph));
        assertNull(graph.getVariables().get("new_speed")); 

        
        eventNode.setValue(true);
        graph.evaluate(new com.radiologistics.create.node.EvaluationContext(null, null, null, graph));
        assertEquals("120", graph.getVariables().get("new_speed")); 
    }

    @Test
    public void testAntennaOutputNodeEvent() {
        AntennaOutputNode antennaNode = new AntennaOutputNode("ant1", 0, 0);
        assertTrue(antennaNode.getInputPorts().contains("event"));
        assertTrue(antennaNode.getInputPorts().contains("channel"));
        assertTrue(antennaNode.getInputPorts().contains("message"));

        
        Object result = antennaNode.evaluate("result", java.util.Map.of("event", "true"),
                new com.radiologistics.create.node.EvaluationContext(null, null, null, null));
        assertNull(result);
    }

    @Test
    public void dumpRedstoneLinkReflection() {
        try {
            Class<?> clazz = Class.forName("com.simibubi.create.content.redstone.link.IRedstoneLinkable");
            System.out.println("=== IRedstoneLinkable Methods ===");
            for (java.lang.reflect.Method m : clazz.getDeclaredMethods()) {
                System.out.print("  " + m.getReturnType().getSimpleName() + " " + m.getName() + "(");
                Class<?>[] params = m.getParameterTypes();
                for (int i = 0; i < params.length; i++) {
                    System.out.print(params[i].getSimpleName());
                    if (i < params.length - 1) System.out.print(", ");
                }
                System.out.println(")");
            }
            
            Class<?> handlerClass = Class.forName("com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler");
            System.out.println("=== RedstoneLinkNetworkHandler Methods ===");
            for (java.lang.reflect.Method m : handlerClass.getDeclaredMethods()) {
                System.out.print("  " + m.getReturnType().getSimpleName() + " " + m.getName() + "(");
                Class<?>[] params = m.getParameterTypes();
                for (int i = 0; i < params.length; i++) {
                    System.out.print(params[i].getSimpleName());
                    if (i < params.length - 1) System.out.print(", ");
                }
                System.out.println(")");
            }
            System.out.println("=== RedstoneLinkNetworkHandler Fields ===");
            for (java.lang.reflect.Field f : handlerClass.getDeclaredFields()) {
                System.out.println("  " + f.getType().getSimpleName() + " " + f.getName());
            }

            try {
                Class<?> dlClass = Class.forName("com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity");
                System.out.println("=== DisplayLinkBlockEntity DECLARED Methods ===");
                for (java.lang.reflect.Method m : dlClass.getDeclaredMethods()) {
                    try {
                        m.setAccessible(true);
                        StringBuilder sb = new StringBuilder();
                        sb.append("  ").append(m.getReturnType().getSimpleName()).append(" ").append(m.getName()).append("(");
                        Class<?>[] params = m.getParameterTypes();
                        for (int i = 0; i < params.length; i++) {
                            if (i > 0) sb.append(", ");
                            sb.append(params[i].getSimpleName());
                        }
                        sb.append(")");
                        System.out.println(sb.toString());
                    } catch (Throwable t2) {
                        System.out.println("  method error: " + t2);
                    }
                }
            } catch (Throwable t) {
                System.out.println("DL error: " + t);
            }

            try {
                Class<?> videoSourceClass = Class.forName("net.mehvahdjukaar.vista.client.video_source.IVideoSource");
                System.out.println("=== IVideoSource Methods ===");
                for (java.lang.reflect.Method m : videoSourceClass.getDeclaredMethods()) {
                    System.out.println("  " + m.getReturnType().getSimpleName() + " " + m.getName());
                }
            } catch (Throwable ignored) {}

            try {
                Class<?> vfBEClass = Class.forName("net.mehvahdjukaar.vista.common.view_finder.ViewFinderBlockEntity");
                System.out.println("=== ViewFinderBlockEntity Methods ===");
                for (java.lang.reflect.Method m : vfBEClass.getDeclaredMethods()) {
                    System.out.println("  " + m.getReturnType().getSimpleName() + " " + m.getName());
                }
                System.out.println("=== ViewFinderBlockEntity Fields ===");
                for (java.lang.reflect.Field f : vfBEClass.getDeclaredFields()) {
                    System.out.println("  " + f.getType().getSimpleName() + " " + f.getName());
                }
            } catch (Throwable ignored) {}

            try {
                String[] potentialClasses = {
                    "rbasamoyai.createbigcannons.cannon_control.cannon_mount.CannonMountBlockEntity",
                    "rbasamoyai.createbigcannons.cannon_control.cannon_mount.CannonMountBlock",
                    "rbasamoyai.createbigcannons.cannon_mount.CannonMountBlockEntity",
                    "rbasamoyai.createbigcannons.cannon_mount.CannonMountBlock",
                    "rbasamoyai.createbigcannons.cannons.cannon_mount.CannonMountBlockEntity",
                    "rbasamoyai.createbigcannons.cannons.cannon_mount.CannonMountBlock"
                };
                System.out.println("=== CBC Class Search ===");
                for (String clsName : potentialClasses) {
                    try {
                        Class<?> c = Class.forName(clsName);
                        System.out.println("  FOUND: " + clsName);
                        System.out.println("  Methods of " + c.getSimpleName() + ":");
                        for (java.lang.reflect.Method m : c.getDeclaredMethods()) {
                            System.out.println("    " + m.getReturnType().getSimpleName() + " " + m.getName());
                        }
                    } catch (ClassNotFoundException ignored) {}
                }
            } catch (Throwable ignored) {}

            
            for (java.lang.reflect.Method m : handlerClass.getDeclaredMethods()) {
                if (m.getName().equals("networksIn")) {
                    System.out.println("networksIn generic return type: " + m.getGenericReturnType());
                }
            }
        } catch (Throwable e) {
            e.printStackTrace();
        }
    }

    @Test
    public void testViewerNodes() {
        NodeGraph graph = new NodeGraph();

        
        BoolViewerNode boolViewer = new BoolViewerNode("bv", 0, 0);
        graph.addNode(boolViewer);
        BoolNode boolNode = new BoolNode("bn", -100, 0);
        boolNode.setValue(true);
        graph.addNode(boolNode);
        graph.addLink("bn", "value", "bv", "value");

        
        NumberViewerNode numViewer = new NumberViewerNode("nv", 0, 100);
        graph.addNode(numViewer);
        NumberNode numNode = new NumberNode("nn", -100, 100);
        numNode.setValue(3.1415);
        graph.addNode(numNode);
        graph.addLink("nn", "value", "nv", "value");

        
        TextViewerNode textViewer = new TextViewerNode("tv", 0, 200);
        graph.addNode(textViewer);
        TextNode textNode = new TextNode("tn", -100, 200);
        textNode.setText("hello viewer");
        graph.addNode(textNode);
        graph.addLink("tn", "value", "tv", "value");

        
        assertFalse(boolViewer.hasValue());
        assertFalse(numViewer.hasValue());
        assertFalse(textViewer.hasValue());

        
        graph.evaluate(new com.radiologistics.create.node.EvaluationContext(null, null, null, graph));

        
        assertTrue(boolViewer.hasValue());
        assertTrue(boolViewer.getLastValue());

        assertTrue(numViewer.hasValue());
        assertEquals(3.1415, numViewer.getLastValue(), 0.0001);

        assertTrue(textViewer.hasValue());
        assertEquals("hello viewer", textViewer.getLastValue());
    }

    @Test
    public void testMathNodes() {
        FloorNode floor = new FloorNode("floor1", 0, 0);
        SqrtNode sqrt = new SqrtNode("sqrt1", 0, 100);
        SquareNode square = new SquareNode("square1", 0, 200);
        Atan2Node atan2 = new Atan2Node("atan2_1", 0, 300);
        OrNode orNode = new OrNode("or1", 0, 400);

        InvertNode invert = new InvertNode("inv1", 0, 500);
        AbsNode abs = new AbsNode("abs1", 0, 600);
        SinNode sin = new SinNode("sin1", 0, 700);
        CosNode cos = new CosNode("cos1", 0, 800);
        TanNode tan = new TanNode("tan1", 0, 900);
        CtgNode ctg = new CtgNode("ctg1", 0, 1000);

        assertEquals(5.0, floor.evaluate("result", java.util.Map.of("number", 5.73), null));
        assertEquals(4.0, sqrt.evaluate("result", java.util.Map.of("number", 16.0), null));
        assertEquals(9.0, square.evaluate("result", java.util.Map.of("number", 3.0), null));
        assertEquals(45L, atan2.evaluate("result", java.util.Map.of("y", 1.0, "x", 1.0), null));
        assertEquals(true, orNode.evaluate("result", java.util.Map.of("a", true, "b", false), null));
        assertEquals(false, orNode.evaluate("result", java.util.Map.of("a", false, "b", false), null));
        assertEquals(245L, invert.evaluate("result", java.util.Map.of("number", -245.0), null));
        assertEquals(-34L, invert.evaluate("result", java.util.Map.of("number", 34.0), null));
        assertEquals(245L, abs.evaluate("result", java.util.Map.of("number", -245.0), null));
        assertEquals(34L, abs.evaluate("result", java.util.Map.of("number", 34.0), null));
        assertEquals(0.5, (Double) sin.evaluate("result", java.util.Map.of("number", 30.0), null), 0.0001);
        assertEquals(0.5, (Double) cos.evaluate("result", java.util.Map.of("number", 60.0), null), 0.0001);
        assertEquals(1.0, ((Number) tan.evaluate("result", java.util.Map.of("number", 45.0), null)).doubleValue(), 0.0001);
        assertEquals(1.0, ((Number) ctg.evaluate("result", java.util.Map.of("number", 45.0), null)).doubleValue(), 0.0001);
    }

    @Test
    public void testSignalDistanceFallback() {
        double dist = RadioNetworkManager.getSignalDistance(null, new net.minecraft.core.BlockPos(0, 0, 0), "42");
        assertEquals(-1.0, dist);
    }

    @Test
    public void testActiveTargetFallback() {
        ActiveTargetNode node = new ActiveTargetNode("at1", 0, 0);
        com.radiologistics.create.node.EvaluationContext context = new com.radiologistics.create.node.EvaluationContext(null, null, null, null);
        
        assertEquals(0.0, node.evaluate("x", java.util.Map.of(), context));
        assertEquals(0.0, node.evaluate("y", java.util.Map.of(), context));
        assertEquals(0.0, node.evaluate("z", java.util.Map.of(), context));
        assertEquals("", node.evaluate("name", java.util.Map.of(), context));
    }

    @Test
    public void testGyroscopePositionFallback() {
        GyroscopePositionNode node = new GyroscopePositionNode("gp1", 0, 0);
        com.radiologistics.create.node.EvaluationContext context = new com.radiologistics.create.node.EvaluationContext(null, null, null, null);
        
        assertEquals(0.0, node.evaluate("x", java.util.Map.of(), context));
        assertEquals(0.0, node.evaluate("y", java.util.Map.of(), context));
        assertEquals(0.0, node.evaluate("z", java.util.Map.of(), context));
    }

    @Test
    public void testCommentNode() {
        CommentNode commentNode = new CommentNode("comment_1", 10.0, 20.0);
        assertEquals("comment", commentNode.getType());
        assertEquals("comment_1", commentNode.getId());
        assertEquals(10.0, commentNode.getX(), 0.001);
        assertEquals(20.0, commentNode.getY(), 0.001);
        assertEquals(0, commentNode.getInputPorts().size());
        assertEquals(0, commentNode.getOutputPorts().size());

        commentNode.setComment("Hello, this is a multi-line comment!\nSecond line.");
        assertEquals("Hello, this is a multi-line comment!\nSecond line.", commentNode.getComment());

        net.minecraft.nbt.CompoundTag properties = commentNode.saveProperties();
        assertEquals("Hello, this is a multi-line comment!\nSecond line.", properties.getString("comment"));

        CommentNode loadedNode = new CommentNode("comment_2", 0, 0);
        loadedNode.loadProperties(properties);
        assertEquals("Hello, this is a multi-line comment!\nSecond line.", loadedNode.getComment());
    }

    public static class MockComputer extends MainComputerBlockEntity {
        private List<BlockPos> jammersList;
        private List<int[]> jammedRangesList;

        public MockComputer() {
            super(null, null);
        }

        public void init(List<BlockPos> jammers, List<int[]> jammedRanges) {
            this.jammersList = jammers;
            this.jammedRangesList = jammedRanges;
        }

        @Override
        public List<BlockPos> getJammers() {
            return jammersList;
        }

        @Override
        public void addActiveJammedRange(int start, int end) {
            jammedRangesList.add(new int[]{start, end});
        }

        @Override
        public BlockPos getModulePos(String type) {
            return null;
        }
    }

    @Test
    public void testJammerNodeClamping() throws Exception {
        JammerNode jammerNode = new JammerNode("jam1", 0, 0);
        assertEquals("jammer", jammerNode.getType());
        assertEquals("jam1", jammerNode.getId());
        assertTrue(jammerNode.getInputPorts().contains("start"));
        assertTrue(jammerNode.getInputPorts().contains("end"));
        assertEquals(0, jammerNode.getOutputPorts().size());

        
        net.minecraft.world.level.Level mockLevel = org.mockito.Mockito.mock(net.minecraft.world.level.Level.class);
        org.mockito.Mockito.when(mockLevel.isClientSide()).thenReturn(false);

        
        java.lang.reflect.Constructor<Object> objectConstructor = Object.class.getDeclaredConstructor();
        sun.reflect.ReflectionFactory reflectionFactory = sun.reflect.ReflectionFactory.getReflectionFactory();
        java.lang.reflect.Constructor<?> constructor = reflectionFactory.newConstructorForSerialization(
                MockComputer.class, objectConstructor
        );
        MockComputer computer = (MockComputer) constructor.newInstance();
        
        List<BlockPos> jammers = new ArrayList<>();
        List<int[]> ranges = new ArrayList<>();
        computer.init(jammers, ranges);

        EvaluationContext context = new EvaluationContext(mockLevel, BlockPos.ZERO, computer, null);

        
        jammers.add(BlockPos.ZERO);

        
        jammerNode.evaluate("", Map.of("start", 10, "end", 34), context);
        assertEquals(1, ranges.size());
        assertEquals(10, ranges.get(0)[0]);
        assertEquals(34, ranges.get(0)[1]);
        ranges.clear();

        
        jammerNode.evaluate("", Map.of("start", 10, "end", 34, "event", false), context);
        assertEquals(0, ranges.size());

        
        jammerNode.evaluate("", Map.of("start", 10, "end", 50), context);
        assertEquals(1, ranges.size());
        assertEquals(10, ranges.get(0)[0]);
        assertEquals(34, ranges.get(0)[1]);
        ranges.clear();

        
        jammerNode.evaluate("", Map.of("start", 250, "end", 260), context);
        assertEquals(1, ranges.size());
        assertEquals(245, ranges.get(0)[0]);
        assertEquals(255, ranges.get(0)[1]);
        ranges.clear();

        
        jammers.clear();
        jammers.add(BlockPos.ZERO);
        jammers.add(BlockPos.ZERO);
        jammers.add(BlockPos.ZERO);

        
        jammerNode.evaluate("", Map.of("start", 100, "end", 200), context);
        assertEquals(1, ranges.size());
        assertEquals(100, ranges.get(0)[0]);
        assertEquals(174, ranges.get(0)[1]);
        ranges.clear();
    }

    @Test
    public void testTextSplitAndJoinNodes() {
        TextSplitNode splitNode = new TextSplitNode("split1", 0, 0);
        
        
        Object res1 = splitNode.evaluate("value", java.util.Map.of("text", "hello world", "part_number", 1), null);
        assertEquals("hello", res1);
        
        
        Object res2 = splitNode.evaluate("value", java.util.Map.of("text", "hello world", "part_number", 2), null);
        assertEquals("world", res2);
        
        
        Object res3 = splitNode.evaluate("value", java.util.Map.of("text", "hello world", "part_number", 3), null);
        assertEquals("", res3);

        
        Object res4 = splitNode.evaluate("value", java.util.Map.of("text", "hello world", "part_number", "2.0"), null);
        assertEquals("world", res4);

        TextJoinNode joinNode = new TextJoinNode("join1", 0, 0);
        
        Object resJoin = joinNode.evaluate("value", java.util.Map.of("text1", "hello", "text2", "world"), null);
        assertEquals("helloworld", resJoin);
    }

    @Test
    public void testAudioStreamFormatting() throws Exception {
        SoundPlayNode soundPlay = new SoundPlayNode("sound_play1", 0, 0);
        
        net.minecraft.world.level.Level mockLevel = org.mockito.Mockito.mock(net.minecraft.world.level.Level.class);
        org.mockito.Mockito.when(mockLevel.isClientSide()).thenReturn(false);
        org.mockito.Mockito.when(mockLevel.getGameTime()).thenReturn(100L);

        java.lang.reflect.Constructor<Object> objectConstructor = Object.class.getDeclaredConstructor();
        sun.reflect.ReflectionFactory reflectionFactory = sun.reflect.ReflectionFactory.getReflectionFactory();
        java.lang.reflect.Constructor<?> constructor = reflectionFactory.newConstructorForSerialization(
                MockComputer.class, objectConstructor
        );
        MockComputer computer = (MockComputer) constructor.newInstance();

        EvaluationContext context = new EvaluationContext(mockLevel, BlockPos.ZERO, computer, null);
        
        Object streamVal = soundPlay.evaluate("stream", Map.of(), context);
        assertEquals("", streamVal);

        Map<String, Object> inputs = Map.of("event", true, "link", "http://example.com/audio.mp3", "volume", 0.8, "pitch", 1.2);
        soundPlay.evaluate("event", inputs, context);
        Object playingStreamVal = soundPlay.evaluate("stream", inputs, context);
        
        assertTrue(playingStreamVal instanceof String);
        String streamJson = (String) playingStreamVal;
        assertTrue(streamJson.contains("\"audio_type\": \"sound\""));
        assertTrue(streamJson.contains("\"url\": \"http://example.com/audio.mp3\""));
        assertTrue(streamJson.contains("\"volume\": 0.80"));
        assertTrue(streamJson.contains("\"pitch\": 1.20"));
    }

    @Test
    public void testNewMathAndLogicNodes() {
        RandomNode rand = new RandomNode("rand1", 0, 0);
        DegreeVectorNode degVec = new DegreeVectorNode("dv1", 0, 0);

        for (int i = 0; i < 100; i++) {
            Object res = rand.evaluate("result", Map.of("min", 10, "max", 20), null);
            assertTrue(res instanceof Number);
            double val = ((Number) res).doubleValue();
            assertTrue(val >= 10.0 && val <= 20.0);
        }

        assertEquals(90L, degVec.evaluate("result", Map.of("a", 90, "b", 180), null));
        assertEquals(20L, degVec.evaluate("result", Map.of("a", 170, "b", -170), null));
        assertEquals(-20L, degVec.evaluate("result", Map.of("a", -170, "b", 170), null));
        double diff = ((Number) degVec.evaluate("result", Map.of("a", 0, "b", 180), null)).doubleValue();
        assertTrue(Math.abs(diff) == 180.0);
    }

    @Test
    public void testDisplayLinkReindexingLogic() {
        Map<String, BlockPos> linkedModules = new HashMap<>();
        Map<Integer, String> displayLinkTexts = new HashMap<>();

        linkedModules.put("display_link_0", new BlockPos(10, 64, 10));
        displayLinkTexts.put(0, "Speed: 128 RPM");

        linkedModules.put("display_link_1", new BlockPos(10, 64, 11));
        displayLinkTexts.put(1, "Stress: 500 su");

        linkedModules.put("display_link_2", new BlockPos(10, 64, 12));
        displayLinkTexts.put(2, "Fluid: 1000 mB");

        linkedModules.remove("display_link_0");
        displayLinkTexts.remove(0);

        Map<Integer, BlockPos> currentLinks = new TreeMap<>();
        for (Map.Entry<String, BlockPos> entry : new ArrayList<>(linkedModules.entrySet())) {
            String key = entry.getKey();
            if (key.startsWith("display_link_")) {
                int idx = Integer.parseInt(key.substring("display_link_".length()));
                currentLinks.put(idx, entry.getValue());
                linkedModules.remove(key);
            }
        }

        Map<Integer, String> newTexts = new HashMap<>();
        int newIndex = 0;
        for (Map.Entry<Integer, BlockPos> entry : currentLinks.entrySet()) {
            int oldIdx = entry.getKey();
            BlockPos pos = entry.getValue();
            linkedModules.put("display_link_" + newIndex, pos);
            if (displayLinkTexts.containsKey(oldIdx)) {
                newTexts.put(newIndex, displayLinkTexts.get(oldIdx));
            }
            newIndex++;
        }
        displayLinkTexts.clear();
        displayLinkTexts.putAll(newTexts);

        assertEquals(new BlockPos(10, 64, 11), linkedModules.get("display_link_0"));
        assertEquals("Stress: 500 su", displayLinkTexts.get(0));

        assertEquals(new BlockPos(10, 64, 12), linkedModules.get("display_link_1"));
        assertEquals("Fluid: 1000 mB", displayLinkTexts.get(1));

        assertFalse(linkedModules.containsKey("display_link_2"));
        assertFalse(displayLinkTexts.containsKey(2));
    }

    @Test
    public void testHelmetAudiosetNode() {
        com.radiologistics.create.node.nodes.HelmetAudiosetNode node = new com.radiologistics.create.node.nodes.HelmetAudiosetNode("helmet_audio_1", 0, 0);
        assertEquals("helmet_audioset", node.getType());
        assertEquals(List.of("event", "stream", "loop"), node.getInputPorts());
        assertEquals(List.of("current_time", "end_time"), node.getOutputPorts());

        com.radiologistics.create.node.AlgoNode created = com.radiologistics.create.node.AlgoNode.createNode("helmet_audioset", "ha", 10, 20);
        assertNotNull(created);
        assertTrue(created instanceof com.radiologistics.create.node.nodes.HelmetAudiosetNode);

        NodeGraph graph = new NodeGraph();
        TextNode textNode = new TextNode("txt", 0, 0);
        textNode.setText("test_url");
        graph.addNode(textNode);

        final boolean[] evaluated = new boolean[1];
        com.radiologistics.create.node.nodes.HelmetAudiosetNode customNode = new com.radiologistics.create.node.nodes.HelmetAudiosetNode("ha1", 100, 0) {
            @Override
            public Object evaluate(String outputPort, Map<String, Object> inputValues, EvaluationContext context) {
                evaluated[0] = true;
                assertEquals("test_url", inputValues.get("stream"));
                return super.evaluate(outputPort, inputValues, context);
            }
        };
        graph.addNode(customNode);
        graph.addLink("txt", "value", "ha1", "stream");

        graph.evaluate(new EvaluationContext(null, null, null, graph));
        assertTrue(evaluated[0], "HelmetAudiosetNode must be evaluated as a root sink node in NodeGraph.evaluate()!");
    }

    @Test
    public void testNotNode() {
        NotNode notNode = new NotNode("not1", 0, 0);
        assertEquals("not", notNode.getType());
        assertEquals(List.of("value"), notNode.getInputPorts());
        assertEquals(List.of("result"), notNode.getOutputPorts());

        EvaluationContext ctx = new EvaluationContext(null, null, null, new NodeGraph());

        assertEquals(false, notNode.evaluate("result", Map.of("value", true), ctx));
        assertEquals(true, notNode.evaluate("result", Map.of("value", false), ctx));

        assertEquals(true, notNode.evaluate("result", Map.of("value", 0), ctx));
        assertEquals(true, notNode.evaluate("result", Map.of("value", 0.0), ctx));
        assertEquals(false, notNode.evaluate("result", Map.of("value", 1), ctx));
        assertEquals(false, notNode.evaluate("result", Map.of("value", -5.5), ctx));

        assertEquals(false, notNode.evaluate("result", Map.of("value", "true"), ctx));
        assertEquals(true, notNode.evaluate("result", Map.of("value", "false"), ctx));
        assertEquals(true, notNode.evaluate("result", Map.of("value", "0"), ctx));
        assertEquals(false, notNode.evaluate("result", Map.of("value", "1"), ctx));
        assertEquals(true, notNode.evaluate("result", Map.of("value", ""), ctx));

        com.radiologistics.create.node.AlgoNode created = com.radiologistics.create.node.AlgoNode.createNode("not", "n1", 0, 0);
        assertNotNull(created);
        assertTrue(created instanceof NotNode);

        com.radiologistics.create.node.AlgoNode createdFallback = com.radiologistics.create.node.AlgoNode.createNode("not_equal", "n2", 0, 0);
        assertNotNull(createdFallback);
        assertTrue(createdFallback instanceof NotEqualNode);
    }

    @Test
    public void testPitchClamping() {
        SoundPlayNode soundNode = new SoundPlayNode("sp", 0, 0);
        EvaluationContext ctx = new EvaluationContext(null, null, null, new NodeGraph());

        Object result = soundNode.evaluate("stream", Map.of("link", "cat.ogg", "pitch", 10.0, "volume", 1.0), ctx);
        assertNotNull(result);
        assertTrue(result.toString().contains("\"pitch\": 3.00"), "Pitch must be clamped to maximum 3.0!");

        Object resultLow = soundNode.evaluate("stream", Map.of("link", "cat.ogg", "pitch", 0.001, "volume", 1.0), ctx);
        assertNotNull(resultLow);
        assertTrue(resultLow.toString().contains("\"pitch\": 0.05"), "Pitch must be clamped to minimum 0.05!");
    }

    @Test
    public void testEqualNodeAdvanced() {
        EqualNode equal = new EqualNode("eq", 0, 0);
        EvaluationContext ctx = new EvaluationContext(null, null, null, new NodeGraph());

        assertEquals(true, equal.evaluate("result", Map.of("a", 185.0, "b", 185.0), ctx));
        assertEquals(true, equal.evaluate("result", Map.of("a", 185, "b", 185.0), ctx));
        assertEquals(true, equal.evaluate("result", Map.of("a", "185.0", "b", "185"), ctx));
        assertEquals(false, equal.evaluate("result", Map.of("a", 5.0, "b", 185.0), ctx));
        assertEquals(false, equal.evaluate("result", Map.of("a", 0.0, "b", 185.0), ctx));

        assertEquals(false, equal.evaluate("result", Map.of("a", 5.0), ctx));
        assertEquals(false, equal.evaluate("result", Map.of("b", 185.0), ctx));
        assertEquals(false, equal.evaluate("result", Map.of(), ctx));

        assertEquals(true, equal.evaluate("result", Map.of("a", true, "b", true), ctx));
        assertEquals(false, equal.evaluate("result", Map.of("a", true, "b", false), ctx));
        assertEquals(true, equal.evaluate("result", Map.of("a", "true", "b", true), ctx));

        assertEquals(true, equal.evaluate("result", Map.of("a", "hello", "b", "hello"), ctx));
        assertEquals(false, equal.evaluate("result", Map.of("a", "hello", "b", "world"), ctx));
    }

    @Test
    public void testAudioPlayOutputPortsAndCycle() {
        AudioPlayNode audioPlay = new AudioPlayNode("ap", 0, 0);
        assertEquals(List.of("current_time", "end_time"), audioPlay.getOutputPorts());

        NodeGraph graph = new NodeGraph();
        graph.addNode(audioPlay);

        EqualNode equal = new EqualNode("eq", 100, 0);
        graph.addNode(equal);

        NotNode not = new NotNode("not", 200, 0);
        graph.addNode(not);

        graph.addLink("ap", "current_time", "eq", "a");
        graph.addLink("ap", "end_time", "eq", "b");
        graph.addLink("eq", "result", "not", "value");
        graph.addLink("not", "result", "ap", "event");

        EvaluationContext ctx = new EvaluationContext(null, null, null, graph);
        assertDoesNotThrow(() -> graph.evaluate(ctx));
    }

    @Test
    public void testServoRotationNode() {
        ServoRotationNode servoNode = new ServoRotationNode("servo1", 0, 0);
        assertEquals("servo_rotation", servoNode.getType());
        assertEquals(List.of("rotation"), servoNode.getInputPorts());
        assertTrue(servoNode.getOutputPorts().isEmpty());

        assertEquals(0, servoNode.getServoIndex());
        servoNode.setServoIndex(3);
        assertEquals(3, servoNode.getServoIndex());

        net.minecraft.nbt.CompoundTag tag = servoNode.saveProperties();
        assertEquals(3, tag.getInt("servoIndex"));

        ServoRotationNode loaded = new ServoRotationNode("servo2", 10, 20);
        loaded.loadProperties(tag);
        assertEquals(3, loaded.getServoIndex());

        com.radiologistics.create.node.AlgoNode created = com.radiologistics.create.node.AlgoNode.createNode("servo_rotation", "sr", 0, 0);
        assertNotNull(created);
        assertTrue(created instanceof ServoRotationNode);

        com.radiologistics.create.node.AlgoNode alias1 = com.radiologistics.create.node.AlgoNode.createNode("servo_control", "sc", 0, 0);
        assertTrue(alias1 instanceof ServoRotationNode);
        com.radiologistics.create.node.AlgoNode alias2 = com.radiologistics.create.node.AlgoNode.createNode("servo_angle", "sa", 0, 0);
        assertTrue(alias2 instanceof ServoAngleNode);
    }

    @Test
    public void testServoAngleNode() {
        ServoAngleNode angleNode = new ServoAngleNode("servo_angle1", 0, 0);
        assertEquals("servo_angle", angleNode.getType());
        assertEquals(List.of("angle"), angleNode.getInputPorts());
        assertEquals(List.of("angle", "target"), angleNode.getOutputPorts());

        assertEquals(0, angleNode.getServoIndex());
        angleNode.setServoIndex(2);
        assertEquals(2, angleNode.getServoIndex());

        net.minecraft.nbt.CompoundTag tag = angleNode.saveProperties();
        assertEquals(2, tag.getInt("servoIndex"));

        ServoAngleNode loaded = new ServoAngleNode("servo_angle2", 10, 20);
        loaded.loadProperties(tag);
        assertEquals(2, loaded.getServoIndex());
    }

    @Test
    public void testServoRotationMutualExclusionWithAngleNode() {
        NodeGraph graph = new NodeGraph();
        ServoRotationNode rotNode = new ServoRotationNode("rot1", 0, 0);
        rotNode.setServoIndex(0);
        graph.addNode(rotNode);

        ServoAngleNode angleNode = new ServoAngleNode("angle1", 0, 0);
        angleNode.setServoIndex(0);
        graph.addNode(angleNode);

        EvaluationContext context = new EvaluationContext(null, null, null, graph);
        Object res = rotNode.evaluate("", Map.of("rotation", 1.0), context);
        assertNull(res);
    }

    @Test
    public void testDistanceNode() {
        DistanceNode distanceNode = new DistanceNode("dist1", 0, 0);
        assertEquals("distance", distanceNode.getType());
        assertEquals(List.of("x1", "y1", "z1", "x2", "y2", "z2"), distanceNode.getInputPorts());
        assertEquals(List.of("distance"), distanceNode.getOutputPorts());

        EvaluationContext ctx = new EvaluationContext(null, null, null, new NodeGraph());

        Object dist34 = distanceNode.evaluate("distance", Map.of(
                "x1", 0, "y1", 0, "z1", 0,
                "x2", 3, "y2", 4, "z2", 0
        ), ctx);
        assertEquals(5L, dist34);

        Object dist122 = distanceNode.evaluate("distance", Map.of(
                "x1", 0, "y1", 0, "z1", 0,
                "x2", 1, "y2", 2, "z2", 2
        ), ctx);
        assertEquals(3L, dist122);

        Object distDelta20 = distanceNode.evaluate("distance", Map.of(
                "x1", -10, "y1", 0, "z1", 0,
                "x2", 10, "y2", 0, "z2", 0
        ), ctx);
        assertEquals(20L, distDelta20);

        Object distAliases = distanceNode.evaluate("distance", Map.of(
                "x", 10, "y", 20, "z", 30,
                "x_end", 13, "y_end", 24, "z_end", 30
        ), ctx);
        assertEquals(5L, distAliases);

        Object distTargetAliases = distanceNode.evaluate("distance", Map.of(
                "x", 0, "y", 0, "z", 0,
                "target_x", 0, "target_y", 6, "target_z", 8
        ), ctx);
        assertEquals(10L, distTargetAliases);

        com.radiologistics.create.node.AlgoNode created = com.radiologistics.create.node.AlgoNode.createNode("distance", "d2", 10, 20);
        assertNotNull(created);
        assertTrue(created instanceof DistanceNode);
    }

    @Test
    public void testCannonBallisticsNode() {
        CannonBallisticsNode node = new CannonBallisticsNode("cbn1", 0, 0);
        assertEquals("cannon_ballistics", node.getType());
        assertEquals(0, node.getCannonIndex());
        node.setCannonIndex(2);
        assertEquals(2, node.getCannonIndex());

        net.minecraft.nbt.CompoundTag tag = node.saveProperties();
        assertEquals(2, tag.getInt("cannonIndex"));

        CannonBallisticsNode node2 = new CannonBallisticsNode("cbn2", 0, 0);
        node2.loadProperties(tag);
        assertEquals(2, node2.getCannonIndex());

        EvaluationContext ctx = new EvaluationContext(null, null, null, new NodeGraph());

        Map<String, Object> inputs = Map.of(
                "distance", 100.0,
                "dy", 0.0,
                "projectile_speed", 50.0,
                "gravity", 0.05
        );
        Object inRange = node.evaluate("in_range", inputs, ctx);
        assertEquals("true", inRange);

        Object pitchObj = node.evaluate("pitch_offset", inputs, ctx);
        assertTrue(pitchObj instanceof Number);
        double pitch = ((Number) pitchObj).doubleValue();
        assertTrue(pitch > 0.0 && pitch < 5.0, "Pitch offset should be slightly above 0, got: " + pitch);

        Object tofObj = node.evaluate("time_of_flight", inputs, ctx);
        assertTrue(tofObj instanceof Number);
        double tof = ((Number) tofObj).doubleValue();
        assertEquals(0.1, tof, 0.01, "Time of flight should be 0.1s (2 ticks at 50 blocks/tick)");

        Map<String, Object> outInputs = Map.of(
                "distance", 10000.0,
                "projectile_speed", 10.0,
                "gravity", 0.05
        );
        assertEquals("false", node.evaluate("in_range", outInputs, ctx));
        assertEquals(45.0, ((Number) node.evaluate("pitch_offset", outInputs, ctx)).doubleValue());

        com.radiologistics.create.node.AlgoNode createdNode = com.radiologistics.create.node.AlgoNode.createNode("cannon_ballistics", "cb_test", 0, 0);
        assertTrue(createdNode instanceof CannonBallisticsNode);
    }

    @Test
    public void testCannonInfoNode() {
        CannonInfoNode node = new CannonInfoNode("cin1", 0, 0);
        assertEquals("cannon_info", node.getType());
        assertEquals(0, node.getCannonIndex());
        node.setCannonIndex(1);
        assertEquals(1, node.getCannonIndex());

        net.minecraft.nbt.CompoundTag tag = node.saveProperties();
        assertEquals(1, tag.getInt("cannonIndex"));

        CannonInfoNode node2 = new CannonInfoNode("cin2", 0, 0);
        node2.loadProperties(tag);
        assertEquals(1, node2.getCannonIndex());

        assertTrue(node.getOutputPorts().contains("projectile"));
        assertTrue(node.getOutputPorts().contains("charges"));
        assertTrue(node.getOutputPorts().contains("barrel_length"));
        assertTrue(node.getOutputPorts().contains("muzzle_velocity"));
        assertTrue(node.getOutputPorts().contains("pitch"));
        assertTrue(node.getOutputPorts().contains("yaw"));

        com.radiologistics.create.node.AlgoNode created = com.radiologistics.create.node.AlgoNode.createNode("cannon_info", "ci_test", 0, 0);
        assertTrue(created instanceof CannonInfoNode);
    }

    @Test
    public void testServoBearingNode() {
        ServoBearingNode node = new ServoBearingNode("sbn1", 0, 0);
        assertEquals("servo_bearing", node.getType());
        assertEquals(0, node.getBearingIndex());
        node.setBearingIndex(3);
        assertEquals(3, node.getBearingIndex());

        net.minecraft.nbt.CompoundTag tag = node.saveProperties();
        assertEquals(3, tag.getInt("bearingIndex"));

        ServoBearingNode node2 = new ServoBearingNode("sbn2", 0, 0);
        node2.loadProperties(tag);
        assertEquals(3, node2.getBearingIndex());

        assertEquals(List.of("angle"), node.getInputPorts());
        assertEquals(List.of("angle", "target", "is_assembled"), node.getOutputPorts());

        assertEquals("0", node.evaluate("angle", java.util.Map.of(), null));
        assertEquals("0", node.evaluate("target", java.util.Map.of(), null));
        assertEquals("false", node.evaluate("is_assembled", java.util.Map.of(), null));

        com.radiologistics.create.node.AlgoNode created = com.radiologistics.create.node.AlgoNode.createNode("servo_bearing", "sb_test", 0, 0);
        assertTrue(created instanceof ServoBearingNode);
    }

    @Test
    public void testServoBearingSteppingMath() {
        float rpm16 = 16.0f;
        float rpm64 = 64.0f;
        double degPerTick16 = Math.abs(com.simibubi.create.content.kinetics.base.KineticBlockEntity.convertToAngular(rpm16));
        double degPerTick64 = Math.abs(com.simibubi.create.content.kinetics.base.KineticBlockEntity.convertToAngular(rpm64));
        assertEquals(4.8, degPerTick16, 0.001);
        assertEquals(19.2, degPerTick64, 0.001);
        assertEquals(4.0, degPerTick64 / degPerTick16, 0.001);

        java.util.function.BiFunction<Double, Double, Double> calcDiff = (target, current) -> {
            double d = target - current;
            return (d % 360.0 + 540.0) % 360.0 - 180.0;
        };

        assertEquals(-20.0, calcDiff.apply(350.0, 10.0), 0.0001);
        assertEquals(20.0, calcDiff.apply(10.0, 350.0), 0.0001);
        assertEquals(90.0, calcDiff.apply(90.0, 0.0), 0.0001);
        assertEquals(-90.0, calcDiff.apply(270.0, 0.0), 0.0001);
        assertEquals(0.0, calcDiff.apply(355.0, -5.0), 0.0001);

        double largeAngle1 = 100000.0;
        double normalizedLarge1 = (largeAngle1 % 360.0 + 360.0) % 360.0;
        assertEquals(280.0, normalizedLarge1, 0.0001);
        assertEquals(-80.0, calcDiff.apply(normalizedLarge1, 0.0), 0.0001);

        double largeAngle2 = -50000.0;
        double normalizedLarge2 = (largeAngle2 % 360.0 + 360.0) % 360.0;
        assertEquals(40.0, normalizedLarge2, 0.0001);
        assertEquals(40.0, calcDiff.apply(normalizedLarge2, 0.0), 0.0001);

        java.util.function.Function<Double, Double> wrapTo180 = deg -> (deg % 360.0 + 540.0) % 360.0 - 180.0;
        assertEquals(0.0, wrapTo180.apply(0.0), 0.0001);
        assertEquals(90.0, wrapTo180.apply(90.0), 0.0001);
        assertEquals(-90.0, wrapTo180.apply(270.0), 0.0001);
        assertEquals(-1.0, wrapTo180.apply(359.0), 0.0001);
        assertEquals(2.0, wrapTo180.apply(362.0), 0.0001);
        assertEquals(-80.0, wrapTo180.apply(100000.0), 0.0001);
        double radValue = Math.toRadians(wrapTo180.apply(100000.0));
        assertTrue(radValue >= -Math.PI && radValue <= Math.PI);
    }

    @Test
    public void testCannonRotNodeIndex() {
        CannonRotNode node = new CannonRotNode("crn1", 0, 0);
        assertEquals(0, node.getCannonIndex());
        node.setCannonIndex(5);
        assertEquals(5, node.getCannonIndex());

        net.minecraft.nbt.CompoundTag tag = node.saveProperties();
        assertEquals(5, tag.getInt("cannonIndex"));

        CannonRotNode node2 = new CannonRotNode("crn2", 0, 0);
        node2.loadProperties(tag);
        assertEquals(5, node2.getCannonIndex());
    }

    @Test
    public void testServoBearingRootEvaluation() {
        NodeGraph graph = new NodeGraph();
        com.radiologistics.create.node.nodes.NumberNode numNode = new com.radiologistics.create.node.nodes.NumberNode("num1", 0, 0);
        numNode.setValue(90.0);
        graph.addNode(numNode);

        final boolean[] evaluated = new boolean[]{false};
        ServoBearingNode bearingNode = new ServoBearingNode("sb1", 0, 0) {
            @Override
            public Object evaluate(String outputPort, Map<String, Object> inputValues, EvaluationContext context) {
                evaluated[0] = true;
                assertEquals(90.0, ((Number) inputValues.get("angle")).doubleValue(), 0.001);
                return super.evaluate(outputPort, inputValues, context);
            }
        };
        graph.addNode(bearingNode);
        graph.addLink("num1", "value", "sb1", "angle");

        EvaluationContext context = new EvaluationContext(null, null, null, graph);
        graph.evaluate(context);

        assertTrue(evaluated[0], "ServoBearingNode should be evaluated as a root/terminal node in NodeGraph.evaluate()");
    }

    @Test
    public void testLinkInputNodeFrequencyColors() {
        LinkInputNode lin = new LinkInputNode("lin1", 0, 0);
        assertEquals(-1, lin.getFreqColor1());
        assertEquals(-1, lin.getFreqColor2());

        lin.setFreq1("minecraft:leather_chestplate");
        lin.setFreqColor1(0xFF0000);
        lin.setFreq2("minecraft:leather_boots");
        lin.setFreqColor2(0x00FF00);

        net.minecraft.nbt.CompoundTag tag = lin.saveProperties();
        assertEquals(0xFF0000, tag.getInt("freqColor1"));
        assertEquals(0x00FF00, tag.getInt("freqColor2"));

        LinkInputNode linLoaded = new LinkInputNode("lin2", 0, 0);
        linLoaded.loadProperties(tag);
        assertEquals("minecraft:leather_chestplate", linLoaded.getFreq1());
        assertEquals(0xFF0000, linLoaded.getFreqColor1());
        assertEquals("minecraft:leather_boots", linLoaded.getFreq2());
        assertEquals(0x00FF00, linLoaded.getFreqColor2());
    }

    @Test
    public void testLinkOutputNodeFrequencyColors() {
        LinkOutputNode lon = new LinkOutputNode("lon1", 0, 0);
        assertEquals(-1, lon.getFreqColor1());
        assertEquals(-1, lon.getFreqColor2());

        lon.setFreq1("minecraft:leather_helmet");
        lon.setFreqColor1(0x123456);
        lon.setFreq2("minecraft:leather_leggings");
        lon.setFreqColor2(0x654321);

        net.minecraft.nbt.CompoundTag tag = lon.saveProperties();
        assertEquals(0x123456, tag.getInt("freqColor1"));
        assertEquals(0x654321, tag.getInt("freqColor2"));

        LinkOutputNode lonLoaded = new LinkOutputNode("lon2", 0, 0);
        lonLoaded.loadProperties(tag);
        assertEquals("minecraft:leather_helmet", lonLoaded.getFreq1());
        assertEquals(0x123456, lonLoaded.getFreqColor1());
        assertEquals("minecraft:leather_leggings", lonLoaded.getFreq2());
        assertEquals(0x654321, lonLoaded.getFreqColor2());
    }

    @Test
    public void testNodePortDocsCoverage() {
        String[] types = {
            "signal", "comment", "bool", "number", "text", "equal", "not", "not_equal",
            "greater_than", "less_than", "add", "subtract", "multiply", "divide", "if",
            "or", "and", "floor", "sqrt", "square", "atan2", "invert", "abs", "cos",
            "sin", "tan", "ctg", "active_target", "custom_target", "detected_objects",
            "redstone_output", "link_input", "link_output", "variable", "set_variable",
            "gyroscope", "gyroscope_position", "gyroscope_target", "pid", "antenna_output", "jammer", "random",
            "degree_vector", "bool_viewer", "number_viewer", "text_viewer", "display_link",
            "text_split", "text_join", "text_speak", "sound_play", "microphone", "audio_play",
            "helmet_pos", "helmet_rotation", "helmet_audioset", "helmet_audio", "gizmos_2d",
            "gizmos_3d", "gizmos_combine", "gizmos_view", "helmet_screen", "camera", "screen",
            "display_board", "color_rgb", "shape", "pos_to_rot", "rot_to_pos", "distance",
            "cannon_rot", "cannon_info", "cannon_ballistics", "servo_bearing", "get_list",
            "set_list", "custom", "camera_screen", "servo_rotation", "servo_control", "servo_angle"
        };

        String[] langs = {"uk_ua", "en_us", "ru_ru"};

        for (String lang : langs) {
            for (String type : types) {
                com.radiologistics.create.node.AlgoNode node = com.radiologistics.create.node.AlgoNode.createNode(type, "test_" + type, 0, 0);
                assertNotNull(node, "Node type must create instance: " + type);

                for (String inPort : node.getInputPorts()) {
                    com.radiologistics.create.node.NodePortDocs.PortDoc doc =
                        com.radiologistics.create.node.NodePortDocs.getDoc(node.getType(), inPort, false, lang);
                    assertNotNull(doc, "Input port doc must not be null for " + type + ":" + inPort + " in " + lang);
                    assertFalse(doc.displayName().isEmpty(), "Display name must not be empty for in:" + type + ":" + inPort + " in " + lang);
                    assertFalse(doc.dataType().isEmpty(), "Data type must not be empty for in:" + type + ":" + inPort + " in " + lang);
                    assertFalse(doc.description().isEmpty(), "Description must not be empty for in:" + type + ":" + inPort + " in " + lang);
                }

                for (String outPort : node.getOutputPorts()) {
                    com.radiologistics.create.node.NodePortDocs.PortDoc doc =
                        com.radiologistics.create.node.NodePortDocs.getDoc(node.getType(), outPort, true, lang);
                    assertNotNull(doc, "Output port doc must not be null for " + type + ":" + outPort + " in " + lang);
                    assertFalse(doc.displayName().isEmpty(), "Display name must not be empty for out:" + type + ":" + outPort + " in " + lang);
                    assertFalse(doc.dataType().isEmpty(), "Data type must not be empty for out:" + type + ":" + outPort + " in " + lang);
                    assertFalse(doc.description().isEmpty(), "Description must not be empty for out:" + type + ":" + outPort + " in " + lang);
                }
            }
        }
    }

    @Test
    public void testNodePonderDocsCoverage() {
        String[] types = {
            "signal", "comment", "bool", "number", "text", "equal", "not", "not_equal",
            "greater_than", "less_than", "add", "subtract", "multiply", "divide", "if",
            "or", "and", "floor", "sqrt", "square", "atan2", "invert", "abs", "cos",
            "sin", "tan", "ctg", "active_target", "custom_target", "detected_objects",
            "redstone_output", "link_input", "link_output", "variable", "set_variable",
            "gyroscope", "gyroscope_position", "gyroscope_target", "pid", "antenna_output", "jammer", "random",
            "degree_vector", "bool_viewer", "number_viewer", "text_viewer", "display_link",
            "text_split", "text_join", "text_speak", "sound_play", "microphone", "audio_play",
            "helmet_pos", "helmet_rotation", "helmet_audioset", "helmet_audio", "gizmos_2d",
            "gizmos_3d", "gizmos_combine", "gizmos_view", "helmet_screen", "camera", "screen",
            "display_board", "color_rgb", "shape", "pos_to_rot", "rot_to_pos", "distance",
            "cannon_rot", "cannon_info", "cannon_ballistics", "servo_bearing", "get_list",
            "set_list", "custom", "camera_screen", "servo_rotation", "servo_control", "servo_angle"
        };

        String[] langs = {"uk_ua", "en_us", "ru_ru"};

        for (String lang : langs) {
            for (String type : types) {
                com.radiologistics.create.node.NodePonderDocs.PonderDoc doc =
                    com.radiologistics.create.node.NodePonderDocs.getDoc(type, lang);
                assertNotNull(doc, "PonderDoc must not be null for " + type + " in " + lang);
                assertNotNull(doc.overview(), "Overview must not be null for " + type + " in " + lang);
                assertFalse(doc.overview().isEmpty(), "Overview must not be empty for " + type + " in " + lang);

                assertNotNull(doc.connections(), "Connections must not be null for " + type + " in " + lang);
                assertFalse(doc.connections().isEmpty(), "Connections must not be empty for " + type + " in " + lang);

                assertNotNull(doc.action(), "Action must not be null for " + type + " in " + lang);
                assertFalse(doc.action().isEmpty(), "Action must not be empty for " + type + " in " + lang);

                assertNotNull(doc.application(), "Application must not be null for " + type + " in " + lang);
                assertFalse(doc.application().isEmpty(), "Application must not be empty for " + type + " in " + lang);
            }
        }
    }

    @Test
    public void testPonderPortsAccuracy() {
        String[] types = {
            "signal", "bool", "number", "text", "equal", "not", "not_equal",
            "greater_than", "less_than", "add", "subtract", "multiply", "divide", "if",
            "or", "and", "floor", "sqrt", "square", "atan2", "invert", "abs", "cos",
            "sin", "tan", "ctg", "active_target", "custom_target", "detected_objects",
            "redstone_output", "link_input", "link_output", "variable", "set_variable",
            "gyroscope", "gyroscope_position", "gyroscope_target", "pid", "antenna_output", "jammer", "random",
            "degree_vector", "bool_viewer", "number_viewer", "text_viewer", "display_link",
            "text_split", "text_join", "text_speak", "sound_play", "microphone", "audio_play",
            "helmet_pos", "helmet_rotation", "helmet_audioset", "gizmos_2d",
            "gizmos_3d", "gizmos_combine", "gizmos_view", "helmet_screen", "camera", "screen",
            "display_board", "color_rgb", "shape", "pos_to_rot", "rot_to_pos", "distance",
            "cannon_rot", "cannon_info", "cannon_ballistics", "servo_bearing", "get_list",
            "set_list", "camera_screen", "servo_rotation", "servo_angle"
        };

        for (String type : types) {
            com.radiologistics.create.node.AlgoNode node = com.radiologistics.create.node.AlgoNode.createNode(type, "test_" + type, 0, 0);
            assertNotNull(node, "Node must instantiate: " + type);
            List<String> actualPorts = new ArrayList<>();
            actualPorts.addAll(node.getInputPorts());
            actualPorts.addAll(node.getOutputPorts());

            com.radiologistics.create.node.NodePonderDocs.PonderDoc doc =
                com.radiologistics.create.node.NodePonderDocs.getDoc(type, "uk_ua");

            java.util.regex.Matcher m = java.util.regex.Pattern.compile("'([a-zA-Z0-9_]+)'").matcher(doc.connections());
            while (m.find()) {
                String p = m.group(1);
                assertTrue(actualPorts.contains(p), "Ponder mentioned non-existent port '" + p + "' for node " + type + "! Actual: " + actualPorts);
            }
        }
    }

    @Test
    public void testDedicatedServerDistSafety() throws java.io.IOException {
        java.io.File srcDir = new java.io.File("src/main/java/com/radiologistics/create");
        assertTrue(srcDir.exists(), "Source directory must exist");

        List<String> violations = new ArrayList<>();
        java.nio.file.Files.walk(srcDir.toPath()).filter(p -> p.toString().endsWith(".java")).forEach(path -> {
            String strPath = path.toString().replace('\\', '/');
            if (strPath.contains("/gui/") ||
                strPath.contains("/ponder/") ||
                strPath.contains("ClientRegistrationHandler.java") ||
                strPath.contains("ClientOnlyHandler.java") ||
                strPath.contains("ClientAudioPlayer.java") ||
                strPath.contains("ClientConfigsMixin.java") ||
                strPath.contains("ClientHelper.java") ||
                strPath.endsWith("Renderer.java") ||
                strPath.endsWith("Visual.java")) {
                return;
            }

            try {
                List<String> lines = java.nio.file.Files.readAllLines(path);
                for (int i = 0; i < lines.size(); i++) {
                    String line = lines.get(i);
                    if (line.contains("net.minecraft.client.") ||
                        line.contains("Minecraft.getInstance()") ||
                        line.matches(".*\\bLocalPlayer\\b.*")) {
                        violations.add(strPath + ":" + (i + 1) + " -> " + line.trim());
                    }
                }
            } catch (java.io.IOException e) {
                throw new RuntimeException(e);
            }
        });

        assertTrue(violations.isEmpty(), "Client-only classes leaked into server/common code:\n" + String.join("\n", violations));
    }

    @Test
    public void testCustomNodeStringSupport() {
        com.radiologistics.create.node.nodes.CustomNode node = new com.radiologistics.create.node.nodes.CustomNode("c1", 0, 0);
        node.setSchema(
                List.of("in_str", "num"),
                List.of("out_str", "upper_str", "str_len", "concat", "is_match"),
                "String greeting = \"Hello, \" + in_str;\n" +
                "out_str = greeting;\n" +
                "upper_str = upper(in_str);\n" +
                "str_len = len(in_str);\n" +
                "concat = in_str + \": \" + num;\n" +
                "if (in_str == \"test\") {\n" +
                "    is_match = 1;\n" +
                "} else {\n" +
                "    is_match = 0;\n" +
                "}"
        );

        Map<String, Object> inputs = new HashMap<>();
        inputs.put("in_str", "test");
        inputs.put("num", 42);

        EvaluationContext ctx = new EvaluationContext(null, null, null, null);
        assertEquals("Hello, test", node.evaluate("out_str", inputs, ctx));
        assertEquals("TEST", node.evaluate("upper_str", inputs, ctx));
        assertEquals(4L, node.evaluate("str_len", inputs, ctx));
        assertEquals("test: 42", node.evaluate("concat", inputs, ctx));
        assertEquals(1L, node.evaluate("is_match", inputs, ctx));
    }

    @Test
    public void testCustomNodeInGraphWithStringFlow() {
        NodeGraph graph = new NodeGraph();
        TextNode textNode = new TextNode("txt", 0, 0);
        textNode.setText("Rocket");
        graph.addNode(textNode);

        com.radiologistics.create.node.nodes.CustomNode customNode = new com.radiologistics.create.node.nodes.CustomNode("cust", 100, 0);
        customNode.setSchema(
                List.of("name"),
                List.of("status"),
                "status = \"Launch \" + name;"
        );
        graph.addNode(customNode);
        graph.addLink("txt", "value", "cust", "name");

        EvaluationContext ctx = new EvaluationContext(null, null, null, graph);
        Object res = graph.evaluateInput("cust", "status", ctx);
        assertEquals("Launch Rocket", customNode.evaluate("status", Map.of("name", graph.evaluateInput("cust", "name", ctx)), ctx));
    }

    @Test
    public void testGyroscopeLegacyPortCanonicalizationInGraph() {
        NodeGraph graph = new NodeGraph();
        com.radiologistics.create.node.nodes.GyroscopeNode gyro =
                new com.radiologistics.create.node.nodes.GyroscopeNode("gyro1", 0, 0);
        com.radiologistics.create.node.nodes.AddNode addNode =
                new com.radiologistics.create.node.nodes.AddNode("add1", 200, 0);
        graph.addNode(gyro);
        graph.addNode(addNode);

        graph.addLink("gyro1", "pitch_x", "add1", "a");
        assertEquals(1, graph.getLinks().size());
        assertEquals("Pitch", graph.getLinks().get(0).fromPort());

        graph.removeLink("gyro1", "pitch", "add1", "a");
        assertTrue(graph.getLinks().isEmpty());

        net.minecraft.nbt.CompoundTag root = graph.toNBT();
        net.minecraft.nbt.ListTag legacyLinks = new net.minecraft.nbt.ListTag();
        legacyLinks.add(new NodeGraph.NodeLink("gyro1", "pitch_z", "add1", "a").toNBT());
        root.put("links", legacyLinks);

        NodeGraph reloaded = new NodeGraph();
        reloaded.loadNBT(root);
        assertEquals(1, reloaded.getLinks().size());
        assertEquals("Roll", reloaded.getLinks().get(0).fromPort());
        assertEquals("Yaw", com.radiologistics.create.node.nodes.GyroscopeNode.canonicalizePort("yaw"));
    }

    public static final class TestSablePose {
        private final org.joml.Vector3d position;
        private final org.joml.Quaterniond orientation;
        private final org.joml.Vector3d rotationPoint;

        public TestSablePose(org.joml.Vector3d position, org.joml.Quaterniond orientation, org.joml.Vector3d rotationPoint) {
            this.position = position;
            this.orientation = orientation;
            this.rotationPoint = rotationPoint;
        }

        public net.minecraft.world.phys.Vec3 transformPosition(net.minecraft.world.phys.Vec3 v) {
            org.joml.Vector3d p = new org.joml.Vector3d(v.x, v.y, v.z).sub(rotationPoint);
            orientation.transform(p).add(position);
            return new net.minecraft.world.phys.Vec3(p.x, p.y, p.z);
        }

        public net.minecraft.world.phys.Vec3 transformPositionInverse(net.minecraft.world.phys.Vec3 v) {
            org.joml.Vector3d p = new org.joml.Vector3d(v.x, v.y, v.z).sub(position);
            orientation.transformInverse(p).add(rotationPoint);
            return new net.minecraft.world.phys.Vec3(p.x, p.y, p.z);
        }
    }

    @Test
    public void testSableSubLevelRayHitProjectionAndLocalRay() {
        TestSablePose pose = new TestSablePose(
                new org.joml.Vector3d(100.5, 70.5, -200.5),
                new org.joml.Quaterniond().rotationY(Math.toRadians(90.0)),
                new org.joml.Vector3d(20481032.5, 128.5, 20481029.5)
        );

        BlockPos sensorPlotPos = new BlockPos(20481032, 128, 20481029);
        BlockPos targetPlotPos = new BlockPos(20481032, 128, 20481028);

        net.minecraft.world.level.block.state.BlockState airState = org.mockito.Mockito.mock(net.minecraft.world.level.block.state.BlockState.class);
        org.mockito.Mockito.when(airState.isAir()).thenReturn(true);

        net.minecraft.world.level.block.state.BlockState solidState = org.mockito.Mockito.mock(net.minecraft.world.level.block.state.BlockState.class);
        org.mockito.Mockito.when(solidState.isAir()).thenReturn(false);
        org.mockito.Mockito.when(solidState.getShape(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(net.minecraft.world.phys.shapes.Shapes.block());

        net.minecraft.world.level.Level storageLevel = org.mockito.Mockito.mock(net.minecraft.world.level.Level.class);
        org.mockito.Mockito.when(storageLevel.getBlockState(org.mockito.ArgumentMatchers.any(BlockPos.class)))
                .thenAnswer(inv -> {
                    BlockPos p = inv.getArgument(0);
                    return targetPlotPos.equals(p) ? solidState : airState;
                });
        org.mockito.Mockito.when(storageLevel.clipWithInteractionOverride(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any()))
                .thenAnswer(inv -> {
                    net.minecraft.world.phys.Vec3 from = inv.getArgument(0);
                    net.minecraft.world.phys.Vec3 to = inv.getArgument(1);
                    BlockPos pos = inv.getArgument(2);
                    net.minecraft.world.phys.shapes.VoxelShape shape = inv.getArgument(3);
                    return shape.clip(from, to, pos);
                });

        net.minecraft.world.phys.Vec3 worldStart = new net.minecraft.world.phys.Vec3(90.0, 70.5, -200.5);
        net.minecraft.world.phys.Vec3 worldEnd = new net.minecraft.world.phys.Vec3(120.0, 70.5, -200.5);
        net.minecraft.world.phys.AABB subWorldBounds = new net.minecraft.world.phys.AABB(95.0, 68.0, -205.0, 105.0, 73.0, -195.0);

        com.radiologistics.create.compat.SableIntegrationHelper.SubLevelRayHit hit =
                com.radiologistics.create.compat.SableIntegrationHelper.clipSingleSubLevel(
                        pose, storageLevel, subWorldBounds, worldStart, worldEnd, sensorPlotPos, pos -> true);

        assertNotNull(hit);
        assertEquals(targetPlotPos, hit.localPos());
        assertEquals(new BlockPos(99, 70, -201), hit.worldPos());
        assertEquals(9.0, hit.distance(), 0.01);

        net.minecraft.world.phys.Vec3[] projectedRay = com.radiologistics.create.compat.SableIntegrationHelper.projectRayWithPoses(
                java.util.List.of(pose),
                new net.minecraft.world.phys.Vec3(20481032.5, 128.5, 20481028.99),
                new net.minecraft.world.phys.Vec3(0.0, 0.0, -1.0),
                500.0);
        assertNotNull(projectedRay);
        assertEquals(99.99, projectedRay[0].x, 0.01);
        assertEquals(70.5, projectedRay[0].y, 0.01);
        assertEquals(-200.5, projectedRay[0].z, 0.01);
        assertEquals(99.99 - 500.0, projectedRay[1].x, 0.01);
        assertEquals(-200.5, projectedRay[1].z, 0.01);
    }

}

