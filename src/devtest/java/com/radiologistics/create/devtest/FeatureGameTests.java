package com.radiologistics.create.devtest;

import com.radiologistics.create.Radiologistics;
import com.radiologistics.create.block.AntennaBlock;
import com.radiologistics.create.block.GyroscopeSensorBlock;
import com.radiologistics.create.block.MainComputerBlockEntity;
import com.radiologistics.create.block.ScreenBlock;
import com.radiologistics.create.block.ScreenBlockEntity;
import com.radiologistics.create.link.ScreenGroups;
import com.radiologistics.create.block.ServoMotorBlockEntity;
import com.radiologistics.create.block.SmartOpticalSensorBlock;
import com.radiologistics.create.link.LinkRequests;
import com.radiologistics.create.link.ModuleLink;
import com.radiologistics.create.link.ModuleLinker;
import com.radiologistics.create.link.PortSocket;
import com.radiologistics.create.node.AlgoNode;
import com.radiologistics.create.node.EvaluationContext;
import com.radiologistics.create.node.NodeGraph;
import com.radiologistics.create.node.NodePonderDocs;
import com.radiologistics.create.node.SchemeExamples;
import com.radiologistics.create.node.nodes.DisplayBoardNode;
import com.radiologistics.create.node.nodes.GyroscopeNode;
import com.radiologistics.create.registry.ModBlocks;
import com.radiologistics.create.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.InputStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;

@GameTestHolder("radiologistics")
@PrefixGameTestTemplate(false)
public final class FeatureGameTests {
    private FeatureGameTests() {
    }

    static final class Check {
        final List<String> failures = new ArrayList<>();
        int passed;

        void that(boolean condition, String what) {
            if (condition) {
                passed++;
                FlightRecorder.LOG.info("[features] ok   {}", what);
            } else {
                failures.add(what);
                FlightRecorder.LOG.error("[features] FAIL {}", what);
            }
        }
    }

    static MainComputerBlockEntity computer(ServerLevel level, BlockPos pos) {
        level.setBlock(pos, ModBlocks.MAIN_COMPUTER.get().defaultBlockState(), 3);
        return (MainComputerBlockEntity) Objects.requireNonNull(level.getBlockEntity(pos));
    }

    static boolean radioLink(ServerLevel level, MainComputerBlockEntity computer, BlockPos module) {
        for (BlockPos pos : List.of(module, computer.getBlockPos())) {
            BlockState state = level.getBlockState(pos);
            if (PortSocket.supportsTube(state) && !PortSocket.hasTube(state)) level.setBlock(pos, state.setValue(PortSocket.TUBE, true), 3);
        }
        return ModuleLinker.connect(level, computer, module, ModuleLink.radio(), null);
    }

    private static BlockState screen(Direction facing) {
        return ModBlocks.TRANSPARENT_SCREEN.get().defaultBlockState().setValue(ScreenBlock.FACING, facing);
    }

    private static boolean joined(ServerLevel level, BlockPos main, int width, int height) {
        Direction left = ScreenGroups.right(level.getBlockState(main)).getOpposite();
        int mains = 0;
        for (int i = 0; i < width; i++) {
            for (int up = 0; up < height; up++) {
                BlockPos pos = main.relative(left, i).above(up);
                if (!ScreenGroups.targetOf(level, pos).equals(main) || !ScreenGroups.fits(level, pos)) return false;
                if (ModuleLinker.isLinkTarget(level, pos)) mains++;
            }
        }
        return mains == 1 && ScreenGroups.width(level, main) == width && ScreenGroups.height(level, main) == height;
    }

