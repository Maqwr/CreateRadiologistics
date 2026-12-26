package com.radiologistics.create.devtest;

import com.radiologistics.create.compat.SableIntegrationHelper;
import com.radiologistics.create.block.GyroscopeSensorBlockEntity;
import com.simibubi.create.content.contraptions.actors.seat.SeatBlock;
import com.radiologistics.create.ponder.PlaneLayout;
import com.radiologistics.create.node.AngleMath;
import com.radiologistics.create.Radiologistics;
import com.radiologistics.create.block.IServoBearing;
import com.radiologistics.create.block.MainComputerBlockEntity;
import com.radiologistics.create.block.RadioTransmitterBlockEntity;
import com.radiologistics.create.block.AntennaBlockEntity;
import com.radiologistics.create.block.ScreenBlock;
import com.radiologistics.create.block.ScreenBlockEntity;
import com.radiologistics.create.block.SmartOpticalSensorBlock;
import com.radiologistics.create.link.LinkRequests;
import com.radiologistics.create.link.ModuleLink;
import com.radiologistics.create.link.ModuleLinker;
import com.radiologistics.create.link.PortSocket;
import com.radiologistics.create.link.ScreenGroups;
import com.radiologistics.create.node.AlgoNode;
import com.radiologistics.create.node.NodeGraph;
import com.radiologistics.create.node.SchemeExamples;
import com.radiologistics.create.node.nodes.DisplayBoardNode;
import com.radiologistics.create.node.nodes.LinkInputNode;
import com.radiologistics.create.node.nodes.NumberNode;
import com.radiologistics.create.node.nodes.ScreenNode;
import com.radiologistics.create.node.nodes.ServoAngleNode;
import com.radiologistics.create.node.nodes.ServoBearingNode;
import com.radiologistics.create.ponder.PonderBuild;
import com.radiologistics.create.radio.RadioNetworkManager;
import com.radiologistics.create.registry.ModBlocks;
import com.radiologistics.create.registry.ModItems;
import com.simibubi.create.content.contraptions.bearing.MechanicalBearingBlockEntity;
import com.simibubi.create.content.contraptions.glue.SuperGlueEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.kinetics.belt.BeltPart;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity;
import com.simibubi.create.content.trains.display.FlapDisplayBlockEntity;
import net.createmod.ponder.api.level.PonderLevel;
import net.createmod.ponder.foundation.PonderScene;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.items.IItemHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.Predicate;

final class PonderWorldCheck {
    private static final Logger LOG = LoggerFactory.getLogger("PONDERCHECK");
    private static final Map<String, Capture> CAPTURES = new LinkedHashMap<>();
    private static final List<String> KINETIC_KEYS = List.of("Speed", "Source", "Network", "Capacity", "Stress", "Overstressed");
    private static final List<String> INSTRUMENTS = SchemeExamples.ALL.stream().filter(e -> e.id().equals("instruments")).findFirst().orElseThrow().schemes();
    private static final Map<String, List<BlockPos>> FLIGHTS = Map.of("example_mouse_flight", LayoutFlightTests.MOUSE_ORDER, "example_waypoint_autopilot", LayoutFlightTests.WAYPOINT_ORDER);
    private static int failures;

    private record Capture(String id, Map<BlockPos, BlockState> blocks, Map<BlockPos, CompoundTag> tags, PonderBuild build, Map<BlockPos, Float> speeds) {
    }

    private PonderWorldCheck() {
    }

    static int failures() {
        return failures;
    }

    static void capture(PonderScene scene, HolderLookup.Provider registries) {
        String id = scene.getId().getPath();
        PonderBuild build = PonderBuild.ALL.get(id);
        if (build == null || CAPTURES.containsKey(id)) {
            return;
        }
        PonderLevel world = scene.getWorld();
        Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        Map<BlockPos, CompoundTag> tags = new HashMap<>();
        Map<BlockPos, Float> speeds = new LinkedHashMap<>();
        for (Map.Entry<BlockPos, BlockState> entry : world.getBlockMap().entrySet()) {
            if (entry.getValue().isAir()) {
                continue;
            }
            BlockPos pos = entry.getKey().immutable();
            blocks.put(pos, entry.getValue());
            BlockEntity be = world.getBlockEntity(pos);
            if (be instanceof com.simibubi.create.content.kinetics.base.KineticBlockEntity kinetic && kinetic.getSpeed() != 0) {
                speeds.put(pos, kinetic.getSpeed());
            }
            if (be != null) {
                try {
                    tags.put(pos, be.saveWithFullMetadata(registries));
                } catch (Throwable t) {
                    LOG.warn("[ponder-world] {} could not save {} at {}", id, be.getClass().getSimpleName(), pos);
                }
            }
        }
        CAPTURES.put(id, new Capture(id, blocks, tags, build, speeds));
    }

    static void plan(Deque<Runnable> steps, IntConsumer wait, Predicate<String> wanted) {
        Minecraft mc = Minecraft.getInstance();
        steps.add(() -> {
            mc.options.pauseOnLostFocus = false;
            mc.options.hideGui = true;
            mc.setScreen(null);
            if (!PonderBuild.MISSING.isEmpty()) {
                fail("scenes use blocks that are not installed: " + PonderBuild.MISSING);
            }
            wait.accept(20);
        });
        int index = 0;
        for (Capture capture : CAPTURES.values()) {
            if (!wanted.test(capture.id)) {
                continue;
            }
            new Run(capture, new BlockPos(1000 + 64 * index, -61, 1000), steps, wait).plan();
            index++;
        }
        steps.add(() -> {
            mc.options.hideGui = false;
            LOG.info("[ponder-world] {} scenes built, {} failures", CAPTURES.size(), failures);
        });
    }

    private static void ok(String what) {
        LOG.info("[ponder-world] ok   {}", what);
    }

    private static void fail(String what) {
        failures++;
        LOG.error("[ponder-world] FAIL {}", what);
    }

    private static final class Run {
        final Capture capture;
        final BlockPos origin;
        final Deque<Runnable> steps;
        final IntConsumer wait;
        final Minecraft mc = Minecraft.getInstance();
        MinecraftServer server;
        ServerLevel level;
        ServerPlayer player;
        final List<BlockPos> servoBearings = new ArrayList<>();
        final List<BlockPos> engines = new ArrayList<>();
        final List<BlockPos> servoMotors = new ArrayList<>();
        final java.util.Set<Long> forced = new java.util.HashSet<>();
        LayoutPlane plane;
        BlockPos ship = BlockPos.ZERO;
        Object hull;

        Run(Capture capture, BlockPos origin, Deque<Runnable> steps, IntConsumer wait) {
            this.capture = capture;
            this.origin = origin;
            this.steps = steps;
            this.wait = wait;
        }

        String id() {
            return capture.id;
        }

        BlockPos w(BlockPos scenePos) {
            return origin.offset(scenePos);
        }

        BlockPos mark(String name) {
            return w(capture.build.mark(name));
        }

