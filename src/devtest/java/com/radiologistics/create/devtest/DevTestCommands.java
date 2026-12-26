package com.radiologistics.create.devtest;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

@EventBusSubscriber(modid = "radiologistics")
public final class DevTestCommands {
    public static final int SPAWN_DISTANCE = 12;
    public static final int DEFAULT_TARGET_DISTANCE = 250;
    public static final int BASE_AHEAD = 120;
    public static final int BASE_BELOW = 8;
    public static final double BASE_SPEED = 25;

    private static final List<Build> BUILDS = new ArrayList<>();
    private static final List<SkyBase> BASES = new ArrayList<>();
    private static PlaneSession last;
    private static SkyBase lastBase;

    private DevTestCommands() {
    }

    public static PlaneSession last() {
        return last;
    }

    public static SkyBase lastBase() {
        return lastBase;
    }

    private record Build(PlaneSession session, CommandSourceStack source, String ready) {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        Iterator<Build> it = BUILDS.iterator();
        while (it.hasNext()) {
            Build build = it.next();
            PlaneSession.State state = build.session().tick();
            if (state == PlaneSession.State.READY) {
                say(build.source(), build.ready());
                it.remove();
            } else if (state == PlaneSession.State.FAILED) {
                say(build.source(), "Plane setup failed: " + build.session().failure());
                it.remove();
            }
        }
        for (SkyBase base : BASES) base.drive();
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        BUILDS.clear();
        BASES.clear();
        lastBase = null;
        last = null;
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("rltest")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("plane").executes(DevTestCommands::spawn))
                .then(Commands.literal("deckplane").executes(DevTestCommands::spawnDeckPlane))
                .then(Commands.literal("skybase").executes(ctx -> spawnBase(ctx, BASE_SPEED, "Sky Base"))
                        .then(Commands.argument("speed", DoubleArgumentType.doubleArg(0, 40))
                                .executes(ctx -> spawnBase(ctx, DoubleArgumentType.getDouble(ctx, "speed"), "Sky Base"))
                                .then(Commands.argument("name", StringArgumentType.greedyString())
                                        .executes(ctx -> spawnBase(ctx, DoubleArgumentType.getDouble(ctx, "speed"),
                                                StringArgumentType.getString(ctx, "name")))))));
    }

    private static void say(CommandSourceStack source, String text) {
        source.sendSuccess(() -> Component.literal(text), false);
        FlightRecorder.LOG.info("[rltest] {}", text);
    }

    private static BlockPos planeOrigin(CommandSourceStack source) {
        Vec3 at = source.getPosition();
        int ox = (int) Math.floor(at.x);
        int oz = (int) Math.floor(at.z) - SPAWN_DISTANCE;
        return new BlockPos(ox, source.getLevel().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ox, oz), oz);
    }

    private static int spawn(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos origin = planeOrigin(source);
        int ox = origin.getX();
        int oy = origin.getY();
        int oz = origin.getZ();
        AutopilotScheme scheme = new AutopilotScheme();
        scheme.targetX = ox;
        scheme.targetY = oy;
        scheme.targetZ = oz - DEFAULT_TARGET_DISTANCE;
        if (!startPlane(source, origin, scheme.build(), false,
                "Plane ready. Sit in the seat, set target_x, target_y and target_z on the computer, then flip the lever to fly.")) return 0;
        say(source, String.format(Locale.US, "Building the plane at %d %d %d, nose north. Default target: %d %d %d.",
                ox, oy, oz, ox, oy, oz - DEFAULT_TARGET_DISTANCE));
        return 1;
    }

    private static int spawnDeckPlane(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos origin = planeOrigin(source);
        CarrierScheme scheme = new CarrierScheme();
        scheme.cruiseY = Math.min(origin.getY() + 60, 300);
        if (!startPlane(source, origin, scheme.build(), true,
                String.format(Locale.US, "Deck plane ready. Name your carrier with a Simulated Nameplate, put the same name into carrier_name on the computer (default: Sky Base) and set deck_height, aim_back, deck_length and deck_width for its deck. Flip the lever: it searches straight ahead at the height where it was let go, never below cruise_y %d; the radar sees only 20 blocks up and down.", (int) scheme.cruiseY))) return 0;
        say(source, String.format(Locale.US, "Building the deck plane at %d %d %d, nose north, radar on the nose.",
                origin.getX(), origin.getY(), origin.getZ()));
        return 1;
    }

    private static boolean startPlane(CommandSourceStack source, BlockPos origin, CompoundTag graph, boolean radar, String ready) {
        ServerLevel level = source.getLevel();
        PlaneSession session = new PlaneSession(level, origin, graph, "rltest");
        if (radar) {
            session.plane().radar = true;
            session.plane().relayout();
        }
        AABB box = session.plane().bounds();
        for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ),
                BlockPos.containing(box.maxX - 1, box.maxY + 2, box.maxZ - 1))) {
            if (!level.getBlockState(p).canBeReplaced()) {
                say(source, String.format(Locale.US, "Not enough free space north of you: %d %d %d is blocked.", p.getX(), p.getY(), p.getZ()));
                return false;
            }
        }
        BUILDS.add(new Build(session, source, ready));
        last = session;
        return true;
    }

    private static int spawnBase(CommandContext<CommandSourceStack> ctx, double speed, String name) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = source.getLevel();
        Vec3 at = source.getPosition();
        Direction heading = Direction.fromYRot(source.getRotation().y);
        BlockPos rear = BlockPos.containing(at.x + heading.getStepX() * BASE_AHEAD, at.y - BASE_BELOW, at.z + heading.getStepZ() * BASE_AHEAD);
        SkyBase base = new SkyBase(level, rear);
        base.heading = heading;
        base.speed = speed;
        base.name = name.strip();
        AABB box = base.footprint();
        for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ),
                BlockPos.containing(box.maxX - 1, box.maxY - 1, box.maxZ - 1))) {
            if (!level.getBlockState(p).canBeReplaced()) {
                say(source, String.format(Locale.US, "Not enough free space for the sky base: %d %d %d is blocked.", p.getX(), p.getY(), p.getZ()));
                return 0;
            }
        }
        base.build();
        if (!base.assemble()) {
            say(source, "Sky base setup failed: " + base.lastError());
            return 0;
        }
        BASES.add(base);
        lastBase = base;
        say(source, String.format(Locale.US, "Sky base '%s' at %d %d %d, flying %s at %.0f m/s.",
                base.name, rear.getX(), rear.getY(), rear.getZ(), heading.getName(), speed));
        return 1;
    }
}