    private static void give(Player player, net.minecraft.world.level.ItemLike item, int count) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, count));
    }

    private static int dropped(ServerLevel level, BlockPos pos, net.minecraft.world.item.Item item) {
        return level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(3.0)).stream()
            .filter(e -> e.getItem().is(item)).mapToInt(e -> e.getItem().getCount()).sum();
    }

    private static Runnable[] screens(ServerLevel level, Check check, BlockPos o, Player player) {
        int[][] sizes = {{2, 1}, {1, 2}, {2, 2}, {3, 2}, {3, 3}};
        int x = 0;
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            List<String> wrong = new ArrayList<>();
            for (int[] size : sizes) {
                BlockPos corner = o.offset(x, 0, 0);
                List<BlockPos> cells = new ArrayList<>();
                Direction left = facing.getCounterClockWise();
                BlockPos main = corner.relative(left, left.getAxisDirection() == Direction.AxisDirection.NEGATIVE ? 2 : 0);
                for (int i = 0; i < size[0]; i++) {
                    for (int up = 0; up < size[1]; up++) cells.add(main.relative(left, i).above(up));
                }
                java.util.Collections.shuffle(cells, new java.util.Random(x));
                for (BlockPos cell : cells) level.setBlock(cell, screen(facing), 3);
                if (!joined(level, main, size[0], size[1])) wrong.add(size[0] + "x" + size[1]);
                for (BlockPos cell : cells) level.setBlock(cell, Blocks.AIR.defaultBlockState(), 3);
            }
            check.that(wrong.isEmpty(), "screens facing " + facing + " join into 2x1, 1x2, 2x2, 3x2 and 3x3 " + wrong);
        }

        BlockPos computerPos = o.offset(2, 0, 4);
        player.moveTo(o.getX() + 2.5, o.getY(), o.getZ() + 5.5);
        MainComputerBlockEntity computer = computer(level, computerPos);
        BlockPos first = o.offset(1, 0, 0);
        level.setBlock(first, screen(Direction.NORTH), 3);
        give(player, ModItems.WIRE.get(), 64);
        LinkRequests.handle(player, InteractionHand.MAIN_HAND, computerPos, first, List.of());
        ModuleLink cable = computer.getPhysicalLinks().get(first);
        check.that(cable != null && cable.isCable(), "a single screen takes a cable");
        give(player, ModItems.TRANSPARENT_SCREEN.get(), 64);
        player.setYRot(90);
        BlockHitResult side = new BlockHitResult(Vec3.atCenterOf(first).add(0.5, 0, 0), Direction.EAST, first, false);
        player.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(player, InteractionHand.MAIN_HAND, side));
        BlockPos main = first.east();
        check.that(joined(level, main, 2, 1), "a screen placed by hand against the side joins and faces the same way");
        ModuleLink moved = computer.getPhysicalLinks().get(main);
        check.that(moved != null && moved.isCable() && moved.cableItems() == cable.cableItems() && computer.getScreens().equals(List.of(main))
            && main.equals(computer.getModulePos("screen_0")), "the cable follows the main screen (" + computer.getPhysicalLinks() + ")");
        for (int up = 0; up < 3; up++) {
            for (int i = 0; i < 3; i++) {
                BlockPos cell = main.west(i).above(up);
                if (!(level.getBlockState(cell).getBlock() instanceof ScreenBlock)) level.setBlock(cell, screen(Direction.NORTH), 3);
            }
        }
        check.that(joined(level, main, 3, 3) && computer.getScreens().equals(List.of(main)), "the wall grows to 3x3 and stays one linked screen");
        check.that(dropped(level, main, ModItems.WIRE.get()) == 0, "no cable falls out while the wall grows");
        LinkRequests.handle(player, InteractionHand.MAIN_HAND, computerPos, main.west().above(), List.of());
        check.that(computer.getScreens().equals(List.of(main)), "the scheme still sees one screen");
        String gizmos = "[{\"type\":\"2d\",\"shape\":\"text\",\"x\":50,\"y\":50,\"text\":\"WALL\"}]";
        add(computer.getGraph(), "text", "picture");
        ((com.radiologistics.create.node.nodes.TextNode) computer.getGraph().getNodes().get("picture")).setText(gizmos);
        add(computer.getGraph(), "screen", "show");
        computer.getGraph().addLink("picture", "value", "show", "gizmos");

        BlockPos radioPos = o.offset(12, 0, 4);
        MainComputerBlockEntity radio = computer(level, radioPos);
        BlockPos right = o.offset(11, 0, 0);
        level.setBlock(right, screen(Direction.NORTH), 3);
        level.setBlock(right.above(), screen(Direction.NORTH), 3);
        clickWithTube(level, player, right.above());
        check.that(PortSocket.hasTube(level.getBlockState(right)) && !PortSocket.hasTube(level.getBlockState(right.above())), "a tube clicked on any block goes into the main one");
        check.that(radioLink(level, radio, right), "a joined screen links by radio");
        level.setBlock(right.east(), screen(Direction.NORTH), 3);
        level.setBlock(right.east().above(), screen(Direction.NORTH), 3);
        BlockPos radioMain = right.east();

        BlockPos leftPos = o.offset(20, 0, 4);
        MainComputerBlockEntity one = computer(level, leftPos);
        MainComputerBlockEntity two = computer(level, leftPos.east(2));
        BlockPos a = o.offset(20, 0, 0);
        BlockPos b = a.east(2);
        level.setBlock(a, screen(Direction.NORTH), 3);
        level.setBlock(b, screen(Direction.NORTH), 3);
        ModuleLinker.connect(level, one, a, ModuleLink.cable(0, List.of(), 3), null);
        check.that(radioLink(level, two, b), "the second screen links to its own computer");
        level.setBlock(a.east(), screen(Direction.NORTH), 3);
        check.that(joined(level, b, 3, 1) && one.getScreens().isEmpty() && two.getScreens().equals(List.of(b)), "two linked screens that meet keep one link, the one of the main screen");

        int[] dropsExpected = new int[1];
        return new Runnable[] {() -> {
            check.that(dropped(level, b, ModItems.WIRE.get()) == 3, "the other cable drops as items (" + dropped(level, b, ModItems.WIRE.get()) + ")");
            check.that(level.getBlockEntity(main) instanceof ScreenBlockEntity s && gizmos.equals(s.getGizmosJson()), "the picture goes to the main screen of the wall");
            check.that(joined(level, radioMain, 2, 2) && PortSocket.hasTube(level.getBlockState(radioMain)) && radio.getScreens().equals(List.of(radioMain))
                && !radio.getPhysicalLink(radioMain).isCable(), "the tube and the radio link follow the main screen (" + radio.getPhysicalLinks() + ")");
            com.radiologistics.create.block.WrenchHelper.rotateBlock(level.getBlockState(radioMain.above()), level, radioMain.above());
            check.that(level.getBlockState(right).getValue(ScreenBlock.FACING) == Direction.SOUTH && joined(level, right, 2, 2) && radio.getScreens().equals(List.of(right))
                && PortSocket.hasTube(level.getBlockState(right)), "a wrench turns the whole joined screen around and keeps its link (" + radio.getPhysicalLinks() + ")");
            level.destroyBlock(main.west().above(), false);
            check.that(joined(level, main, 3, 1) && computer.getScreens().equals(List.of(main)), "without its middle block the wall splits, and the bottom row keeps the cable");
            level.setBlock(main.west().above(), screen(Direction.NORTH), 3);
            check.that(joined(level, main, 3, 3) && computer.getScreens().equals(List.of(main)), "the wall joins again");
        }, () -> {
            check.that(radio.getScreens().equals(List.of(right)), "the radio link of the turned screen stays (" + radio.getPhysicalLinks() + ")");
            check.that(level.getBlockEntity(main) instanceof ScreenBlockEntity s && gizmos.equals(s.getGizmosJson()), "the wall still shows its picture");
            int items = computer.getPhysicalLink(main).cableItems();
            level.destroyBlock(main, false);
            dropsExpected[0] = items;
            check.that(joined(level, main.west(), 2, 3) && joined(level, main.above(), 1, 2), "the rest of the wall joins into smaller screens");
        }, () -> {
            int found = dropped(level, main, ModItems.WIRE.get());
            check.that(computer.getScreens().isEmpty() && found == dropsExpected[0], "breaking the main block unplugs the cable and drops it (" + found + " of " + dropsExpected[0] + ")");
        }};
    }

    private static AlgoNode add(NodeGraph graph, String type, String id) {
        AlgoNode node = AlgoNode.createNode(type, id, 0, 0);
        graph.addNode(node);
        return node;
    }

    private static void clickWithTube(ServerLevel level, Player player, BlockPos pos) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.VACUUM_TUBE.get(), 4));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        PortSocket.onRightClickBlock(new PlayerInteractEvent.RightClickBlock(player, InteractionHand.MAIN_HAND, pos, hit));
    }

    private static Object field(Object owner, String name) {
        try {
            Field f = owner.getClass().getDeclaredField(name);
            f.setAccessible(true);
            return f.get(owner);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private static List<String> nodeTypes() {
        try {
            Field f = NodePonderDocs.class.getDeclaredField("DOCS_EN");
            f.setAccessible(true);
            return new ArrayList<>(new TreeSet<>(((Map<String, ?>) f.get(null)).keySet()));
        } catch (ReflectiveOperationException e) {
            return List.of();
        }
    }

    private static CompoundTag scheme(String id) throws Exception {
        try (InputStream in = Radiologistics.class.getResourceAsStream("/assets/radiologistics/" + SchemeExamples.resourcePath(id))) {
            if (in != null) return TagParser.parseTag(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
        return ExampleSchemes.build(id);
    }

    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void features(GameTestHelper helper) {
        if (!FlightGameTests.scenario().equals("features")) {
            helper.succeed();
            return;
        }
        ServerLevel level = helper.getLevel();
        FlightGameTests.forceArea(level, 300 - 8, 300 - 8, 300 + 160, 300 + 16);
        awaitEntities(helper, level, 600);
    }

    private static void awaitEntities(GameTestHelper helper, ServerLevel level, int ticksLeft) {
        boolean loaded = true;
        for (int x = 300 - 8; x <= 300 + 160; x += 16) {
            loaded &= level.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(new BlockPos(x, 0, 300 - 8)))
                && level.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(new BlockPos(x, 0, 300 + 16)));
        }
        if (loaded) {
            com.mojang.logging.LogUtils.getLogger().info("[features] entity sections ready with {} ticks left", ticksLeft);
            runFeatures(helper, level);
            return;
        }
        if (ticksLeft <= 0) {
            helper.fail("the test area did not load");
            return;
        }
        java.util.concurrent.locks.LockSupport.parkNanos(10_000_000L);
        helper.runAfterDelay(1, () -> awaitEntities(helper, level, ticksLeft - 1));
    }

    private static void runFeatures(GameTestHelper helper, ServerLevel level) {
        BlockPos o = new BlockPos(300, FlightGameTests.groundY(level, 300, 300) + 1, 300);
        Check check = new Check();

        Runnable[] later = screens(level, check, o.offset(12, 0, 9), helper.makeMockPlayer(GameType.SURVIVAL));
        BlockPos linkPos = o;
        MainComputerBlockEntity links = computer(level, linkPos);
        BlockPos rlm = linkPos.east(3);
        BlockPos mem = linkPos.south(3);
        level.setBlock(rlm, ModBlocks.REDSTONE_LINK_MODULE.get().defaultBlockState(), 3);
        level.setBlock(mem, ModBlocks.MEMORY_MODULE.get().defaultBlockState(), 3);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.moveTo(linkPos.getX() + 1.5, linkPos.getY(), linkPos.getZ() + 1.5);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.WIRE.get(), 64));
        LinkRequests.handle(player, InteractionHand.MAIN_HAND, rlm, linkPos, List.of());
        check.that(ModuleLinker.isLinked(level, links, rlm) && links.getPhysicalLink(rlm).isCable(), "a cable links a module with an empty slot");
        check.that(links.isModuleConnected("redstone_link"), "the cable makes the redstone link module available");

        clickWithTube(level, player, linkPos);
        check.that(!PortSocket.hasTube(level.getBlockState(linkPos)), "no tube goes into a computer with a cable plugged in");
        clickWithTube(level, player, mem);
        check.that(PortSocket.hasTube(level.getBlockState(mem)), "a tube goes into a free module slot");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.TUNING_FORK.get()));
        LinkRequests.handle(player, InteractionHand.MAIN_HAND, mem, linkPos, List.of());
        check.that(!ModuleLinker.isLinked(level, links, mem), "no radio link to a computer without a tube");

        ModuleLinker.disconnect(level, links, rlm, null);
        check.that(!ModuleLinker.isLinked(level, links, rlm), "cutting the cable unlinks the module");
        clickWithTube(level, player, linkPos);
        check.that(PortSocket.hasTube(level.getBlockState(linkPos)), "a tube goes into the computer once its cables are gone");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.TUNING_FORK.get()));
        LinkRequests.handle(player, InteractionHand.MAIN_HAND, mem, linkPos, List.of());
        check.that(ModuleLinker.isLinked(level, links, mem) && !links.getPhysicalLink(mem).isCable(), "the tuning fork makes a radio link between two tubes");
        check.that(links.isModuleConnected("memory"), "the radio link makes the memory module available");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.WIRE.get(), 64));
        LinkRequests.handle(player, InteractionHand.MAIN_HAND, rlm, linkPos, List.of());
        check.that(!ModuleLinker.isLinked(level, links, rlm), "no cable into a computer slot that holds a tube");

        BlockPos gyroComputerPos = o.east(10);
        MainComputerBlockEntity gyroComputer = computer(level, gyroComputerPos);
        BlockPos gyroPos = gyroComputerPos.east(2);
        level.setBlock(gyroPos, ModBlocks.GYROSCOPE_SENSOR.get().defaultBlockState().setValue(GyroscopeSensorBlock.FACING, Direction.EAST), 3);
        check.that(radioLink(level, gyroComputer, gyroPos), "the gyroscope links");
        GyroscopeNode gyro = (GyroscopeNode) add(gyroComputer.getGraph(), "gyroscope", "gyro");
        gyro.setGyroIndex(0);
        EvaluationContext gyroContext = new EvaluationContext(level, gyroComputerPos, gyroComputer, gyroComputer.getGraph());
        Object yaw = gyro.evaluate("Yaw", Map.of(), gyroContext);
        Object pitch = gyro.evaluate("Pitch", Map.of(), gyroContext);
        check.that(Math.abs(num(yaw) - 90) < 0.01 && Math.abs(num(pitch)) < 0.01, "a gyroscope with its arrow to the east reads yaw 90 (got " + yaw + ", pitch " + pitch + ")");

        BlockPos lampComputerPos = o.east(20);
        MainComputerBlockEntity lampComputer = computer(level, lampComputerPos);
        BlockPos lamp = lampComputerPos.above();
        level.setBlock(lamp, Blocks.REDSTONE_LAMP.defaultBlockState(), 3);
        NodeGraph lampGraph = lampComputer.getGraph();
        add(lampGraph, "number", "fifteen");
        ((com.radiologistics.create.node.nodes.NumberNode) lampGraph.getNodes().get("fifteen")).setValue(15);
        ((com.radiologistics.create.node.nodes.RedstoneOutputNode) add(lampGraph, "redstone_output", "lamp_out")).setSide("up");
        lampGraph.addLink("fifteen", "value", "lamp_out", "power");

        BlockPos virtualPos = o.east(30);
        MainComputerBlockEntity virtual = computer(level, virtualPos);
        BlockPos virtualModule = virtualPos.east(2);
        level.setBlock(virtualModule, ModBlocks.REDSTONE_LINK_MODULE.get().defaultBlockState(), 3);
        radioLink(level, virtual, virtualModule);
        NodeGraph virtualGraph = virtual.getGraph();
        add(virtualGraph, "number", "nine");
        ((com.radiologistics.create.node.nodes.NumberNode) virtualGraph.getNodes().get("nine")).setValue(9);
        com.radiologistics.create.node.nodes.LinkOutputNode out = (com.radiologistics.create.node.nodes.LinkOutputNode) add(virtualGraph, "link_output", "send");
        out.setFreq1("minecraft:iron_ingot");
        out.setFreq2("minecraft:gold_ingot");
        com.radiologistics.create.node.nodes.LinkInputNode in = (com.radiologistics.create.node.nodes.LinkInputNode) add(virtualGraph, "link_input", "receive");
        in.setFreq1("minecraft:iron_ingot");
        in.setFreq2("minecraft:gold_ingot");
        virtualGraph.getVariables().put("got", 0);
        ((com.radiologistics.create.node.nodes.SetVariableNode) add(virtualGraph, "set_variable", "store")).setVariableName("got");
        virtualGraph.addLink("nine", "value", "send", "power");
        virtualGraph.addLink("receive", "value", "store", "value");

        BlockPos txPos = o.east(40);
        BlockPos rxPos = o.east(46);
        BlockPos jamPos = o.east(52);
        MainComputerBlockEntity tx = computer(level, txPos);
        MainComputerBlockEntity rx = computer(level, rxPos);
        MainComputerBlockEntity jam = computer(level, jamPos);
        BlockPos jammerPos = jamPos.south(2);
        level.setBlock(jammerPos, ModBlocks.JAMMER.get().defaultBlockState(), 3);
        check.that(radioLink(level, jam, jammerPos), "the jammer links");
        for (BlockPos c : List.of(txPos, rxPos)) {
            BlockPos antenna = c.south(2);
            level.setBlock(antenna, ModBlocks.ANTENNA.get().defaultBlockState().setValue(AntennaBlock.TYPE, AntennaBlock.AntennaSegmentType.BASE), 3);
            radioLink(level, (MainComputerBlockEntity) level.getBlockEntity(c), antenna);
        }
        NodeGraph txGraph = tx.getGraph();
        add(txGraph, "antenna_output", "broadcast");
        txGraph.getNodes().get("broadcast").getDefaultPortValues().putAll(Map.of("channel", "7", "message", "OPEN", "event", "true"));
        NodeGraph rxGraph = rx.getGraph();
        add(rxGraph, "signal", "listen").getDefaultPortValues().put("channel", "7");
        rxGraph.getVariables().put("heard", "");
        ((com.radiologistics.create.node.nodes.SetVariableNode) add(rxGraph, "set_variable", "keep")).setVariableName("heard");
        rxGraph.addLink("listen", "value", "keep", "value");

        BlockPos screenComputerPos = o.east(60);
        MainComputerBlockEntity screenComputer = computer(level, screenComputerPos);
        BlockPos screenPos = screenComputerPos.east(2);
        level.setBlock(screenPos, ModBlocks.TRANSPARENT_SCREEN.get().defaultBlockState(), 3);
        check.that(radioLink(level, screenComputer, screenPos), "the screen links");
        String gizmos = "[{\"type\":\"2d\",\"shape\":\"text\",\"x\":50,\"y\":50,\"text\":\"HI\"}]";
        add(screenComputer.getGraph(), "text", "picture");
        ((com.radiologistics.create.node.nodes.TextNode) screenComputer.getGraph().getNodes().get("picture")).setText(gizmos);
        add(screenComputer.getGraph(), "screen", "show");
        screenComputer.getGraph().addLink("picture", "value", "show", "gizmos");

        BlockPos servoComputerPos = o.east(70);
        MainComputerBlockEntity servoComputer = computer(level, servoComputerPos);
        BlockPos servoPos = servoComputerPos.east(2);
        level.setBlock(servoPos, ModBlocks.SERVO_MOTOR.get().defaultBlockState(), 3);
        check.that(radioLink(level, servoComputer, servoPos), "the servo motor links");
        add(servoComputer.getGraph(), "servo_angle", "turn").getDefaultPortValues().put("angle", "90");

        BlockPos sensorComputerPos = o.east(80);
        MainComputerBlockEntity sensorComputer = computer(level, sensorComputerPos);
        BlockPos sensorPos = sensorComputerPos.east(2);
        level.setBlock(sensorPos, ModBlocks.SMART_OPTICAL_SENSOR.get().defaultBlockState().setValue(SmartOpticalSensorBlock.FACING, Direction.EAST), 3);
        level.setBlock(sensorPos.east(3), Blocks.GOLD_BLOCK.defaultBlockState(), 3);
        check.that(radioLink(level, sensorComputer, sensorPos), "the optical sensor links straight to the computer");

        BlockPos boardComputerPos = o.east(90);
        MainComputerBlockEntity boardComputer = computer(level, boardComputerPos);
        BlockPos boardPos = boardComputerPos.east(2);
        Block flap = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:display_board"));
        level.setBlock(boardPos, flap.defaultBlockState(), 3);
        DisplayBoardNode board = (DisplayBoardNode) add(boardComputer.getGraph(), "display_board", "board");
        board.setBoardPos(boardPos);
        board.getDefaultPortValues().put("text", "HELLO");

        helper.runAfterDelay(12, later[0]);
        helper.runAfterDelay(50, later[1]);
        helper.runAfterDelay(75, later[2]);
        helper.runAfterDelay(60, () -> {
            BlockState lampState = level.getBlockState(lamp);
            check.that(lampState.getValue(RedstoneLampBlock.LIT), "redstone_output lights a lamp on the chosen side");
            check.that(num(virtualGraph.getVariables().get("got")) == 9, "link_output reaches link_input on the same frequency (got " + virtualGraph.getVariables().get("got") + ")");
            BlockEntity screen = level.getBlockEntity(screenPos);
            check.that(screen instanceof ScreenBlockEntity s && gizmos.equals(s.getGizmosJson()), "the screen node draws on the screen ("
                    + screenComputer.getModulePos("screen_0") + " " + screenComputer.getPhysicalLinks().keySet() + " "
                    + (screen instanceof ScreenBlockEntity s2 ? s2.getGizmosJson() : String.valueOf(screen)) + ")");
            BlockEntity servo = level.getBlockEntity(servoPos);
            check.that(servo instanceof ServoMotorBlockEntity m && Math.abs(m.getTargetAngleFromComputer() - 90) < 0.01, "servo_angle sets the motor target");
            String seen = sensorComputer.getDisplayLinkText(0);
            check.that(seen != null && seen.startsWith("Block of Gold"), "the optical sensor reports what it sees (" + seen + " / "
                    + (level.getBlockEntity(sensorPos) instanceof com.radiologistics.create.block.SmartOpticalSensorBlockEntity sensor ? sensor.getLookedAtName() : "no sensor")
                    + " / " + sensorComputer.getPhysicalLinks().keySet() + ")");
            check.that("HELLO".equals(field(board, "lastSentText")), "display_board writes to a Create display board");
        });

        helper.runAfterDelay(65, () -> {
            String heard = String.valueOf(rx.getGraph().getVariables().get("heard"));
            check.that("OPEN".equals(heard), "an antenna_output message reaches a signal node on another computer (heard " + heard + ")");
            add(jam.getGraph(), "jammer", "noise").getDefaultPortValues().putAll(Map.of("start", "0", "end", "24", "event", "15"));
        });

        helper.runAfterDelay(90, () -> {
            String heard = String.valueOf(rx.getGraph().getVariables().get("heard"));
            check.that(heard.isEmpty(), "a jammer silences the channel (heard " + heard + ", connected " + jam.isModuleConnected("jammer")
                    + ", ranges " + jam.getActiveJammedRanges().size() + ", active " + com.radiologistics.create.radio.RadioNetworkManager.activeComputers.contains(jam)
                    + ", jammed at rx " + com.radiologistics.create.radio.RadioNetworkManager.isChannelJammedAt(level, rxPos, "7") + ")");

            BlockPos allPos = o.east(100);
            MainComputerBlockEntity all = computer(level, allPos);
            EvaluationContext context = new EvaluationContext(level, allPos, all, all.getGraph());
            List<String> types = nodeTypes();
            check.that(types.size() >= 79, "the node catalogue lists every node (" + types.size() + ")");
            List<String> broken = new ArrayList<>();
            for (String type : types) {
                AlgoNode node = AlgoNode.createNode(type, "probe_" + type, 0, 0);
                if (node == null) {
                    broken.add(type + " (not created)");
                    continue;
                }
                all.getGraph().addNode(node);
                Map<String, Object> inputs = new HashMap<>();
                for (String port : node.getInputPorts()) inputs.put(port, "");
                try {
                    node.evaluate("", inputs, context);
                    for (String port : node.getOutputPorts()) node.evaluate(port, inputs, context);
                } catch (Throwable t) {
                    broken.add(type + " (" + t + ")");
                }
            }
            check.that(broken.isEmpty(), "every node evaluates on a real computer " + broken);

            List<String> failed = new ArrayList<>();
            int x = 110;
            for (String id : SchemeExamples.schemes()) {
                BlockPos pos = o.east(x);
                x += 3;
                MainComputerBlockEntity computer = computer(level, pos);
                try {
                    computer.getGraph().mergeNBT(scheme(id));
                    EvaluationContext ctx = new EvaluationContext(level, pos, computer, computer.getGraph());
                    for (int i = 0; i < 5; i++) computer.getGraph().evaluate(ctx);
                    if (computer.getGraph().getNodes().isEmpty()) failed.add(id + " (empty)");
                } catch (Throwable t) {
                    failed.add(id + " (" + t + ")");
                }
            }
            check.that(failed.isEmpty(), "every example scheme imports and runs on a real computer " + failed);
        });

        helper.runAfterDelay(100, () -> {
            FlightRecorder.LOG.info("[features] {} checks passed, {} failed", check.passed, check.failures.size());
            if (check.failures.isEmpty()) helper.succeed();
            else helper.fail(String.join("; ", check.failures));
        });
    }

    static double num(Object value) {
        if (value instanceof Number n) return n.doubleValue();
        try {
            return Double.parseDouble(String.valueOf(value).trim());
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }
}