        void check(boolean condition, String what) {
            if (condition) {
                ok(id() + ": " + what);
            } else {
                fail(id() + ": " + what);
            }
        }

        void step(int ticks, Runnable action) {
            steps.add(() -> {
                server.submit(action).join();
                serverTicks(ticks);
            });
        }

        void serverTicks(int ticks) {
            int until = server.getTickCount() + ticks;
            Runnable[] waiter = new Runnable[1];
            waiter[0] = () -> {
                if (server.getTickCount() < until) {
                    steps.addFirst(waiter[0]);
                    wait.accept(1);
                }
            };
            steps.addFirst(waiter[0]);
        }

        void plan() {
            steps.add(() -> {
                mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
                server = mc.getSingleplayerServer();
                server.submit(this::build).join();
                serverTicks(40);
            });
            step(10, this::connect);
            if (FLIGHTS.containsKey(id())) {
                shot("ready");
            }
            if (!FLIGHTS.containsKey(id()) && !capture.speeds.isEmpty()) {
                step(1, this::turnsLikeTheScene);
            }
            planChecks();
            steps.add(() -> {
                String name = "world_" + id() + ".png";
                Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), message -> LOG.info("[ponder-world] shot {}", name));
                wait.accept(3);
            });
        }

        void turnsLikeTheScene() {
            List<String> wrong = new ArrayList<>();
            int compared = 0;
            for (Map.Entry<BlockPos, Float> entry : capture.speeds.entrySet()) {
                double real = speed(w(entry.getKey()));
                if (real == 0) {
                    continue;
                }
                compared++;
                if (Math.signum(real) != Math.signum(entry.getValue())) {
                    wrong.add(name(w(entry.getKey())) + " " + entry.getKey().toShortString() + " turns " + real + " in the world and " + entry.getValue() + " in the scene");
                }
            }
            if (compared > 0) {
                check(wrong.isEmpty(), compared + " moving parts turn the same way as in the scene" + (wrong.isEmpty() ? "" : ": " + wrong));
            }
        }

        void build() {
            level = server.overworld();
            player = server.getPlayerList().getPlayers().get(0);
            for (int cx = (origin.getX() - 16) >> 4; cx <= (origin.getX() + 32) >> 4; cx++) {
                for (int cz = (origin.getZ() - 16) >> 4; cz <= (origin.getZ() + 32) >> 4; cz++) {
                    level.setChunkForced(cx, cz, true);
                }
            }
            player.stopRiding();
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            standStill();
            int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
            for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-2, 1, -2), origin.offset(17, 16, 17))) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), flags);
            }
            for (Map.Entry<BlockPos, BlockState> entry : capture.blocks.entrySet()) {
                level.setBlock(w(entry.getKey()), entry.getValue(), flags);
            }
            for (Map.Entry<BlockPos, CompoundTag> entry : capture.tags.entrySet()) {
                BlockPos pos = w(entry.getKey());
                BlockEntity be = level.getBlockEntity(pos);
                if (be == null) {
                    continue;
                }
                CompoundTag tag = entry.getValue().copy();
                KINETIC_KEYS.forEach(tag::remove);
                NbtUtils.readBlockPos(tag, "Controller").ifPresent(p -> tag.put("Controller", NbtUtils.writeBlockPos(w(p))));
                tag.putInt("x", pos.getX());
                tag.putInt("y", pos.getY());
                tag.putInt("z", pos.getZ());
                try {
                    be.loadWithComponents(tag, level.registryAccess());
                    be.setChanged();
                } catch (Throwable t) {
                    fail(id() + ": load " + be.getClass().getSimpleName() + " at " + entry.getKey() + ": " + t);
                }
            }
            for (Map.Entry<BlockPos, BlockState> entry : capture.blocks.entrySet()) {
                BlockState state = entry.getValue();
                if (state.getBlock() instanceof BeltBlock && state.getValue(BeltBlock.PART) == BeltPart.START) {
                    BeltBlock.initBelt(level, w(entry.getKey()));
                }
            }
            for (BlockPos pos : capture.blocks.keySet()) {
                BlockPos at = w(pos);
                level.blockUpdated(at, level.getBlockState(at).getBlock());
            }
            for (BlockPos pos : capture.blocks.keySet()) {
                BlockEntity be = level.getBlockEntity(w(pos));
                if (be != null && be.getClass().getSimpleName().equals("PortableEngineBlockEntity")) {
                    engines.add(w(pos));
                    try {
                        be.getClass().getMethod("setCurrentBurnTime", int.class).invoke(be, 0);
                    } catch (ReflectiveOperationException e) {
                        fail(id() + ": empty the engine: " + e);
                    }
                }
                if (be instanceof RadioTransmitterBlockEntity transmitter && transmitter.getLinkedAntennaPos() != null
                        && level.getBlockEntity(transmitter.getLinkedAntennaPos()) instanceof AntennaBlockEntity antenna) {
                    antenna.setComputerPos(transmitter.getBlockPos());
                    antenna.setChanged();
                }
            }
            ok(id() + ": built " + capture.blocks.size() + " blocks at " + origin.toShortString());
        }

        void standStill() {
            player.teleportTo(level, origin.getX() + (FLIGHTS.containsKey(id()) ? 7.5 : 5.5), origin.getY() + 11.0, origin.getZ() - 8.0, 0.0f, 38.0f);
            player.setDeltaMovement(Vec3.ZERO);
            player.hurtMarked = true;
        }

        void connect() {
            standStill();
            for (PonderBuild.Link link : capture.build.links) {
                List<BlockPos> path = link.path().stream().map(this::w).toList();
                BlockPos from = path.get(0);
                BlockPos to = path.get(path.size() - 1);
                BlockPos computerPos = ModuleLinker.isComputer(level, to) ? to : from;
                BlockPos modulePos = computerPos.equals(to) ? from : to;
                String what = (link.radio() ? "radio link " : "cable ") + name(modulePos) + " -> computer at " + computerPos.subtract(origin).toShortString();
                if (!(level.getBlockEntity(computerPos) instanceof MainComputerBlockEntity computer)) {
                    check(false, what + ": no computer at either end");
                    continue;
                }
                if (link.radio()) {
                    tube(modulePos);
                    tube(computerPos);
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.TUNING_FORK.get()));
                } else {
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.WIRE.get(), 64));
                }
                LinkRequests.handle(player, InteractionHand.MAIN_HAND, from, to, path.subList(1, path.size() - 1));
                boolean linked = ModuleLinker.isLinked(level, computer, modulePos);
                check(linked, what);
                if (linked && level.getBlockEntity(modulePos) instanceof IServoBearing && !servoBearings.contains(modulePos)) {
                    servoBearings.add(modulePos);
                }
                if (linked && name(modulePos).equals("servo_motor") && !servoMotors.contains(modulePos)) {
                    servoMotors.add(modulePos);
                }
            }
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            for (PonderBuild.Glue glue : capture.build.glue) {
                AABB box = glue.box().move(origin.getX(), origin.getY(), origin.getZ());
                Entity entity = glue.honey() ? honeyGlue(box) : null;
                if (entity == null) {
                    entity = new SuperGlueEntity(level, box);
                }
                check(level.addFreshEntity(entity), (glue.honey() ? "honey" : "super") + " glue " + box);
            }
            if (FLIGHTS.containsKey(id()) || id().equals("example_stabilizer") || id().equals("example_instruments")) {
                return;
            }
            for (BlockPos pos : engines) {
                BlockEntity be = level.getBlockEntity(pos);
                try {
                    be.getClass().getMethod("setCurrentBurnTime", int.class).invoke(be, 1_000_000);
                } catch (ReflectiveOperationException | RuntimeException e) {
                    fail(id() + ": fuel the engine: " + e);
                }
            }
        }

        void tube(BlockPos pos) {
            BlockState state = level.getBlockState(pos);
            if (!PortSocket.supportsTube(state) || PortSocket.hasTube(state)) {
                return;
            }
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.VACUUM_TUBE.get(), 4));
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
            PortSocket.onRightClickBlock(new PlayerInteractEvent.RightClickBlock(player, InteractionHand.MAIN_HAND, pos, hit));
        }

        Entity honeyGlue(AABB box) {
            try {
                Class<?> type = Class.forName("dev.simulated_team.simulated.content.entities.honey_glue.HoneyGlueEntity");
                return (Entity) type.getConstructor(Level.class, AABB.class).newInstance(level, box);
            } catch (ReflectiveOperationException e) {
                return null;
            }
        }

        String name(BlockPos pos) {
            return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).getPath();
        }

        MainComputerBlockEntity computer(String mark) {
            return (MainComputerBlockEntity) level.getBlockEntity(mark(mark));
        }

        void scheme(MainComputerBlockEntity computer, String scheme) {
            try (InputStream in = Radiologistics.class.getResourceAsStream("/assets/radiologistics/" + SchemeExamples.resourcePath(scheme))) {
                NodeGraph edited = new NodeGraph();
                edited.mergeNBT(TagParser.parseTag(new String(in.readAllBytes(), StandardCharsets.UTF_8)));
                save(computer, edited);
                ok(id() + ": imported " + scheme);
            } catch (Exception e) {
                fail(id() + ": import " + scheme + ": " + e);
            }
        }

        void save(MainComputerBlockEntity computer, NodeGraph edited) {
            computer.getGraph().loadNBT(edited.toNBT());
            computer.updateListeners();
            computer.evaluateGraph();
            computer.setChanged();
        }

        NumberNode command(NodeGraph graph) {
            NumberNode number = (NumberNode) AlgoNode.createNode("number", "command", 0, 0);
            graph.addNode(number);
            return number;
        }

        void bearingCommand(MainComputerBlockEntity computer, double angle) {
            NodeGraph graph = new NodeGraph();
            NumberNode number = command(graph);
            number.setValue(angle);
            for (int i = 0; i < servoBearings.size(); i++) {
                ServoBearingNode node = (ServoBearingNode) AlgoNode.createNode("servo_bearing", "bearing_" + i, 0, 0);
                node.setBearingIndex(i);
                graph.addNode(node);
                graph.addLink("command", "value", node.getId(), "angle");
            }
            save(computer, graph);
        }

        BlockPos linkedBearing(MainComputerBlockEntity computer, int i) {
            BlockPos linked = computer.getServoBearingPos(i);
            return linked == null ? servoBearings.get(i) : linked;
        }

        void bearingsAt(MainComputerBlockEntity computer, double angle) {
            for (int i = 0; i < servoBearings.size(); i++) {
                BlockPos pos = servoBearings.get(i);
                BlockPos linked = linkedBearing(computer, i);
                boolean moved = !(level.getBlockEntity(pos) instanceof IServoBearing);
                check(pos.equals(linked) || moved && computer.getServoBearingPos(i) != null,
                    "servo bearing " + i + " is the one at " + pos.subtract(origin).toShortString() + (moved ? " (it rides on the moving structure now)" : ""));
                if (MainComputerBlockEntity.resolveBlockEntity(level, linked) instanceof IServoBearing bearing) {
                    double actual = bearing.getActualCurrentAngle();
                    check(bearing.isAssembled() && Math.abs(Mth.wrapDegrees(actual - angle)) < 4,
                        String.format(java.util.Locale.ROOT, "servo bearing %d turns to %.0f (assembled %s, angle %.1f, cog %.1f rpm)", i, angle, bearing.isAssembled(), actual, cogSpeed(linked)));
                } else {
                    fail(id() + ": servo bearing " + i + " is gone from " + linked.toShortString());
                }
            }
        }

        void servoCommand(MainComputerBlockEntity computer, double angle) {
            NodeGraph graph = new NodeGraph();
            NumberNode number = command(graph);
            number.setValue(angle);
            ServoAngleNode node = (ServoAngleNode) AlgoNode.createNode("servo_angle", "servo", 0, 0);
            node.setServoIndex(0);
            graph.addNode(node);
            graph.addLink("command", "value", "servo", "angle");
            save(computer, graph);
        }

        double cogSpeed(BlockPos pos) {
            try {
                BlockEntity be = MainComputerBlockEntity.resolveBlockEntity(level, pos);
                Object extra = be.getClass().getMethod("getExtraKinetics").invoke(be);
                return extra instanceof KineticBlockEntity kinetic ? kinetic.getSpeed() : 0;
            } catch (ReflectiveOperationException | RuntimeException e) {
                return Double.NaN;
            }
        }

        void trace(String label) {
            StringBuilder line = new StringBuilder(label);
            for (int i = 0; i < servoBearings.size(); i++) {
                BlockPos pos = linkedBearing(computer("computer"), i);
                if (MainComputerBlockEntity.resolveBlockEntity(level, pos) instanceof IServoBearing bearing) {
                    line.append(String.format(java.util.Locale.ROOT, " | %d: %.1f deg %.1f rpm", i, Mth.wrapDegrees(bearing.getActualCurrentAngle()), cogSpeed(pos)));
                }
            }
            LOG.info("[ponder-world] trace {}: {}", id(), line);
        }

        String radio(String mark) {
            MainComputerBlockEntity c = computer(mark);
            return String.format("%s antenna %d, hears '%s', vars %s", mark, c.getComputerAntennaHeight(),
                RadioNetworkManager.getSignal(level, c.getBlockPos(), "7"), c.getGraph().getVariables());
        }

        String jam(String mark) {
            MainComputerBlockEntity c = computer(mark);
            String link = "";
            for (AlgoNode node : c.getGraph().getNodes().values()) {
                if (node instanceof LinkInputNode in) {
                    link += " " + node.getId() + "=" + in.getReceivedStrength();
                }
            }
            return String.format("jammer linked %s, jammers %s, ranges %d, links%s", c.isModuleConnected("jammer"), c.getJammers(), c.getActiveJammedRanges().size(), link);
        }

        String piston() {
            String state = "";
            if (level.getBlockEntity(mark("piston")) instanceof com.simibubi.create.content.contraptions.piston.LinearActuatorBlockEntity actuator) {
                boolean waiting = false;
                try {
                    java.lang.reflect.Field field = com.simibubi.create.content.contraptions.piston.LinearActuatorBlockEntity.class.getDeclaredField("waitingForSpeedChange");
                    field.setAccessible(true);
                    waiting = field.getBoolean(actuator);
                } catch (ReflectiveOperationException ignored) {
                }
                state = String.format(java.util.Locale.ROOT, ", running %s, offset %.2f, waiting %s, contraption %s, error %s, block %s", actuator.running, actuator.offset, waiting,
                    actuator.movedContraption == null ? "none" : (actuator.movedContraption.isStalled() ? "stalled at " : "at ") + actuator.movedContraption.blockPosition().toShortString(), actuator.getLastAssemblyException() == null ? "none" : actuator.getLastAssemblyException().component.getString(),
                    level.getBlockState(mark("piston")));
            }
            return "gearshift powered " + level.getBlockState(mark("gearshift")).getValue(BlockStateProperties.POWERED) + ", piston " + speed(mark("piston")) + " rpm" + state;
        }

        double speed(BlockPos pos) {
            return level.getBlockEntity(pos) instanceof KineticBlockEntity kinetic ? kinetic.getSpeed() : 0;
        }

        boolean lit(BlockPos pos) {
            BlockState state = level.getBlockState(pos);
            return state.hasProperty(BlockStateProperties.LIT) && state.getValue(BlockStateProperties.LIT);
        }

        boolean open(BlockPos pos) {
            BlockState state = level.getBlockState(pos);
            return state.hasProperty(BlockStateProperties.OPEN) && state.getValue(BlockStateProperties.OPEN);
        }

        void pull(BlockPos lever) {
            BlockState state = level.getBlockState(lever);
            if (state.getBlock() instanceof LeverBlock block) {
                block.pull(state, level, lever, null);
            } else {
                fail(id() + ": no lever at " + lever.subtract(origin).toShortString());
            }
        }

        void press(BlockPos button) {
            BlockState state = level.getBlockState(button);
            if (state.getBlock() instanceof ButtonBlock block) {
                block.press(state, level, button, null);
            } else {
                fail(id() + ": no button at " + button.subtract(origin).toShortString());
            }
        }

        String boardText(BlockPos pos) {
            if (level.getBlockEntity(pos) instanceof FlapDisplayBlockEntity board) {
                FlapDisplayBlockEntity controller = board.getController();
                return (controller != null ? controller : board).saveWithoutMetadata(level.registryAccess()).toString();
            }
            return "";
        }

        int count(BlockPos pos, net.minecraft.world.item.Item item) {
            IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, (Direction) null);
            int total = 0;
            if (handler != null) {
                for (int i = 0; i < handler.getSlots(); i++) {
                    ItemStack stack = handler.getStackInSlot(i);
                    if (stack.is(item)) {
                        total += stack.getCount();
                    }
                }
            }
            return total;
        }

        double variable(MainComputerBlockEntity computer, String name) {
            Object value = computer.getGraph().getVariables().get(name);
            if (value instanceof Number number) {
                return number.doubleValue();
            }
            try {
                return value == null ? 0 : Double.parseDouble(String.valueOf(value));
            } catch (NumberFormatException e) {
                return 0;
            }
        }

        ArmorStand visitor(BlockPos spot, String name) {
            ArmorStand stand = new ArmorStand(level, spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.3);
            stand.setCustomName(Component.literal(name));
            level.addFreshEntity(stand);
            return stand;
        }

        void bearingParts(String label) {
            step(120, () -> {
                MainComputerBlockEntity computer = computer("computer");
                check(Math.abs(speed(mark("engine"))) > 0, label + " engine runs (" + speed(mark("engine")) + " rpm)");
                check(!servoBearings.isEmpty(), label + " has servo bearings linked");
                bearingCommand(computer, 20);
            });
            for (int i = 1; i <= 4; i++) {
                int t = i * 25;
                step(25, () -> trace("+20 after " + t + " ticks"));
            }
            step(5, () -> {
                bearingsAt(computer("computer"), 20);
                bearingCommand(computer("computer"), -20);
            });
            step(100, () -> {
            });
            step(5, () -> bearingsAt(computer("computer"), -20));
        }

        void wearHelmet(MainComputerBlockEntity computer) {
            ItemStack helmet = new ItemStack(ModItems.PILOT_HELMET.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, helmet);
            BlockPos at = computer.getBlockPos();
            helmet.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false)));
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player.setItemSlot(EquipmentSlot.HEAD, helmet);
        }

        BlockEntity aboard(BlockPos pos) {
            return MainComputerBlockEntity.resolveBlockEntity(level, pos.offset(ship));
        }

        void showScreens() {
            step(1, () -> {
                BlockState screen = ModBlocks.TRANSPARENT_SCREEN.get().defaultBlockState().setValue(ScreenBlock.FACING, Direction.NORTH);
                BlockPos wall = origin.offset(16, 1, 5);
                for (BlockPos pos : BlockPos.betweenClosed(origin.offset(9, 1, 5), origin.offset(16, 3, 5))) {
                    int x = pos.getX() - origin.getX();
                    int y = pos.getY() - origin.getY();
                    if (x >= 14 || (x == 12 || x == 11 || x == 9) && y == 2) {
                        level.setBlock(pos, screen, Block.UPDATE_ALL);
                    } else if (y == 1 && x != 13 && x != 10) {
                        level.setBlock(pos, Blocks.SPRUCE_PLANKS.defaultBlockState(), Block.UPDATE_ALL);
                    }
                }
                MainComputerBlockEntity computer = (MainComputerBlockEntity) level.getBlockEntity(mark("computer"));
                ModuleLinker.connect(level, computer, wall, ModuleLink.cable(ModuleLink.DEFAULT_CABLE_COLOR, List.of(), 0), null);
                level.setBlock(origin.offset(9, 2, 5), level.getBlockState(origin.offset(9, 2, 5)).setValue(PortSocket.TUBE, true), Block.UPDATE_CLIENTS);
                for (BlockPos pos : List.of(wall, origin.offset(12, 2, 5), mark("screen"))) {
                    if (level.getBlockEntity(pos) instanceof ScreenBlockEntity be) {
                        be.setGizmosJson(com.radiologistics.create.ponder.PonderScreens.frame("production_stats"));
                    }
                }
            });
            view("front", 11.0, 1.0, 0.0, 0.0f, 0.0f);
            view("back", 11.0, 1.5, 10.0, 180.0f, 8.0f);
            view("tube", 9.8, 1.0, 7.0, 180.0f, 25.0f);
            view("port", 12.8, 1.0, 6.8, 180.0f, 28.0f);
            view("wall_port", 16.6, 1.0, 7.4, 170.0f, 40.0f);
        }

        void view(String suffix, double x, double y, double z, float yaw, float pitch) {
            step(15, () -> {
                player.teleportTo(level, origin.getX() + x, origin.getY() + y, origin.getZ() + z, yaw, pitch);
                player.setDeltaMovement(Vec3.ZERO);
                player.hurtMarked = true;
            });
            shot(suffix);
        }

        void launchShip(Consumer<MainComputerBlockEntity> setup) {
            for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-2, -1, -2), origin.offset(16, 0, 16))) {
                BlockPos at = pos.subtract(origin);
                if (at.getX() > 4 || at.getZ() > 4) {
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
            MainComputerBlockEntity computer = computer("computer");
            setup.accept(computer);
            computer.getGraph().getVariables().put("ship", id());
            BlockPos assembler = capture.build.marks.containsKey("assembler") ? mark("assembler") : origin.offset(4, 2, 6);
            Block block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("simulated:physics_assembler"));
            level.setBlock(assembler, block.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, net.minecraft.world.level.block.state.properties.AttachFace.FLOOR), Block.UPDATE_ALL);
            level.addFreshEntity(honeyGlue(new AABB(origin.offset(1, 1, 2)).minmax(new AABB(origin.offset(11, 7, 10)))));
            if (level.getBlockEntity(assembler) instanceof dev.simulated_team.simulated.content.blocks.physics_assembler.PhysicsAssemblerBlockEntity be) {
                be.assembleOrDisassemble();
            }
            BlockPos placed = mark("computer");
            for (Object sub : SableProbe.allSubLevels(level)) {
                for (var chunk : SableProbe.plotChunks(sub)) {
                    for (BlockEntity be : chunk.getBlockEntities().values()) {
                        if (be instanceof MainComputerBlockEntity c && id().equals(c.getGraph().getVariables().get("ship"))) {
                            ship = be.getBlockPos().subtract(placed);
                            hull = sub;
                        }
                    }
                }
            }
            check(!ship.equals(BlockPos.ZERO), "the ship floats free as a moving structure");
        }

        void instruments(MainComputerBlockEntity computer) {
            NodeGraph edited = new NodeGraph();
            for (int i = 0; i < INSTRUMENTS.size(); i++) {
                String scheme = INSTRUMENTS.get(i);
                java.util.Set<String> before = new java.util.HashSet<>(edited.getNodes().keySet());
                try (InputStream in = Radiologistics.class.getResourceAsStream("/assets/radiologistics/" + SchemeExamples.resourcePath(scheme))) {
                    Thread.sleep(3);
                    edited.mergeNBT(TagParser.parseTag(new String(in.readAllBytes(), StandardCharsets.UTF_8)));
                } catch (Exception e) {
                    fail(id() + ": import " + scheme + ": " + e);
                }
                for (AlgoNode node : edited.getNodes().values()) {
                    if (node instanceof ScreenNode screen && !before.contains(node.getId())) {
                        screen.setScreenIndex(i);
                    }
                }
            }
            save(computer, edited);
            ok(id() + ": imported " + String.join(", ", INSTRUMENTS));
        }

        String drawn(int screen) {
            MainComputerBlockEntity computer = (MainComputerBlockEntity) aboard(mark("computer"));
            BlockPos pos = computer.getModulePos("screen_" + screen);
            return pos != null && MainComputerBlockEntity.resolveBlockEntity(level, pos) instanceof ScreenBlockEntity be ? be.getGizmosJson() : "";
        }

        void push(double x, double y, double z) {
            org.joml.Vector3d now = SableProbe.linearVelocity(level, hull);
            if (now != null) {
                SableProbe.addVelocity(level, hull, new org.joml.Vector3d(x, y, z).sub(now), SableProbe.angularVelocity(level, hull).negate());
            }
        }

        void readInstruments(double realSpeed, double realClimb) {
            MainComputerBlockEntity computer = (MainComputerBlockEntity) aboard(mark("computer"));
            BlockPos at = computer.getGyroscopePos(0);
            double[] real = at != null && MainComputerBlockEntity.resolveBlockEntity(level, at) instanceof GyroscopeSensorBlockEntity gyro ? gyro.getOrientation(level) : new double[]{999, 999, 999};
            double y = at == null ? 999 : SableIntegrationHelper.projectOutOfSubLevel(level, Vec3.atCenterOf(at)).y;
            double speed = shown(drawn(0), "\"y\":73,\"text\":\"");
            double height = shown(drawn(1), "\"y\":38,\"text\":\"");
            double climb = shown(drawn(1), "\"y\":66,\"text\":\"");
            double heading = shown(drawn(2), "\"y\":50,\"text\":\"");
            double pitch = shown(drawn(3), "\"text\":\"PITCH ");
            double roll = shown(drawn(3), "\"text\":\"ROLL ");
            check(realSpeed > 2 && Math.abs(speed - realSpeed) < 0.5, String.format(java.util.Locale.ROOT, "the speedometer shows %.1f blocks per second (%.1f)", realSpeed, speed));
            check(realClimb > 1 && Math.abs(climb - realClimb) < 0.5 && Math.abs(height - y) < 1.2,
                String.format(java.util.Locale.ROOT, "the altimeter shows the height %.1f and a climb of %.1f (%.0f, %.1f)", y, realClimb, height, climb));
            check(Math.abs(AngleMath.wrap180(heading - real[2])) < 2, String.format(java.util.Locale.ROOT, "the compass shows the heading %.1f (%.0f)", real[2], heading));
            check(Math.abs(AngleMath.wrap180(pitch - real[0])) < 2 && Math.abs(AngleMath.wrap180(roll - real[1])) < 2,
                String.format(java.util.Locale.ROOT, "the horizon shows pitch %.1f and roll %.1f (%.0f, %.0f)", real[0], real[1], pitch, roll));
        }

        private double shown(String json, String before) {
            int from = json.indexOf(before);
            if (from < 0) {
                return 999;
            }
            from += before.length();
            return Double.parseDouble(json.substring(from, json.indexOf('"', from)));
        }

        void deck(boolean levelling) {
            Vec3 low = SableIntegrationHelper.projectOutOfSubLevel(level, Vec3.atCenterOf(mark("computer").offset(ship)));
            Vec3 high = SableIntegrationHelper.projectOutOfSubLevel(level, Vec3.atCenterOf(mark("computer").offset(ship).above(4)));
            double hull = Math.toDegrees(Math.acos(Mth.clamp((high.y - low.y) / 4.0, -1, 1)));
            MainComputerBlockEntity computer = (MainComputerBlockEntity) aboard(mark("computer"));
            BlockPos gyroPos = computer.getGyroscopePos(0);
            double[] deck = gyroPos != null && MainComputerBlockEntity.resolveBlockEntity(level, gyroPos) instanceof GyroscopeSensorBlockEntity gyro ? gyro.getOrientation(level) : new double[]{90, 90, 0};
            double tilt = Math.max(Math.abs(deck[0]), Math.abs(deck[1]));
            StringBuilder state = new StringBuilder("ship " + ship.toShortString() + ", gyroscope " + (gyroPos == null ? "unlinked" : gyroPos.toShortString() + " " + MainComputerBlockEntity.resolveBlockEntity(level, gyroPos)));
            for (int i = 0; i < 2; i++) {
                BlockPos pos = computer.getServoBearingPos(i);
                state.append(" | bearing ").append(i).append(' ').append(pos == null ? "unlinked" : pos.toShortString());
                if (pos != null && MainComputerBlockEntity.resolveBlockEntity(level, pos) instanceof IServoBearing bearing) {
                    state.append(String.format(java.util.Locale.ROOT, " %.1f/%.1f assembled %s cog %.0f", bearing.getTargetAngleFromComputer(), bearing.getActualCurrentAngle(), bearing.isAssembled(), cogSpeed(pos)));
                }
            }
            LOG.info("[ponder-world] trace {}: {}", id(), state);
            check(hull > 5 && (levelling ? tilt < 3 : tilt > 5), String.format(java.util.Locale.ROOT, "%s (hull tilted %.1f, deck pitch %.1f, roll %.1f)",
                levelling ? "the deck stays level on a tilted ship" : "switched off, the deck tilts with the ship", hull, deck[0], deck[1]));
        }

        void lampPoints(Direction wanted, String when) {
            Direction found = lampSide();
            check(found == wanted, "the lamp points " + wanted.getName() + " when " + when + " (found " + (found == null ? "nowhere" : found.getName()) + ")");
        }

        Direction lampSide() {
            BlockPos head = mark("bearing").above();
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                for (int distance = 1; distance <= 3; distance++) {
                    if (level.getBlockState(head.relative(direction, distance)).is(Blocks.REDSTONE_LAMP)) {
                        return direction;
                    }
                }
            }
            return null;
        }

        void takeOff(String scheme, Consumer<MainComputerBlockEntity> settings) {
            step(5, () -> {
                List<BlockPos> order = FLIGHTS.get(id());
                plane = new LayoutPlane(id(), level, mark("plane"), LayoutPlane.layout().build(), order);
                String difference = plane.builtAs(level);
                check(difference == null, "the plane stands as designed" + (difference == null ? "" : ": " + difference));
                MainComputerBlockEntity computer = computer("computer");
                for (int i = 0; i < order.size(); i++) {
                    check(w(capture.build.mark("plane").offset(order.get(i))).equals(computer.getServoBearingPos(i)), "servo bearing " + i + " is the one the scheme expects");
                }
                wearHelmet(computer);
                scheme(computer, scheme);
                settings.accept(computer);
                computer.getGraph().getVariables().put("plane", id());
                String failure = plane.assemble();
                check(failure == null, "the Physics Assembler makes a plane" + (failure == null ? "" : ": " + failure));
            });
            step(20, () -> {
                BlockPos paired = BlockPos.of(player.getItemBySlot(EquipmentSlot.HEAD).getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getLong("LinkedComputer"));
                check(paired.equals(plane.live(PlaneLayout.COMPUTER)), "the helmet stays paired with the computer that moved into the plane");
                SeatBlock.sitDown(level, plane.live(PlaneLayout.SEAT), player);
                check(player.isPassenger(), "the pilot sits in the plane");
                plane.fuel(PlaneLayout.LEFT_ENGINE);
            });
            step(30, () -> plane.fuel(PlaneLayout.RIGHT_ENGINE));
            step(1, () -> {
                if (plane.track()) {
                    LOG.info("[ponder-world] trace {}: the plane moved to another structure", id());
                }
                String carried = plane.carried();
                check(carried == null, "every servo bearing took only its own surface" + (carried == null ? "" : ": " + carried));
                check(!plane.overstressed(), "both engines run (" + plane.power() + ")");
                plane.engage(true);
            });
        }

        void type(MainComputerBlockEntity computer, String label, double value) {
            for (AlgoNode node : computer.getGraph().getNodes().values()) {
                if (node instanceof NumberNode number && node.getLabel().startsWith(label)) {
                    number.setValue(value);
                    return;
                }
            }
            fail(id() + ": no number node called " + label);
        }

        void look(double pitch, double heading) {
            steps.add(() -> {
                mc.player.setXRot((float) -pitch);
                mc.player.setYRot((float) (heading - 180));
            });
        }

        void fly(int ticks) {
            for (int i = 0; i < ticks; i += 10) {
                boolean report = i % 50 == 0;
                step(10, () -> {
                    follow();
                    if (report) {
                        LayoutPlane.Pose pose = plane.pose();
                        LOG.info("[ponder-world] trace {}: {}", id(), String.format(java.util.Locale.ROOT, "height %.1f, speed %.1f, pitch %.0f, roll %.0f, heading %.0f, pilot aboard %s looks %.0f up at %.0f, surfaces %s",
                            pose.at().y - origin.getY() - 1, pose.speed(), pose.pitch(), pose.roll(), pose.yaw(), player.isPassenger(), AngleMath.fromMinecraftPitch(player.getXRot()), AngleMath.fromMinecraftYaw(player.getYRot()), plane.surfaces()));
                    }
                });
            }
        }

        void follow() {
            plane.track();
            Vec3 at = plane.pose().at();
            FlightGameTests.followChunks(level, at.x, at.z, 3, forced);
        }

        void flies(String where, double heading) {
            LayoutPlane.Pose pose = plane.pose();
            double height = pose.at().y - origin.getY() - 1;
            check(height > 10 && Math.abs(AngleMath.wrap180(pose.yaw() - heading)) < 15 && Math.abs(pose.roll()) < 15,
                String.format(java.util.Locale.ROOT, "the plane flies %s, where the pilot looks (heading %.0f, roll %.0f, height %.0f)", where, pose.yaw(), pose.roll(), height));
        }

        void shot(String suffix) {
            steps.add(() -> {
                mc.options.setCameraType(suffix.equals("air") ? net.minecraft.client.CameraType.THIRD_PERSON_BACK : net.minecraft.client.CameraType.FIRST_PERSON);
                wait.accept(10);
            });
            steps.add(() -> {
                String name = "world_" + id() + "_" + suffix + ".png";
                Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), message -> LOG.info("[ponder-world] shot {}", name));
                wait.accept(3);
            });
        }

        void land() {
            step(5, () -> {
                for (long key : forced) {
                    level.setChunkForced(net.minecraft.world.level.ChunkPos.getX(key), net.minecraft.world.level.ChunkPos.getZ(key), false);
                }
                player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
                player.stopRiding();
                player.teleportTo(level, origin.getX() + 7.5, origin.getY() + 30.0, origin.getZ() - 8.0, 0.0f, 38.0f);
            });
            step(40, () -> {
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
            });
        }

        void planChecks() {
            switch (id()) {
                case "example_mouse_flight" -> {
                    takeOff("mouse_flight", computer -> {
                    });
                    look(12, 0);
                    fly(160);
                    look(0, 0);
                    fly(100);
                    step(1, () -> flies("straight ahead", 0));
                    look(0, 90);
                    fly(200);
                    step(1, () -> flies("to the right", 90));
                    shot("air");
                    look(-10, -120);
                    fly(140);
                    look(5, -120);
                    fly(160);
                    step(1, () -> flies("back over the left shoulder", -120));
                    land();
                }
                case "example_waypoint_autopilot" -> {
                    Vec3 target = Vec3.atCenterOf(mark("plane")).add(120, 40, -260);
                    double[] nearest = {Double.MAX_VALUE};
                    takeOff("waypoint_autopilot", computer -> {
                        type(computer, "Waypoint X", target.x);
                        type(computer, "Waypoint Y", target.y);
                        type(computer, "Waypoint Z", target.z);
                    });
                    fly(180);
                    shot("air");
                    for (int i = 0; i < 150; i++) {
                        step(2, () -> {
                            follow();
                            nearest[0] = Math.min(nearest[0], plane.pose().at().distanceTo(target));
                        });
                    }
                    step(1, () -> check(nearest[0] < 8, String.format(java.util.Locale.ROOT, "the plane flies to the typed coordinates (nearest %.1f blocks)", nearest[0])));
                    land();
                }
                case "example_pilot_hud" -> step(120, () -> {
                    check(Math.abs(speed(mark("engine"))) > 0, "engine runs (" + speed(mark("engine")) + " rpm)");
                    scheme(computer("computer"), "pilot_hud");
                    wearHelmet(computer("computer"));
                });
                case "example_instruments" -> {
                    step(20, () -> launchShip(this::instruments));
                    List<Vec3> path = new ArrayList<>();
                    List<Long> times = new ArrayList<>();
                    for (int i = 0; i < 50; i++) {
                        step(1, () -> {
                            path.add(SableIntegrationHelper.projectOutOfSubLevel(level, Vec3.atCenterOf(mark("gyroscope").offset(ship))));
                            times.add(level.getGameTime());
                            push(4, 3, 0);
                        });
                    }
                    step(1, () -> {
                        double length = 0;
                        for (int i = 41; i < 50; i++) {
                            length += path.get(i).distanceTo(path.get(i - 1));
                        }
                        double seconds = (times.get(49) - times.get(40)) / 20.0;
                        readInstruments(length / seconds, (path.get(49).y - path.get(40).y) / seconds);
                    });
                }
                case "example_stabilizer" -> {
                    step(60, () -> launchShip(computer -> scheme(computer, "stabilizer")));
                    step(1, () -> deck(false));
                    step(25, () -> {
                        BlockPos screen = mark("screen").offset(ship);
                        check(ScreenGroups.width(level, screen) == 2 && ScreenGroups.fits(level, screen) && level.getBlockEntity(mark("computer").offset(ship)) instanceof MainComputerBlockEntity computer
                            && computer.getScreens().equals(List.of(screen)), "the 2x1 screen stays joined and linked on the moving ship (" + ScreenGroups.width(level, screen) + "x" + ScreenGroups.height(level, screen) + ")");
                    });
                    step(260, () -> engines.forEach(pos -> LayoutPlane.fuel(aboard(pos))));
                    step(1, () -> deck(true));
                    step(120, () -> pull(mark("lever").offset(ship)));
                    step(1, () -> deck(false));
                    step(160, () -> pull(mark("lever").offset(ship)));
                    step(1, () -> deck(true));
                }
                case "example_stock_exchange" -> {
                    step(5, () -> {
                        MainComputerBlockEntity computer = computer("computer");
                        scheme(computer, "stock_exchange");
                        for (AlgoNode node : computer.getGraph().getNodes().values()) {
                            if (node instanceof DisplayBoardNode board) {
                                board.setBoardPos(mark("board"));
                            }
                        }
                    });
                    step(100, () -> {
                    });
                    step(5, () -> {
                        String text = boardText(mark("board"));
                        check(text.contains("IRON") && text.contains("DIAMOND"), "the display board shows the price list");
                    });
                }
                case "example_production_stats" -> {
                    step(5, () -> {
                        scheme(computer("computer"), "production_stats");
                        if (level.getBlockEntity(mark("chest")) instanceof ChestBlockEntity chest) {
                            chest.setItem(0, new ItemStack(Items.IRON_INGOT, 6));
                        } else {
                            fail(id() + ": no chest");
                        }
                    });
                    step(600, () -> {
                        check(Math.abs(speed(mark("belt_motor"))) > 0, "belt motor runs");
                        check(level.getBlockEntity(mark("belt")) instanceof com.simibubi.create.content.kinetics.belt.BeltBlockEntity belt && belt.getMovementFacing() == Direction.EAST, "the belt carries items toward the chest");
                        check(Math.abs(speed(mark("press_motor"))) > 0, "press motor runs");
                    });
                    step(5, () -> {
                        int sheets = count(mark("output"), com.simibubi.create.AllItems.IRON_SHEET.get());
                        double total = variable(computer("computer"), "total");
                        check(sheets >= 3, "pressed sheets reach the output chest (" + sheets + ")");
                        check(total >= sheets && total <= sheets + 2, "the computer counted every item that passed the observer (" + total + ", sheets in the chest " + sheets + ")");
                        press(mark("reset"));
                    });
                    step(5, () -> check(variable(computer("computer"), "total") == 0, "the reset button clears the counter"));
                }
                case "example_radio_gate" -> {
                    BlockPos[] bar = new BlockPos[1];
                    step(5, () -> {
                        scheme(computer("computer"), "radio_gate_receiver");
                        scheme(computer("sender"), "radio_gate_sender");
                        bar[0] = mark("bar");
                    });
                    step(80, () -> {
                    });
                    step(5, () -> {
                        boolean closed = level.getBlockState(bar[0]).is(Blocks.IRON_BARS);
                        check(closed, "the gate stays closed while nobody calls" + (closed ? "" : " [" + piston() + "]"));
                        LOG.info("[ponder-world] trace {}: before the button: {}", id(), piston());
                        press(mark("button"));
                    });
                    step(10, () -> {
                        LOG.info("[ponder-world] trace {}: after the button: {}", id(), piston());
                        boolean powered = level.getBlockState(mark("gearshift")).getValue(BlockStateProperties.POWERED);
                        check(powered, "the receiver powers the gearshift after the button" + (powered ? "" : " [" + radio("computer") + "; " + radio("sender") + "]"));
                    });
                    for (int i = 1; i <= 8; i++) {
                        int t = 10 + i * 10;
                        step(10, () -> LOG.info("[ponder-world] trace {}: +{}: {}", id(), t, piston()));
                    }
                    step(10, () -> {
                        boolean open = level.getBlockState(bar[0].above(3)).is(Blocks.IRON_BARS) && level.getBlockState(bar[0]).isAir();
                        check(open, "the button opens the gate" + (open ? "" : " [" + piston() + "]"));
                    });
                    step(200, () -> {
                    });
                    step(5, () -> {
                        boolean closed = level.getBlockState(bar[0]).is(Blocks.IRON_BARS);
                        check(closed, "the gate closes again after the hold time" + (closed ? "" : " [" + piston() + "; " + radio("computer") + "]"));
                        pull(mark("transmitter_lever"));
                    });
                    step(120, () -> {
                    });
                    step(5, () -> {
                        boolean open = level.getBlockState(bar[0].above(3)).is(Blocks.IRON_BARS) && level.getBlockState(bar[0]).isAir();
                        check(open, "the Radio Transmitter opens the gate" + (open ? "" : " [" + piston() + "; " + radio("computer") + "]"));
                        pull(mark("transmitter_lever"));
                    });
                    step(220, () -> {
                    });
                    step(5, () -> check(level.getBlockState(bar[0]).is(Blocks.IRON_BARS), "the gate closes when the transmitter stops"));
                }
                case "example_radio_jammer" -> {
                    step(5, () -> {
                        scheme(computer("receiver"), "radio_gate_receiver");
                        scheme(computer("computer"), "radio_jammer");
                    });
                    step(60, () -> {
                    });
                    step(5, () -> {
                        check(lit(mark("lamp")), "the receiver hears the transmitter and lights the lamp");
                        pull(mark("lever"));
                    });
                    step(160, () -> {
                    });
                    step(5, () -> {
                        boolean dark = !lit(mark("lamp"));
                        check(dark, "the jammer silences the transmitter" + (dark ? "" : " [" + jam("computer") + "; " + radio("receiver") + "]"));
                        pull(mark("lever"));
                    });
                    step(60, () -> {
                    });
                    step(5, () -> check(lit(mark("lamp")), "the lamp lights again after the jammer stops"));
                }
                case "example_greeter" -> {
                    ArmorStand[] guest = new ArmorStand[1];
                    step(5, () -> {
                        scheme(computer("computer"), "greeter");
                        guest[0] = visitor(mark("spot"), "Steve");
                    });
                    step(40, () -> {
                    });
                    step(5, () -> {
                        check(open(mark("door")), "a guest from the list gets the door opened");
                        guest[0].discard();
                    });
                    step(40, () -> {
                    });
                    step(5, () -> {
                        check(!open(mark("door")), "the door closes when the guest is gone");
                        guest[0] = visitor(mark("spot"), "Stranger");
                    });
                    step(40, () -> {
                    });
                    step(5, () -> {
                        check(!open(mark("door")), "the door stays shut for a stranger");
                        check(level.getBlockState(mark("sensor")).getValue(SmartOpticalSensorBlock.POWERED), "the sensor sees the stranger");
                        guest[0].discard();
                    });
                }
                case "example_station_announcer" -> {
                    step(100, () -> {
                    MainComputerBlockEntity computer = computer("computer");
                    scheme(computer, "station_announcer");
                    if (level.getBlockEntity(mark("display_link")) instanceof DisplayLinkBlockEntity link) {
                        check(computer.getBlockPos().equals(link.getTargetPosition()), "the Display Link on the station targets the computer");
                    } else {
                        fail(id() + ": no display link");
                    }
                    for (AlgoNode node : computer.getGraph().getNodes().values()) {
                        if (node instanceof DisplayBoardNode board) {
                            board.setBoardPos(mark("board"));
                        }
                    }
                    computer.setDisplayLinkText(0, "Dawn Express");
                });
                    step(5, () -> {
                        check(boardText(mark("board")).contains("Dawn Express"), "the board shows the station text");
                        check(variable(computer("computer"), "count") == 1, "the text is announced once (" + variable(computer("computer"), "count") + ")");
                    });
                }
                case "example_searchlight" -> {
                    searchlight("lamp", Direction.WEST);
                    step(5, () -> {
                        scheme(computer("computer"), "searchlight");
                        wearHelmet(computer("computer"));
                        pull(mark("lever"));
                    });
                    look(0, 90);
                    step(120, () -> {
                    });
                    step(1, () -> lampPoints(Direction.EAST, "the pilot looks east"));
                    look(-5, 180);
                    step(120, () -> {
                    });
                    step(1, () -> lampPoints(Direction.SOUTH, "the pilot looks south"));
                    step(120, () -> pull(mark("lever")));
                    step(1, () -> lampPoints(Direction.NORTH, "tracking is off"));
                    step(1, () -> player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY));
                }
                case "servo_motor" -> searchlight("arm", null);
                case "transparent_screen" -> {
                    step(25, () -> {
                    BlockPos screen = mark("screen");
                    check(ScreenGroups.isMain(level.getBlockState(screen)) && ScreenGroups.width(level, screen) == 2 && ScreenGroups.height(level, screen) == 2,
                        "four screens join into one 2x2 screen (" + ScreenGroups.width(level, screen) + "x" + ScreenGroups.height(level, screen) + ")");
                    if (level.getBlockEntity(mark("computer")) instanceof MainComputerBlockEntity computer) {
                        check(computer.getScreens().equals(List.of(screen)), "the computer sees one screen, on the main block " + computer.getScreens());
                    }
                    });
                    showScreens();
                }
                case "smart_optical_sensor" -> step(20, () -> {
                    check(level.getBlockState(mark("sensor")).getValue(SmartOpticalSensorBlock.POWERED), "the sensor sees the target");
                    if (level.getBlockEntity(mark("display_link")) instanceof DisplayLinkBlockEntity link) {
                        check(mark("board").equals(link.getTargetPosition()), "the Display Link on the sensor targets the board");
                    }
                });
                case "radio_transmitter" -> step(5, () -> {
                    if (level.getBlockEntity(mark("transmitter")) instanceof RadioTransmitterBlockEntity transmitter) {
                        check(transmitter.getAttachedAntennaHeight() == 3, "the transmitter uses its 3-block antenna (" + transmitter.getAttachedAntennaHeight() + ")");
                        check("7".equals(transmitter.getChannel()) && "OPEN".equals(transmitter.getMessage()), "channel 7, message OPEN");
                    }
                });
                default -> {
                }
            }
        }

        void searchlight(String label, Direction expected) {
            step(5, () -> {
                if (level.getBlockEntity(mark("bearing")) instanceof MechanicalBearingBlockEntity bearing) {
                    CompoundTag tag = bearing.saveWithoutMetadata(level.registryAccess());
                    tag.putInt("ScrollValue", 0);
                    bearing.loadWithComponents(tag, level.registryAccess());
                }
                check(!servoMotors.isEmpty(), "servo motor linked");
                servoCommand(computer("computer"), 90);
            });
            step(160, () -> {
            });
            step(5, () -> {
                Direction found = lampSide();
                String where = found == null ? "nowhere" : found.getName();
                if (expected != null) {
                    check(found == expected, "servo angle 90 turns the " + label + " counterclockwise from north to " + expected.getName() + " (it points " + where + ")");
                } else {
                    check(found == Direction.EAST || found == Direction.WEST, "servo angle 90 turns the " + label + " a quarter turn (it points " + where + ")");
                }
            });
        }
    }
}
