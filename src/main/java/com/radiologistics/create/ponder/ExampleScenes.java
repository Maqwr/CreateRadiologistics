package com.radiologistics.create.ponder;

import com.radiologistics.create.block.SmartOpticalSensorBlock;
import com.radiologistics.create.block.SmartOpticalSensorBlockEntity;
import com.radiologistics.create.node.AngleMath;
import com.radiologistics.create.registry.ModBlocks;
import com.radiologistics.create.registry.ModItems;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.contraptions.piston.MechanicalPistonBlock;
import com.simibubi.create.content.contraptions.piston.MechanicalPistonBlockEntity;
import com.simibubi.create.content.contraptions.piston.MechanicalPistonHeadBlock;
import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.content.redstone.DirectedDirectionalBlock;
import com.simibubi.create.foundation.ponder.element.BeltItemElement;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.scene.PonderStoryBoard;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.PistonType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.radiologistics.create.ponder.PonderSteps.Structure;
import static com.radiologistics.create.ponder.PonderSteps.axis;
import static com.radiologistics.create.ponder.PonderSteps.computer;
import static com.radiologistics.create.ponder.PonderSteps.create;
import static com.radiologistics.create.ponder.PonderSteps.door;
import static com.radiologistics.create.ponder.PonderSteps.facing;
import static com.radiologistics.create.ponder.PonderSteps.lever;
import static com.radiologistics.create.ponder.PonderSteps.module;
import static com.radiologistics.create.ponder.PonderSteps.servoBearing;
import static com.radiologistics.create.ponder.PonderSteps.vanilla;
import static com.radiologistics.create.ponder.PonderSteps.with;

public final class ExampleScenes {
    public static final Map<String, PonderStoryBoard> SCENES = new LinkedHashMap<>();
    private static final int RADIO_BLUE = 0x4FB2FF;
    private static final int JAM_RED = 0xFF5040;

    static {
        SCENES.put("instruments", ExampleScenes::instruments);
        SCENES.put("mouse_flight", ExampleScenes::mouseFlight);
        SCENES.put("waypoint_autopilot", ExampleScenes::waypointAutopilot);
        SCENES.put("stabilizer", ExampleScenes::stabilizer);
        SCENES.put("stock_exchange", ExampleScenes::stockExchange);
        SCENES.put("production_stats", ExampleScenes::productionStats);
        SCENES.put("radio_gate", ExampleScenes::radioGate);
        SCENES.put("radio_jammer", ExampleScenes::radioJammer);
        SCENES.put("greeter", ExampleScenes::greeter);
        SCENES.put("pilot_hud", ExampleScenes::pilotHud);
        SCENES.put("station_announcer", ExampleScenes::stationAnnouncer);
        SCENES.put("searchlight", ExampleScenes::searchlight);
    }

    private ExampleScenes() {
    }

    static BlockState engine(Direction direction) {
        BlockState state = facing(PonderSteps.block("simulated:white_portable_engine", create("creative_motor")), direction);
        return with(state, BlockStateProperties.LIT, true);
    }

    static BlockState gearbox(Direction.Axis axis) {
        return axis(create("gearbox"), axis);
    }

    private static final int FLIGHT_SIZE = 15;
    private static final double HUD_SCALE = 3.75;
    private static final List<String> WIDE = List.of("mouse_flight", "waypoint_autopilot", "pilot_hud", "stabilizer");

    static String template(String id) {
        return WIDE.contains(id) ? "flight" : "example";
    }

    static BlockState shaft(Direction.Axis axis) {
        return axis(create("andesite_encased_shaft"), axis);
    }

    static BlockState cog(Direction.Axis axis) {
        return axis(create("cogwheel"), axis);
    }

    static BlockState floorButton() {
        return with(vanilla("stone_button"), BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR);
    }

    static BlockState link() {
        return create("redstone_link", Direction.UP);
    }

    private static final class Plane {
        final PlaneLayout layout = new PlaneLayout((id, fallback) -> PonderSteps.block(id, PonderSteps.block(fallback))).build();
        PonderRig.Body body;
        ElementLink<WorldSectionElement> frame;
        PonderRig.Part propeller;
        PonderRig.Part left;
        PonderRig.Part right;
        PonderRig.Part leftElevator;
        PonderRig.Part rightElevator;
        PonderRig.Part rudder;
        BlockPos root;
        Vec3 seat;

        BlockPos at(BlockPos local) {
            return root.offset(local);
        }

        void deflectElevators(PonderSteps s, float angle, int ticks) {
            s.deflect(leftElevator, angle, ticks);
            s.deflect(rightElevator, angle, ticks);
        }
    }

    private static Structure moved(Plane p, Map<BlockPos, BlockState> blocks) {
        Structure structure = new Structure();
        blocks.forEach((pos, state) -> structure.add(p.at(pos), state));
        return structure;
    }

    private static Plane plane(PonderSteps s) {
        Plane p = new Plane();
        p.root = s.at(7, 4, 0);
        p.seat = Vec3.atBottomCenterOf(p.at(PlaneLayout.SEAT)).add(0, 0.3, 0);
        Map<BlockPos, BlockState> frame = new LinkedHashMap<>(p.layout.frame);
        for (BlockPos pos : List.of(PlaneLayout.SEAT, PlaneLayout.COMPUTER)) {
            frame.put(pos, p.layout.equipment.get(pos));
        }
        p.frame = s.section(moved(p, frame), Direction.DOWN);
        p.body = s.rig.body(Vec3.atCenterOf(p.root).add(0, 0, 7), Direction.NORTH);
        p.body.sections.add(p.frame);
        Vec3 across = new Vec3(1, 0, 0);
        p.propeller = part(s, p, p.layout.propeller, PlaneLayout.PROPELLER_BEARING, new Vec3(0, 0, 1));
        p.left = part(s, p, p.layout.leftAileron, PlaneLayout.LEFT_AILERON, across);
        p.right = part(s, p, p.layout.rightAileron, PlaneLayout.RIGHT_AILERON, across);
        p.leftElevator = part(s, p, p.layout.leftElevator, PlaneLayout.LEFT_ELEVATOR, across);
        p.rightElevator = part(s, p, p.layout.rightElevator, PlaneLayout.RIGHT_ELEVATOR, across);
        p.rudder = part(s, p, p.layout.rudder, PlaneLayout.RUDDER, new Vec3(0, 1, 0));
        s.scroll(p.at(PlaneLayout.SPEED_CONTROLLER), p.layout.propellerSpeed);
        s.scroll(p.at(PlaneLayout.RIGHT_ENGINE), 1);
        PonderRig.Ground ground = s.rig.ground;
        if (ground != null) {
            ground.plane = p.body;
            int span = p.layout.wingSpan;
            int tail = p.layout.elevatorSpan;
            shadow(p, ground, 0, 0, 0, 13);
            shadow(p, ground, -span, p.layout.wingStart, span, PlaneLayout.LEFT_AILERON.getZ());
            shadow(p, ground, -tail, PlaneLayout.LEFT_ELEVATOR.getZ() - 1, tail, PlaneLayout.LEFT_ELEVATOR.getZ() + p.layout.elevatorChord - 1);
        }
        s.mark("plane", p.root);
        s.mark("computer", p.at(PlaneLayout.COMPUTER));
        s.mark("engine", p.at(PlaneLayout.LEFT_ENGINE));
        s.scene.idle(15);
        return p;
    }

    private static PonderRig.Part part(PonderSteps s, Plane p, Map<BlockPos, BlockState> blocks, BlockPos hinge, Vec3 axis) {
        return p.body.part(s.section(moved(p, blocks), Direction.DOWN), Vec3.atCenterOf(p.at(hinge)), axis);
    }

    private static void shadow(Plane p, PonderRig.Ground ground, int x0, int z0, int x1, int z1) {
        Vec3 from = Vec3.atLowerCornerOf(p.at(new BlockPos(x0, 0, z0))).add(0, 0.5, 0);
        Vec3 to = Vec3.atLowerCornerOf(p.at(new BlockPos(x1 + 1, 0, z1 + 1))).add(0, 0.5, 0);
        ground.shadow.add(new Vec3[]{from, new Vec3(to.x, from.y, from.z), to, new Vec3(from.x, from.y, to.z)});
    }

    private static void runEngines(PonderSteps s, Plane p, int ticks) {
        for (BlockPos engine : List.of(PlaneLayout.LEFT_ENGINE, PlaneLayout.RIGHT_ENGINE)) {
            s.modify(p.at(engine), st -> with(st, BlockStateProperties.LIT, true));
        }
        p.layout.rotation.forEach((pos, speed) -> s.kinetic(p.at(pos), speed));
        s.spin(p.propeller, p.layout.propellerSpeed * 0.3f, ticks);
    }

    private static void glue(PonderSteps s, Plane p, Map<BlockPos, BlockState> blocks) {
        PlaneLayout.Box box = PlaneLayout.box(blocks);
        s.glue(p.at(box.from()), p.at(box.to()), true);
    }

    private static void glueSurfaces(PonderSteps s, Plane p) {
        p.layout.surfaces().forEach(surface -> glue(s, p, surface));
    }

    private static void add(PonderSteps s, Plane p, BlockPos... blocks) {
        Structure structure = new Structure();
        for (BlockPos pos : blocks) {
            structure.add(p.at(pos), p.layout.equipment.get(pos));
        }
        s.merge(structure, p.frame, Direction.DOWN);
    }

    private static void outline(PonderSteps s, Plane p, PonderPalette palette, int ticks, BlockPos... blocks) {
        for (BlockPos pos : blocks) {
            s.outline(palette, pos, new AABB(p.at(pos)), ticks);
        }
    }

    private static void outlineSurfaces(PonderSteps s, Plane p, int ticks) {
        for (Map<BlockPos, BlockState> surface : p.layout.surfaces()) {
            PlaneLayout.Box box = PlaneLayout.box(surface);
            s.outline(PonderPalette.OUTPUT, box, new AABB(p.at(box.from())).minmax(new AABB(p.at(box.to()))), ticks);
        }
        outline(s, p, PonderPalette.GREEN, ticks, PlaneLayout.LEFT_AILERON, PlaneLayout.RIGHT_AILERON, PlaneLayout.LEFT_ELEVATOR, PlaneLayout.RIGHT_ELEVATOR, PlaneLayout.RUDDER);
    }

    private static void ready(PonderSteps s, Plane p) {
        add(s, p, PlaneLayout.ASSEMBLER);
        s.mark("assembler", p.at(PlaneLayout.ASSEMBLER));
        glueSurfaces(s, p);
        glue(s, p, p.layout.all());
    }

    private static void settle(PonderSteps s, Plane p) {
        s.fly(p.body, new Vec3(0, -0.45, 0), 0, 5.7f, 0, 14);
        s.scene.idle(20);
    }

    private static void wiggle(PonderSteps s, PonderRig.Part part, float angle) {
        s.deflect(part, angle, 8);
        s.scene.idle(10);
        s.deflect(part, 0, 8);
        s.scene.idle(6);
    }

    private static Vec3 ahead(Plane p, float heading, double distance, double y) {
        double h = Math.toRadians(heading);
        return new Vec3(p.body.pivot.x + Math.sin(h) * distance, y, p.body.pivot.z - Math.cos(h) * distance);
    }

    private static void surfaces(PonderSteps s, Plane p, float elevator, float bank, float rudder, int ticks) {
        p.deflectElevators(s, -elevator, ticks);
        s.deflect(p.left, bank, ticks);
        s.deflect(p.right, -bank, ticks);
        s.deflect(p.rudder, rudder, ticks);
    }

    private static void flip(PonderSteps s, BlockPos lever, boolean on) {
        s.modify(lever, st -> with(st, BlockStateProperties.POWERED, on));
        if (on) {
            s.scene.effects().indicateRedstone(lever);
        }
    }

    public static void mouseFlight(SceneBuilder scene, SceneBuildingUtil util) {
        PonderSteps s = PonderSteps.startOpen(scene, util, "example_mouse_flight", "Example: Mouse Flight", FLIGHT_SIZE);
        List<PonderGroundElement.Patch> runway = List.of(
            new PonderGroundElement.Patch(5, -26, 9, 14, vanilla("gray_concrete"), vanilla("white_concrete")),
            new PonderGroundElement.Patch(0, -26, 14, 14, null, null));
        s.ground(PonderGroundElement.Kind.LAND, 1.0, 0.0f, 0.0f, 0.0f, runway, List.of(), true);
        Plane p = plane(s);
        BlockPos computer = p.at(PlaneLayout.COMPUTER);
        BlockPos link = p.at(PlaneLayout.LINK);
        BlockPos module = p.at(PlaneLayout.LINK_MODULE);
        BlockPos gyro = p.at(PlaneLayout.GYROSCOPE);
        ready(s, p);
        s.say(computer, "Mouse flight: the plane turns toward wherever its pilot looks.");

        add(s, p, PlaneLayout.GYROSCOPE);
        s.cable(computer, gyro);
        s.say(gyro, "Cable a Gyroscope to the computer with its arrow toward the nose.");

        outlineSurfaces(s, p, 110);
        int text = s.tell(p.at(PlaneLayout.RUDDER), "Every control surface turns on its own Servo Bearing. Cable them in this order: left elevator, right elevator, left aileron, right aileron, rudder.");
        s.cable(computer, p.at(PlaneLayout.LEFT_ELEVATOR));
        s.cable(computer, p.at(PlaneLayout.RIGHT_ELEVATOR));
        s.cable(computer, p.at(PlaneLayout.LEFT_AILERON));
        s.cable(computer, p.at(PlaneLayout.RIGHT_AILERON));
        s.cable(computer, p.at(PlaneLayout.RUDDER));
        scene.idle(Math.max(10, text - 70));

        add(s, p, PlaneLayout.LINK_MODULE, PlaneLayout.LINK, PlaneLayout.LEVER);
        s.frequency(link, Items.LEVER, Items.COMPASS);
        s.cable(module, computer);
        s.mark("lever", p.at(PlaneLayout.LEVER));
        s.say(link, "Put a lever next to a Create Redstone Link tuned to Lever + Compass. The Redstone Link Module passes its signal to the computer.");

        s.openComputer(computer);
        s.say(computer, "Right-click the computer, press Import, choose ★ Mouse flight and press Save.");

        settle(s, p);
        ElementLink<EntityElement> pilot = s.pilot(p.seat, 0, true);
        s.ride(p.body, pilot, p.seat);
        s.use(computer, ModItems.PILOT_HELMET.get());
        BlockPos lever = p.at(PlaneLayout.LEVER);
        PonderRig.Ground ground = s.rig.ground;
        ElementLink<PonderHudElement> hud = s.hud("mouse_flight", 54, (scheme, ponder) -> {
            scheme.set("gyro", "Pitch", (double) p.body.pitch);
            scheme.set("gyro", "Roll", (double) p.body.roll);
            scheme.set("gyro", "Yaw", AngleMath.wrap180(ground.heading()));
            scheme.set("look", "pitch", (double) p.body.lookPitch);
            scheme.set("look", "yaw", AngleMath.wrap180(ground.heading() + p.body.lookYaw));
            scheme.set("engage", "value", ponder.getWorld().getBlockState(lever).getOptionalValue(BlockStateProperties.POWERED).orElse(false) ? 15.0 : 0.0);
        });
        s.say(computer, "Right-click the computer with the Pilot Helmet to pair them, put the helmet on and sit down.");

        int note = s.notice("Switch the lever on and take off: now the plane follows your view.");
        flip(s, lever, true);
        runEngines(s, p, 30);
        s.cruise(0.4f, 70);
        scene.idle(55);
        s.look(p.body, 15, 0, 15);
        surfaces(s, p, 10, 0, 0, 10);
        s.fly(p.body, new Vec3(0, 0.2, 0), 0, 12, 0, 40);
        s.altitude(3.4f, 60);
        s.bob(p.body, 0.08f, 40);
        scene.idle(Math.max(40, note - 55));

        note = s.notice("Look up to climb, down to dive, to the side to bank and turn.");
        s.look(p.body, 20, 40, 15);
        scene.idle(15);
        surfaces(s, p, 14, 16, 14, 12);
        s.fly(p.body, new Vec3(0, 0.4, 0), 40, 14, 30, 60);
        s.look(p.body, 20, 0, 60);
        s.altitude(4.2f, 70);
        scene.idle(20);
        surfaces(s, p, 6, 2, 14, 20);
        scene.idle(45);
        s.look(p.body, -10, -55, 15);
        scene.idle(15);
        surfaces(s, p, -10, -16, -14, 12);
        s.fly(p.body, new Vec3(0, 0.2, 0), -15, -8, -28, 60);
        s.look(p.body, -10, 0, 60);
        s.altitude(3.4f, 70);
        scene.idle(20);
        surfaces(s, p, -4, -2, -14, 20);
        scene.idle(45);
        s.look(p.body, 0, 15, 15);
        scene.idle(15);
        surfaces(s, p, 0, 0, 0, 20);
        s.fly(p.body, new Vec3(0, 0.3, 0), 0, 3, 0, 40);
        s.look(p.body, 0, 0, 40);
        s.altitude(3.6f, 50);
        scene.idle(Math.max(40, note - 175));
        s.note("If a surface moves the wrong way, set its sign to -1 in the scheme.");
        s.hideHud(hud);
        s.finish();
    }

    public static void waypointAutopilot(SceneBuilder scene, SceneBuildingUtil util) {
        PonderSteps s = PonderSteps.startOpen(scene, util, "example_waypoint_autopilot", "Example: Waypoint Autopilot", FLIGHT_SIZE);
        List<PonderGroundElement.Patch> runway = List.of(
            new PonderGroundElement.Patch(5, -26, 9, 14, vanilla("gray_concrete"), vanilla("white_concrete")),
            new PonderGroundElement.Patch(0, -26, 14, 14, null, null));
        PonderGroundElement.Prop waypoint = s.prop(new Structure()
            .add(s.at(0, 1, 0), vanilla("lodestone"))
            .add(s.at(0, 2, 0), vanilla("lightning_rod")), 0.5, 0x63F27A, false);
        s.ground(PonderGroundElement.Kind.LAND, 1.0, 0.0f, 0.0f, 0.0f, runway, List.of(waypoint), true);
        Plane p = plane(s);
        BlockPos computer = p.at(PlaneLayout.COMPUTER);
        BlockPos gyro = p.at(PlaneLayout.GYROSCOPE);
        ready(s, p);
        s.say(computer, "Waypoint autopilot: the plane flies by itself to the coordinates you type in.");

        add(s, p, PlaneLayout.GYROSCOPE);
        s.cable(computer, gyro);
        s.say(gyro, "Cable a Gyroscope to the computer with its arrow toward the nose.");

        outlineSurfaces(s, p, 110);
        int text = s.tell(p.at(PlaneLayout.RUDDER), "The plane is the same as in the Mouse flight example, but the order of its Servo Bearings differs: rudder, left elevator, right elevator, left aileron, right aileron.");
        s.cable(computer, p.at(PlaneLayout.RUDDER));
        s.cable(computer, p.at(PlaneLayout.LEFT_ELEVATOR));
        s.cable(computer, p.at(PlaneLayout.RIGHT_ELEVATOR));
        s.cable(computer, p.at(PlaneLayout.LEFT_AILERON));
        s.cable(computer, p.at(PlaneLayout.RIGHT_AILERON));
        scene.idle(Math.max(10, text - 70));

        s.openComputer(computer);
        s.say(computer, "Right-click the computer, press Import, choose ★ Waypoint autopilot. Type the target into the X, Y and Z number nodes and press Save.");

        settle(s, p);
        int note = s.notice("The scheme takes the plane off and climbs to the height you set.");
        runEngines(s, p, 30);
        s.cruise(0.4f, 70);
        scene.idle(55);
        surfaces(s, p, 10, 0, 0, 10);
        s.fly(p.body, new Vec3(0, 0.2, 0), 0, 12, 0, 40);
        s.altitude(3.8f, 70);
        s.bob(p.body, 0.08f, 40);
        scene.idle(Math.max(60, note - 55));
        s.fly(p.body, new Vec3(0, 0.2, 0), 0, 0, 0, 30);
        surfaces(s, p, 0, 0, 0, 20);
        s.cruise(0.24f, 40);
        scene.idle(35);

        s.drop(waypoint, ahead(p, 60, 11.0, 1));
        note = s.notice("Then it banks and turns toward the target.");
        s.pursue(p.body, waypoint, p.left, p.right, List.of(p.leftElevator, p.rightElevator), p.rudder, 6000);
        scene.idle(Math.max(60, note));
        s.note("Over the target it turns back, so it keeps circling above the point until you enter a new one.");
        s.note("If a surface moves the wrong way, put a minus on its angle in the scheme.");
        s.finish();
    }

    private static Structure boat(PonderSteps s) {
        int[] halfWidth = {0, 1, 2, 3, 4, 4, 4, 4, 4, 4, 4, 3, 0};
        BlockState planks = vanilla("spruce_planks");
        BlockState log = vanilla("stripped_spruce_log");
        Structure hull = new Structure();
        for (int x = 1; x <= 11; x++) {
            int width = halfWidth[x];
            for (int side = -width; side <= width; side++) {
                hull.add(s.at(x, 1, 6 + side), planks);
                boolean edge = Math.abs(side) == width || x == 1 || x == 11 || Math.abs(side) > halfWidth[x - 1] || Math.abs(side) > halfWidth[x + 1];
                if (edge) {
                    hull.add(s.at(x, 2, 6 + side), x == 1 || x == 11 ? log : planks);
                }
            }
        }
        return hull.add(s.at(1, 3, 6), log);
    }

    public static void instruments(SceneBuilder scene, SceneBuildingUtil util) {
        PonderSteps s = PonderSteps.startOpen(scene, util, "example_instruments", "Example: Instruments", 9);
        PonderRig.Ground sea = s.ground(PonderGroundElement.Kind.SEA, 1.2, 0.0f, 0.0f, -90.0f, List.of(), List.of(), false);
        BlockPos computer = s.at(1, 2, 5);
        BlockPos gyro = s.at(2, 2, 3);
        BlockPos speed = s.at(7, 5, 5);
        BlockPos height = s.at(4, 5, 5);
        BlockPos compass = s.at(7, 2, 5);
        BlockPos horizon = s.at(4, 2, 5);
        BlockState planks = vanilla("spruce_planks");
        BlockState log = vanilla("stripped_spruce_log");
        Structure hull = new Structure()
            .add(s.at(0, 1, 4), log)
            .fill(s.at(1, 1, 3), s.at(1, 1, 5), planks)
            .fill(s.at(2, 1, 2), s.at(7, 1, 6), planks)
            .fill(s.at(3, 4, 5), s.at(7, 4, 5), log)
            .fill(s.at(5, 2, 5), s.at(5, 6, 5), log)
            .add(computer, computer());
        ElementLink<WorldSectionElement> hullLink = s.section(hull, Direction.DOWN);
        PonderRig.Body ship = s.rig.body(s.point(4.5, 1.5, 4.5), Direction.WEST);
        ship.sections.add(hullLink);
        sea.plane = ship;
        s.rock(ship, 2, 3, 40);
        s.bob(ship, 0.06f, 40);
        s.mark("computer", computer);
        s.mark("gyroscope", gyro);
        s.mark("assembler", s.at(4, 2, 3));
        scene.rotateCameraY(50);
        scene.idle(15);
        s.say(computer, "Instruments: a speedometer, an altimeter, a compass and an artificial horizon. Each one is a small example that needs only a Gyroscope and a screen.");

        s.merge(gyro, facing(ModBlocks.GYROSCOPE_SENSOR.get(), Direction.WEST), hullLink);
        s.cable(gyro, computer);
        s.say(gyro, "Put the Gyroscope on your craft with its arrow toward the bow and cable it to the computer.");

        s.merge(panel(speed), hullLink, Direction.SOUTH);
        s.cable(speed, computer);
        s.say(speed, "Cable a Transparent Screen as well. The first one is screen 0.");

        s.openComputer(computer);
        s.say(computer, "Right-click the computer, press Import, choose ★ Speedometer and press Save.");
        s.instrument(speed, "speedometer", "speed_screen", scheme -> sail(scheme, sea, ship));
        int text = s.notice("The needle shows the speed in blocks per second. Set the end of the scale in the 'Max speed on the scale' node.");
        s.cruise(0.2f, 80);
        scene.idle(Math.max(90, text));

        s.merge(panel(height), hullLink, Direction.SOUTH);
        s.cable(height, computer);
        s.instrument(height, "altimeter", "height_screen", scheme -> sail(scheme, sea, ship));
        s.merge(panel(compass), hullLink, Direction.SOUTH);
        s.cable(compass, computer);
        s.instrument(compass, "compass", "compass_screen", scheme -> scheme.set("gyro", "Yaw", (double) AngleMath.wrap180(sea.heading())));
        s.merge(panel(horizon), hullLink, Direction.SOUTH);
        s.cable(horizon, computer);
        s.instrument(horizon, "artificial_horizon", "horizon_screen", scheme -> {
            scheme.set("gyro", "Pitch", (double) ship.pitchNow());
            scheme.set("gyro", "Roll", (double) ship.rollNow());
        });
        s.say(horizon, "★ Altimeter, ★ Compass and ★ Artificial horizon are imported the same way. For several instruments at once, cable a screen for each and pick its number in the screen node.");

        text = s.notice("The compass turns with the craft, and the horizon tilts against the waves.");
        s.rock(ship, 6, 5, 40);
        s.fly(ship, Vec3.ZERO, 25, 0, 0, 80);
        scene.idle(110);
        s.fly(ship, Vec3.ZERO, -5, 0, 0, 90);
        s.cruise(0.08f, 90);
        scene.idle(Math.max(100, text - 110));
        s.finish();
    }

    private static Structure panel(BlockPos corner) {
        return new Structure().fill(corner, corner.offset(-1, 1, 0), facing(ModBlocks.TRANSPARENT_SCREEN.get(), Direction.NORTH));
    }

    private static void sail(PonderScheme scheme, PonderRig.Ground sea, PonderRig.Body ship) {
        scheme.set("position", "x", sea.travelX * HUD_SCALE);
        scheme.set("position", "y", 63.0 + ship.position(1.0f).y * HUD_SCALE);
        scheme.set("position", "z", sea.travelZ * HUD_SCALE);
    }

    public static void stabilizer(SceneBuilder scene, SceneBuildingUtil util) {
        PonderSteps s = PonderSteps.startOpen(scene, util, "example_stabilizer", "Example: Self-Levelling Deck", 13);
        s.ground(PonderGroundElement.Kind.SEA, 1.2, 0.0f, 0.035f, -90.0f, List.of(), List.of(), false);
        BlockState planks = vanilla("spruce_planks");
        BlockPos engine = s.at(6, 3, 10);
        BlockPos pitch = s.at(6, 3, 8);
        BlockPos roll = s.at(7, 3, 6);
        BlockPos gyro = s.at(5, 6, 6);
        BlockPos computer = s.at(8, 2, 8);
        BlockPos module = s.at(8, 2, 9);
        BlockPos link = s.at(9, 2, 6);
        BlockPos lever = s.at(9, 2, 5);
        BlockPos screen = s.at(8, 3, 2);
        Structure hull = boat(s)
            .fill(s.at(5, 2, 8), s.at(6, 2, 9), planks)
            .add(engine, engine(Direction.NORTH))
            .add(s.at(6, 3, 9), gearbox(Direction.Axis.Y))
            .add(s.at(5, 3, 9), gearbox(Direction.Axis.Y))
            .add(s.at(5, 3, 8), cog(Direction.Axis.Z))
            .add(pitch, servoBearing(Direction.NORTH))
            .add(computer, computer());
        Structure cradle = new Structure()
            .add(s.at(6, 3, 7), engine(Direction.EAST))
            .add(s.at(7, 3, 7), cog(Direction.Axis.X))
            .add(roll, servoBearing(Direction.WEST));
        Structure deck = new Structure()
            .add(s.at(6, 3, 6), create("andesite_casing"))
            .add(s.at(6, 4, 6), create("andesite_casing"))
            .fill(s.at(5, 5, 5), s.at(7, 5, 7), create("andesite_casing"))
            .add(s.at(7, 6, 6), create("red_seat"));
        ElementLink<WorldSectionElement> hullLink = s.section(hull, Direction.DOWN);
        ElementLink<WorldSectionElement> cradleLink = s.section(cradle, Direction.DOWN);
        ElementLink<WorldSectionElement> deckLink = s.section(deck, Direction.DOWN);
        PonderRig.Body ship = s.rig.body(s.point(6.5, 1.5, 6.5), Direction.WEST);
        ship.sections.add(hullLink);
        Vec3 hinge = s.point(6.5, 3.5, 6.5);
        PonderRig.Body platform = s.rig.child(ship, hinge);
        platform.sections.add(deckLink);
        PonderRig.Body frame = s.rig.child(ship, hinge);
        frame.sections.add(cradleLink);
        frame.gimbal = platform;
        s.rock(ship, 6, 13, 40);
        s.bob(ship, 0.06f, 40);
        s.mark("computer", computer);
        s.mark("engine", engine);
        s.mark("pitch", pitch);
        s.mark("roll", roll);
        scene.idle(15);
        s.say(computer, "Self-levelling deck: two Servo Bearings keep a platform level while the ship rocks.");

        s.kinetic(util.select().fromTo(s.at(5, 3, 8), s.at(7, 3, 10)), 48);
        s.kinetic(util.select().fromTo(s.at(6, 3, 7), s.at(7, 3, 7)), 48);
        s.kinetic(roll, 48);
        s.glue(s.at(6, 3, 7), s.at(7, 3, 7), true);
        s.glue(s.at(7, 3, 6), s.at(7, 3, 7), true);
        s.glue(s.at(6, 3, 6), s.at(6, 4, 6), true);
        s.glue(s.at(5, 4, 5), s.at(7, 6, 7), true);
        s.outline(PonderPalette.OUTPUT, pitch, new AABB(pitch), 90);
        s.say(pitch, "The first Servo Bearing tilts the deck forward and back.");
        s.outline(PonderPalette.OUTPUT, roll, new AABB(roll), 90);
        s.say(roll, "The second one rides on the first and tilts the deck from side to side.");

        s.cable(computer, pitch);
        s.cable(computer, roll);
        s.say(pitch, "Cable the pitch bearing first and the roll bearing second: they become servo bearings 0 and 1.");

        s.merge(gyro, facing(ModBlocks.GYROSCOPE_SENSOR.get(), Direction.WEST), deckLink);
        s.cable(gyro, computer);
        s.say(gyro, "Put the Gyroscope on the deck itself, arrow toward the bow, and cable it to the computer.");

        s.merge(new Structure().fill(screen, s.at(7, 3, 2), facing(ModBlocks.TRANSPARENT_SCREEN.get(), Direction.NORTH)), hullLink, Direction.DOWN);
        s.mark("screen", screen);
        s.cable(screen, computer);
        s.screen(screen, "stabilizer_off");
        s.say(screen, "Screen 0 shows an artificial horizon.");

        s.merge(new Structure()
            .add(module, module(ModBlocks.REDSTONE_LINK_MODULE.get()))
            .add(link, link())
            .add(lever, lever()), hullLink, Direction.DOWN);
        s.frequency(link, Items.LEVER, Items.SLIME_BALL);
        s.cable(module, computer);
        s.mark("lever", lever);
        s.say(link, "Put a lever next to a Create Redstone Link tuned to Lever + Slime Ball. The Redstone Link Module passes its signal to the computer.");

        s.openComputer(computer);
        s.say(computer, "Right-click the computer, press Import, choose ★ Self-levelling deck and press Save.");

        int text = s.notice("Lever on: the bearings tilt against the waves and the deck stays level. Lever off: the deck rocks with the ship.");
        flip(s, lever, true);
        s.screen(screen, "stabilizer_tilted");
        s.follow(platform, 0, 30);
        scene.idle(30);
        s.screen(screen, "stabilizer_level");
        scene.idle(60);
        flip(s, lever, false);
        s.screen(screen, "stabilizer_off");
        s.follow(platform, 1, 30);
        scene.idle(60);
        flip(s, lever, true);
        s.screen(screen, "stabilizer_tilted");
        s.follow(platform, 0, 30);
        scene.idle(30);
        s.screen(screen, "stabilizer_level");
        scene.idle(Math.max(20, text - 180));
        s.note("If the deck tilts the wrong way, set the sign of that axis to -1.");
        s.finish();
    }

    public static void stockExchange(SceneBuilder scene, SceneBuildingUtil util) {
        PonderSteps s = PonderSteps.start(scene, util, "example_stock_exchange", "Example: Stock Exchange", 11);
        BlockPos computer = s.at(5, 1, 5);
        BlockPos module = s.at(3, 1, 5);
        BlockPos memory = s.at(7, 1, 5);
        BlockPos screen = s.at(9, 2, 8);
        BlockPos boardFrom = s.at(1, 2, 8);
        BlockPos boardTo = s.at(5, 3, 8);
        BlockPos motor = s.at(6, 2, 8);
        s.show(new Structure()
            .fill(s.at(0, 1, 9), s.at(10, 4, 9), vanilla("dark_oak_planks"))
            .fill(s.at(0, 5, 9), s.at(10, 5, 9), create("brass_casing"))
            .fill(s.at(0, 1, 8), s.at(10, 1, 8), create("brass_casing")), Direction.DOWN);
        s.put(computer, computer());
        s.mark("computer", computer);
        s.say(computer, "Stock exchange: iron, gold and diamonds change price over time, and demand pushes the price up.");

        s.put(module, module(ModBlocks.REDSTONE_LINK_MODULE.get()));
        s.cable(module, computer);
        BlockPos[] links = {s.at(2, 1, 2), s.at(5, 1, 2), s.at(8, 1, 2)};
        net.minecraft.world.item.Item[] goods = {Items.IRON_INGOT, Items.GOLD_INGOT, Items.DIAMOND};
        Structure desks = new Structure();
        for (BlockPos l : links) {
            desks.add(l, link());
            desks.add(l.north(), with(create("analog_lever", Direction.SOUTH), BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
        }
        s.show(desks, Direction.DOWN);
        for (int i = 0; i < links.length; i++) {
            s.frequency(links[i], Items.EMERALD, goods[i]);
        }
        s.mark("lever", links[0].north());
        int text = s.tell(links[1], "Each good has an Analog Lever next to a Create Redstone Link tuned to Emerald + its item. The lever's strength, 0 to 15, is the demand.");
        scene.idle(30);
        s.analog(links[0].north(), 15);
        scene.idle(10);
        s.analog(links[1].north(), 4);
        scene.idle(Math.max(20, text - 40));
        s.say(module, "The Redstone Link Module cabled to the computer hears all three links.");

        s.put(memory, module(ModBlocks.MEMORY_MODULE.get()));
        s.cable(memory, computer);
        s.say(memory, "A Memory Module opens the variables panel in the editor, where you can watch and change the prices.");

        s.show(new Structure().fill(screen, s.at(8, 3, 8), facing(ModBlocks.TRANSPARENT_SCREEN.get(), Direction.NORTH)), Direction.DOWN);
        BlockPos mount = s.at(10, 2, 8);
        s.put(mount, facing(ModBlocks.CABLE_MOUNT.get(), Direction.UP));
        s.cable(screen, mount, computer);
        s.screen(screen, "stock_chart_1");
        s.say(s.at(9, 3, 8), "Screen 0 draws the price chart.");

        s.put(motor, create("creative_motor", Direction.WEST));
        s.kinetic(motor, -16);
        BlockPos board = s.showBoard(boardFrom, boardTo, Direction.NORTH, "stock_board_1");
        s.mark("board", board);
        s.say(s.at(3, 3, 8), "A Create Display Board shows the price list. It needs no cable: type its position into the display board node.");

        s.analog(links[0].north(), 0);
        s.analog(links[1].north(), 0);
        s.analog(links[2].north(), 12);
        scene.idle(20);
        s.boardFrame(board, "stock_board_2");
        s.screen(screen, "stock_chart_2");
        scene.idle(30);

        s.openComputer(computer);
        s.say(computer, "Right-click the computer, press Import, choose ★ Stock exchange and press Save.");
        s.note("Prices drift at random, rise with demand and slowly return to their base: 10, 25 and 80.");
        s.finish();
    }

    private static int pressCycle(PonderSteps s, BlockPos start, BlockPos underPress, BlockPos press, BlockPos observer, BlockPos sender, BlockPos funnel) {
        s.create.world().createItemOnBelt(start, Direction.DOWN, new ItemStack(Items.IRON_INGOT));
        s.scene.idle(28);
        s.create.world().removeItemsFromBelt(underPress);
        ElementLink<BeltItemElement> ingot = s.create.world().createItemOnBelt(underPress, Direction.DOWN, new ItemStack(Items.IRON_INGOT));
        s.create.world().stallBeltItem(ingot, true);
        s.press(press);
        s.scene.idle(14);
        s.create.world().removeItemsFromBelt(underPress);
        ElementLink<BeltItemElement> sheet = s.create.world().createItemOnBelt(underPress, Direction.DOWN, new ItemStack(AllItems.IRON_SHEET.get()));
        s.create.world().stallBeltItem(sheet, true);
        s.scene.idle(8);
        s.create.world().stallBeltItem(sheet, false);
        s.scene.idle(18);
        s.modify(observer, st -> with(st, BlockStateProperties.POWERED, true));
        s.scene.effects().indicateRedstone(sender);
        s.scene.idle(6);
        s.modify(observer, st -> with(st, BlockStateProperties.POWERED, false));
        s.scene.idle(14);
        s.create.world().removeItemsFromBelt(funnel.west());
        s.create.world().flapFunnel(funnel, false);
        return 88;
    }

    public static void productionStats(SceneBuilder scene, SceneBuildingUtil util) {
        PonderSteps s = PonderSteps.start(scene, util, "example_production_stats", "Example: Production Statistics", 11);
        BlockPos start = s.at(1, 1, 4);
        BlockPos underPress = s.at(4, 1, 4);
        BlockPos press = s.at(4, 3, 4);
        BlockPos funnel = s.at(8, 1, 4);
        BlockPos bin = s.at(8, 0, 4);
        BlockPos chest = s.at(1, 3, 4);
        BlockPos beltMotor = s.at(7, 1, 5);
        BlockPos pressMotor = s.at(4, 3, 6);
        BlockPos observer = s.at(6, 1, 5);
        BlockPos sender = s.at(6, 1, 6);
        BlockPos reset = s.at(1, 1, 7);
        BlockPos button = s.at(2, 1, 7);
        BlockPos computer = s.at(9, 1, 6);
        BlockPos module = s.at(8, 1, 7);
        BlockPos memory = s.at(9, 1, 7);
        BlockPos screen = s.at(9, 2, 9);
        Structure line = new Structure()
            .add(chest, facing(vanilla("chest"), Direction.NORTH))
            .add(s.at(1, 2, 4), vanilla("hopper"))
            .add(funnel, create("andesite_funnel", Direction.UP))
            .fill(s.at(4, 1, 5), s.at(4, 2, 6), create("andesite_casing"))
            .add(s.at(4, 3, 5), axis(create("shaft"), Direction.Axis.Z))
            .add(pressMotor, create("creative_motor", Direction.NORTH))
            .add(press, create("mechanical_press", Direction.NORTH))
            .add(beltMotor, create("creative_motor", Direction.NORTH));
        PonderSteps.belt(line, start, Direction.EAST, 7, -1);
        s.swap(bin, facing(vanilla("chest"), Direction.NORTH));
        s.show(line, Direction.DOWN);
        s.beltData(start, Direction.EAST, 7);
        s.kinetic(util.select().fromTo(start, s.at(7, 1, 4)), -48);
        s.kinetic(beltMotor, -48);
        s.kinetic(util.select().fromTo(press, pressMotor), -64);
        s.motorSpeed(beltMotor, 48);
        s.motorSpeed(pressMotor, 64);
        s.mark("chest", chest);
        s.mark("output", bin);
        s.mark("press_motor", pressMotor);
        s.mark("belt_motor", beltMotor);
        s.mark("belt", underPress);
        int text = s.tell(press, "Production statistics: count the items a machine makes and show how many come out per minute.");
        text -= pressCycle(s, start, underPress, press, observer, sender, funnel);
        scene.idle(Math.max(10, text));

        s.show(new Structure()
            .add(observer, with(create("content_observer", Direction.NORTH), DirectedDirectionalBlock.TARGET, AttachFace.WALL))
            .add(sender, link()), Direction.DOWN);
        s.frequency(sender, Items.OBSERVER, Items.HOPPER);
        text = s.tell(observer, "Every item that passes the Smart Observer gives a pulse. The Create Redstone Link behind it, tuned to Observer + Hopper, sends it on.");
        text -= pressCycle(s, start, underPress, press, observer, sender, funnel);
        scene.idle(Math.max(10, text));

        s.put(computer, computer());
        s.put(module, module(ModBlocks.REDSTONE_LINK_MODULE.get()));
        s.cable(module, computer);
        s.mark("computer", computer);
        text = s.tell(module, "A Redstone Link Module cabled to the computer receives the pulses.");
        text -= pressCycle(s, start, underPress, press, observer, sender, funnel);
        scene.idle(Math.max(10, text));

        s.show(new Structure()
            .add(reset, link())
            .add(button, floorButton()), Direction.DOWN);
        s.frequency(reset, Items.STONE_BUTTON, Items.HOPPER);
        s.mark("reset", button);
        s.say(reset, "A button next to a link tuned to Stone Button + Hopper clears the counters.");

        s.put(memory, module(ModBlocks.MEMORY_MODULE.get()));
        s.cable(memory, computer);
        s.show(new Structure()
            .fill(s.at(8, 1, 9), s.at(9, 1, 9), create("andesite_casing"))
            .fill(screen, s.at(8, 2, 9), facing(ModBlocks.TRANSPARENT_SCREEN.get(), Direction.NORTH)), Direction.DOWN);
        s.cable(screen, computer);
        s.screen(screen, "production_stats");
        text = s.tell(s.at(9, 2, 9), "Screen 0 shows the total, the items per minute for the last five minutes and the best minute. The Memory Module lets you read the counters.");
        text -= pressCycle(s, start, underPress, press, observer, sender, funnel);
        scene.idle(Math.max(10, text));

        s.openComputer(computer);
        s.say(computer, "Right-click the computer, press Import, choose ★ Production statistics and press Save.");
        int note = s.notice("Change 'period' to set the length of one bar: 1200 ticks is one minute.");
        note -= pressCycle(s, start, underPress, press, observer, sender, funnel);
        scene.idle(Math.max(10, note));
        s.finish();
    }

    private static void gate(PonderSteps s, ElementLink<WorldSectionElement> gate, BlockPos gearshift, boolean open) {
        s.modify(gearshift, st -> with(st, BlockStateProperties.POWERED, open));
        if (open) {
            s.scene.effects().indicateRedstone(gearshift);
        }
        s.scene.world().moveSection(gate, new Vec3(0, open ? 3 : -3, 0), 30);
    }

    public static void radioGate(SceneBuilder scene, SceneBuildingUtil util) {
        PonderSteps s = PonderSteps.start(scene, util, "example_radio_gate", "Example: Radio Gate", 11);
        BlockPos piston = s.at(5, 6, 8);
        BlockPos gearshift = s.at(6, 6, 8);
        BlockPos motor = s.at(7, 6, 8);
        BlockPos receiver = s.at(6, 6, 9);
        BlockPos rxAntenna = s.at(8, 6, 9);
        BlockPos sender = s.at(2, 1, 2);
        BlockPos txAntenna = s.at(1, 1, 2);
        BlockPos senderModule = s.at(2, 1, 3);
        BlockPos button = s.at(4, 1, 2);
        BlockPos buttonLink = s.at(3, 1, 2);
        BlockPos transmitter = s.at(2, 1, 5);
        BlockPos trAntenna = s.at(1, 1, 5);
        BlockPos trLever = s.at(3, 1, 5);
        BlockState bricks = vanilla("stone_bricks");
        Structure wall = new Structure()
            .fill(s.at(0, 1, 8), s.at(3, 4, 9), bricks)
            .fill(s.at(7, 1, 8), s.at(10, 4, 9), bricks)
            .fill(s.at(4, 3, 9), s.at(6, 4, 9), bricks)
            .fill(s.at(0, 5, 9), s.at(4, 5, 9), vanilla("stone_brick_wall"))
            .fill(s.at(9, 5, 9), s.at(10, 5, 9), vanilla("stone_brick_wall"))
            .fill(s.at(5, 5, 9), s.at(8, 5, 9), bricks)
            .add(piston, with(with(create("sticky_mechanical_piston", Direction.DOWN), MechanicalPistonBlock.STATE, MechanicalPistonBlock.PistonState.EXTENDED),
                DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, true))
            .add(gearshift, axis(create("gearshift"), Direction.Axis.X))
            .add(motor, create("creative_motor", Direction.WEST))
            .add(receiver, computer());
        s.show(wall, Direction.DOWN);
        BlockState bars = with(with(vanilla("iron_bars"), BlockStateProperties.EAST, true), BlockStateProperties.WEST, true);
        ElementLink<WorldSectionElement> gateLink = s.section(new Structure()
            .fill(s.at(4, 1, 8), s.at(6, 2, 8), bars)
            .add(s.at(5, 3, 8), with(create("mechanical_piston_head", Direction.DOWN), MechanicalPistonHeadBlock.TYPE, PistonType.STICKY))
            .fill(s.at(5, 4, 8), s.at(5, 5, 8), create("piston_extension_pole", Direction.DOWN)), Direction.DOWN);
        s.kinetic(util.select().fromTo(piston, motor), 32);
        scene.world().modifyBlockEntityNBT(util.select().position(piston), MechanicalPistonBlockEntity.class, tag -> {
            tag.putFloat("Offset", 3);
            tag.putInt("ExtensionLength", 3);
        });
        s.motorSpeed(motor, -32);
        s.mark("computer", receiver);
        s.mark("sender", sender);
        s.mark("gearshift", gearshift);
        s.mark("piston", piston);
        s.mark("bar", s.at(4, 1, 8));
        s.mark("button", button);
        s.mark("transmitter_lever", trLever);
        scene.idle(10);
        s.say(receiver, "Radio gate: one computer sends a password by radio, another opens a gate when it hears it.");

        s.glue(s.at(4, 1, 8), s.at(6, 2, 8), false);
        s.outline(PonderPalette.OUTPUT, gearshift, new AABB(gearshift), 70);
        s.say(receiver, "The gate's computer touches the Gearshift of the gate. When it hears the password, it powers that side for 5 seconds and the gate opens.");

        Structure antennas = new Structure();
        s.antenna(antennas, rxAntenna, 4, false);
        s.antenna(antennas, txAntenna, 4, false);
        antennas.add(sender, computer());
        s.show(antennas, Direction.DOWN);
        s.cable(rxAntenna, receiver);
        s.cable(txAntenna, sender);
        s.say(rxAntenna, "Each computer needs an Antenna, linked like any module.");

        s.show(new Structure()
            .add(senderModule, module(ModBlocks.REDSTONE_LINK_MODULE.get()))
            .add(buttonLink, link())
            .add(button, floorButton()), Direction.DOWN);
        s.frequency(buttonLink, Items.STONE_BUTTON, Items.ENDER_PEARL);
        s.cable(senderModule, sender);
        ElementLink<PonderWaveElement> waves = s.waves(s.point(1.5, 4.8, 2.5), RADIO_BLUE, 10);
        s.say(buttonLink, "The sender broadcasts OPEN on channel 7 while a button next to a Create Redstone Link tuned to Stone Button + Ender Pearl is pressed.");

        scene.overlay().showControls(util.vector().topOf(button), Pointing.DOWN, 30).rightClick();
        flip(s, button, true);
        s.waves(waves, true);
        scene.idle(10);
        gate(s, gateLink, gearshift, true);
        scene.idle(40);
        flip(s, button, false);
        s.waves(waves, false);
        scene.idle(50);
        gate(s, gateLink, gearshift, false);
        scene.idle(35);

        Structure radio = new Structure()
            .add(transmitter, facing(ModBlocks.RADIO_TRANSMITTER.get(), Direction.UP))
            .add(trLever, lever());
        s.antenna(radio, trAntenna, 3, false);
        s.show(radio, Direction.DOWN);
        s.transmitter(transmitter, trAntenna, "7", "OPEN");
        ElementLink<PonderWaveElement> tower = s.waves(s.point(1.5, 3.8, 5.5), RADIO_BLUE, 9);
        int text = s.tell(transmitter, "A Radio Transmitter set to channel 7 and message OPEN does the same without a computer: it broadcasts while its lever is on.");
        flip(s, trLever, true);
        s.waves(tower, true);
        scene.idle(10);
        gate(s, gateLink, gearshift, true);
        scene.idle(Math.max(40, text - 50));
        flip(s, trLever, false);
        s.waves(tower, false);
        scene.idle(50);
        gate(s, gateLink, gearshift, false);
        scene.idle(30);

        s.openComputer(receiver);
        s.say(receiver, "Import ★ Radio gate: receiver on the gate computer and ★ Radio gate: sender on the other one, then press Save. Change the password on both.");
        s.finish();
    }

    public static void radioJammer(SceneBuilder scene, SceneBuildingUtil util) {
        PonderSteps s = PonderSteps.start(scene, util, "example_radio_jammer", "Example: Radio Jammer", 11);
        BlockPos computer = s.at(3, 1, 5);
        BlockPos jammer = s.at(5, 2, 5);
        BlockPos module = s.at(3, 1, 7);
        BlockPos link = s.at(2, 1, 7);
        BlockPos lever = s.at(2, 1, 8);
        BlockPos screen = s.at(3, 2, 3);
        BlockPos transmitter = s.at(9, 1, 2);
        BlockPos tower = s.at(9, 1, 1);
        BlockPos txLever = s.at(8, 1, 2);
        BlockPos receiver = s.at(8, 1, 8);
        BlockPos rxAntenna = s.at(9, 1, 8);
        BlockPos lamp = s.at(8, 1, 7);
        Structure radio = new Structure()
            .add(transmitter, facing(ModBlocks.RADIO_TRANSMITTER.get(), Direction.UP))
            .add(txLever, with(lever(), BlockStateProperties.POWERED, true))
            .add(receiver, computer())
            .add(lamp, with(vanilla("redstone_lamp"), BlockStateProperties.LIT, true));
        s.antenna(radio, tower, 4, false);
        s.antenna(radio, rxAntenna, 3, false);
        s.show(radio, Direction.DOWN);
        s.transmitter(transmitter, tower, "7", "OPEN");
        s.cable(rxAntenna, receiver);
        ElementLink<PonderWaveElement> broadcast = s.waves(s.point(9.5, 4.8, 1.5), RADIO_BLUE, 9);
        s.waves(broadcast, true);
        s.mark("receiver", receiver);
        s.mark("lamp", lamp);
        s.mark("transmitter_lever", txLever);
        s.say(lamp, "Radio jammer: a computer with a Jammer silences radio around it. Here a Radio Transmitter sends OPEN on channel 7, and a receiver computer lights the lamp while it hears it.");

        s.put(computer, computer());
        s.mark("computer", computer);
        s.put(jammer.below(), create("andesite_casing"));
        s.put(jammer, facing(ModBlocks.JAMMER.get(), Direction.UP));
        s.cable(jammer, computer);
        s.say(jammer, "Cable a Jammer to a computer. It reaches 50 blocks for every Jammer linked to the same computer.");

        s.show(new Structure()
            .add(module, module(ModBlocks.REDSTONE_LINK_MODULE.get()))
            .add(link, link())
            .add(lever, lever()), Direction.DOWN);
        s.frequency(link, Items.LEVER, Items.REDSTONE);
        s.cable(module, computer);
        s.mark("lever", lever);
        s.say(link, "A lever next to a Create Redstone Link tuned to Lever + Redstone switches it on. The jammer never blocks its own computer's links.");

        s.put(screen.below(), create("andesite_casing"));
        s.put(screen, facing(ModBlocks.TRANSPARENT_SCREEN.get(), Direction.NORTH));
        s.cable(screen, computer);
        s.screen(screen, "jammer_idle");
        s.say(screen, "Screen 0 shows JAMMING or IDLE.");

        s.openComputer(computer);
        s.say(computer, "Right-click the computer, press Import, choose ★ Radio jammer and press Save.");

        flip(s, lever, true);
        ElementLink<PonderWaveElement> jam = s.waves(s.point(5.5, 2.6, 5.5), JAM_RED, 7);
        s.waves(jam, true);
        s.screen(screen, "jammer_on");
        scene.idle(10);
        s.waves(broadcast, false);
        scene.idle(30);
        s.light(lamp, false);
        s.say(lamp, "While it is on, channels 0 to 24 go silent: the receiver hears nothing and its lamp goes out. Other Redstone Links in range stop working too.");

        flip(s, lever, false);
        s.waves(jam, false);
        s.screen(screen, "jammer_idle");
        scene.idle(10);
        s.waves(broadcast, true);
        s.light(lamp, true);
        s.note("Change the first and last channel nodes to jam other channels.");
        s.finish();
    }

    public static void greeter(SceneBuilder scene, SceneBuildingUtil util) {
        PonderSteps s = PonderSteps.start(scene, util, "example_greeter", "Example: Greeter", 11);
        BlockPos computer = s.at(6, 1, 7);
        BlockPos audio = s.at(9, 1, 6);
        BlockPos door = s.at(5, 1, 7);
        BlockPos sensor = s.at(3, 2, 6);
        BlockPos screen = s.at(8, 2, 6);
        BlockState planks = vanilla("oak_planks");
        BlockState log = vanilla("stripped_oak_log");
        Structure house = new Structure()
            .fill(s.at(1, 1, 7), s.at(9, 3, 7), planks)
            .fill(s.at(1, 1, 7), s.at(1, 3, 7), log)
            .fill(s.at(9, 1, 7), s.at(9, 3, 7), log)
            .fill(s.at(1, 1, 8), s.at(9, 4, 10), planks)
            .fill(s.at(0, 4, 7), s.at(10, 4, 7), facing(vanilla("spruce_stairs"), Direction.SOUTH))
            .add(s.at(3, 2, 7), vanilla("glass_pane"))
            .add(s.at(8, 2, 7), vanilla("glass_pane"));
        house.blocks.remove(door);
        house.blocks.remove(door.above());
        house.blocks.remove(computer);
        door(house, door, Direction.NORTH, "minecraft:spruce_door", false);
        s.show(house, Direction.DOWN);
        s.mark("door", door);
        s.mark("spot", door.north());
        s.say(door, "Greeter: a sensor watches the doorway, and the computer opens the door for guests and greets them by name.");

        s.put(sensor.below(), log);
        s.put(sensor, ModBlocks.SMART_OPTICAL_SENSOR.get().defaultBlockState().setValue(SmartOpticalSensorBlock.FACING, Direction.EAST));
        scene.world().modifyBlockEntityNBT(util.select().position(sensor), SmartOpticalSensorBlockEntity.class, tag -> tag.putInt("ScrollValue", 2));
        s.mark("sensor", sensor);
        s.say(sensor, "A Smart Optical Sensor on a post looks across the doorway. Set its range to 2 on its value panel, so it only sees the doorway.");

        s.put(computer, computer());
        s.mark("computer", computer);
        s.cable(sensor, computer);
        s.outline(PonderPalette.OUTPUT, door, new AABB(door).expandTowards(0, 1, 0), 70);
        s.say(computer, "The computer sits in the wall right next to the door. Cable the sensor to it like a module. The computer powers its west side, where the door is.");

        s.put(audio, module(ModBlocks.AUDIO_MODULE.get()));
        s.cable(audio, computer);
        s.put(screen.below(), create("andesite_casing"));
        s.put(screen, facing(ModBlocks.TRANSPARENT_SCREEN.get(), Direction.NORTH));
        s.cable(screen, computer);
        s.say(screen, "An Audio Module speaks the greeting and Screen 0 shows who is at the door.");

        s.openComputer(computer);
        s.say(computer, "Right-click the computer, press Import, choose ★ Greeter with a guest list and press Save. Put your guests' names into 'guests', separated by commas.");

        ElementLink<EntityElement> guest = s.visitor(s.point(5.5, 1, 1.5), 180);
        scene.world().modifyEntity(guest, e -> {
            if (e instanceof ArmorStand stand) {
                stand.setCustomName(Component.literal("Steve"));
                stand.setCustomNameVisible(true);
                stand.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.PLAYER_HEAD));
                ItemStack shirt = new ItemStack(Items.LEATHER_CHESTPLATE);
                shirt.set(DataComponents.DYED_COLOR, new DyedItemColor(0x2AA7A7, false));
                stand.setItemSlot(EquipmentSlot.CHEST, shirt);
                ItemStack pants = new ItemStack(Items.LEATHER_LEGGINGS);
                pants.set(DataComponents.DYED_COLOR, new DyedItemColor(0x3B3BA0, false));
                stand.setItemSlot(EquipmentSlot.LEGS, pants);
            }
        });
        s.walk(guest, s.point(5.5, 1, 6.3), 180, 40);
        scene.idle(40);
        s.modify(sensor, st -> st.setValue(SmartOpticalSensorBlock.POWERED, true));
        scene.world().modifyBlockEntity(sensor, SmartOpticalSensorBlockEntity.class, be -> be.setTargetDistance(1.6f));
        scene.idle(5);
        s.open(door, true);
        s.screen(screen, "greeter_welcome");
        s.notes(Vec3.atCenterOf(audio).add(0, 0.6, 0), 4);
        s.say(door, "A guest from the list gets the door opened and a spoken welcome.");
        s.modify(sensor, st -> st.setValue(SmartOpticalSensorBlock.POWERED, false));
        scene.world().modifyBlockEntity(sensor, SmartOpticalSensorBlockEntity.class, be -> be.setTargetDistance(0));
        s.walk(guest, s.point(5.5, 1, 8.6), 180, 25);
        scene.idle(25);
        s.hide(guest);
        s.open(door, false);
        s.screen(screen, "[]");
        scene.idle(10);

        ElementLink<EntityElement> zombie = s.mob(EntityType.ZOMBIE, s.point(5.5, 1, 1.5), 180);
        s.walk(zombie, s.point(5.5, 1, 6.2), 180, 45);
        scene.idle(45);
        s.modify(sensor, st -> st.setValue(SmartOpticalSensorBlock.POWERED, true));
        scene.world().modifyBlockEntity(sensor, SmartOpticalSensorBlockEntity.class, be -> be.setTargetDistance(1.6f));
        s.screen(screen, "greeter_denied");
        s.notes(Vec3.atCenterOf(audio).add(0, 0.6, 0), 3);
        s.outline(PonderPalette.RED, door, new AABB(door).expandTowards(0, 1, 0), 60);
        s.say(door, "Anyone else hears that access is denied, and the door stays shut.");
        s.walk(zombie, s.point(5.5, 1, 6.2), 0, 10);
        scene.idle(10);
        s.modify(sensor, st -> st.setValue(SmartOpticalSensorBlock.POWERED, false));
        scene.world().modifyBlockEntity(sensor, SmartOpticalSensorBlockEntity.class, be -> be.setTargetDistance(0));
        s.screen(screen, "[]");
        s.walk(zombie, s.point(5.5, 1, 0.6), 0, 45);
        scene.idle(45);
        s.hide(zombie);
        s.finish();
    }

    public static void pilotHud(SceneBuilder scene, SceneBuildingUtil util) {
        PonderSteps s = PonderSteps.startOpen(scene, util, "example_pilot_hud", "Example: Pilot HUD", FLIGHT_SIZE);
        PonderGroundElement.Prop home = s.prop(new Structure()
            .fill(s.at(12, 1, 12), s.at(14, 1, 14), vanilla("yellow_concrete"))
            .add(s.at(13, 2, 13), vanilla("lodestone")), 1.5, 0xFFD24A, false);
        s.ground(PonderGroundElement.Kind.LAND, 1.0, 2.0f, 0.2f, 0.0f, List.of(), List.of(home), false);
        Plane p = plane(s);
        BlockPos computer = p.at(PlaneLayout.COMPUTER);
        runEngines(s, p, 20);
        s.bob(p.body, 0.1f, 30);
        ElementLink<EntityElement> pilot = s.pilot(p.seat, 0, true);
        s.ride(p.body, pilot, p.seat);
        s.say(computer, "Pilot HUD: the Pilot Helmet visor shows altitude, speed, heading and the way home.");

        s.use(computer, ModItems.PILOT_HELMET.get());
        s.say(computer, "Right-click the computer with the Pilot Helmet to pair them, then wear the helmet. No module is needed.");

        s.openComputer(computer);
        s.say(computer, "Right-click the computer, press Import, choose ★ Pilot HUD and press Save.");

        s.drop(home, ahead(p, 0, 18.0, 1));
        PonderRig.Ground ground = s.rig.ground;
        ElementLink<PonderHudElement> hud = s.hud("pilot_hud", 88, (scheme, ponder) -> {
            scheme.set("pos", "x", ground.travelX * HUD_SCALE);
            scheme.set("pos", "y", 64.0 + ground.altitude * 16.0);
            scheme.set("pos", "z", ground.travelZ * HUD_SCALE);
            scheme.set("look", "pitch", (double) p.body.lookPitch);
            scheme.set("look", "yaw", AngleMath.wrap180(ground.heading() + p.body.lookYaw));
            if (home.at != null) {
                scheme.number("home_x", (home.at.x - p.body.pivot.x) * HUD_SCALE);
                scheme.number("home_z", (home.at.z - p.body.pivot.z) * HUD_SCALE);
            }
        });
        int note = s.notice("Type your home into the home x, y and z nodes. The needle turns toward it, and HOME shows how far it is.");
        s.look(p.body, -20, 0, 20);
        scene.idle(Math.max(100, note));
        s.look(p.body, 0, 0, 15);

        note = s.notice("Fly fast below the 'floor' height and the helmet says 'Pull up'.");
        s.altitude(0.3f, 60);
        s.cruise(0.3f, 40);
        scene.idle(55);
        s.notes(p.seat.add(0, 1.3, 0), 4);
        scene.idle(30);
        s.altitude(2.0f, 70);
        scene.idle(45);
        s.cruise(0.2f, 30);
        scene.idle(Math.max(40, note - 130));
        s.hideHud(hud);
        s.finish();
    }

    public static void stationAnnouncer(SceneBuilder scene, SceneBuildingUtil util) {
        PonderSteps s = PonderSteps.start(scene, util, "example_station_announcer", "Example: Station Announcer", 11);
        BlockPos computer = s.at(7, 1, 2);
        BlockPos audio = s.at(8, 1, 2);
        BlockPos station = s.at(4, 1, 3);
        BlockPos displayLink = s.at(4, 2, 3);
        BlockPos boardFrom = s.at(1, 2, 5);
        BlockPos boardTo = s.at(1, 3, 9);
        BlockPos motor = s.at(1, 2, 10);
        Structure tracks = new Structure()
            .fill(s.at(0, 1, 4), s.at(10, 1, 4), with(create("track"), com.simibubi.create.content.trains.track.TrackBlock.SHAPE, com.simibubi.create.content.trains.track.TrackShape.XO))
            .fill(s.at(0, 1, 5), s.at(10, 1, 7), vanilla("polished_andesite"))
            .fill(s.at(0, 1, 8), s.at(2, 1, 10), vanilla("polished_andesite"))
            .add(station, create("track_station"));
        s.show(tracks, Direction.DOWN);
        s.put(computer, computer());
        s.mark("computer", computer);
        s.say(computer, "Station announcer: the computer reads a train station and announces the next train.");

        s.use(computer, com.simibubi.create.AllBlocks.DISPLAY_LINK.get());
        s.put(displayLink, create("display_link", Direction.UP));
        s.displayTarget(displayLink, computer);
        s.mark("display_link", displayLink);
        s.outline(PonderPalette.INPUT, station, new AABB(station), 60);
        s.outline(PonderPalette.OUTPUT, computer, new AABB(computer), 60);
        s.say(displayLink, "Right-click the computer with a Create Display Link, then place the link on the Train Station. The station's text now goes to the computer.");

        s.put(audio, module(ModBlocks.AUDIO_MODULE.get()));
        s.cable(audio, computer);
        s.say(audio, "Each new text is read out once through the Audio Module.");

        s.put(motor, create("creative_motor", Direction.NORTH));
        s.kinetic(motor, -16);
        BlockPos board = s.showBoard(boardFrom, boardTo, Direction.WEST, "station_board_1");
        s.mark("board", board);
        s.create.world().flashDisplayLink(displayLink);
        s.notes(Vec3.atCenterOf(audio).add(0, 0.6, 0), 3);
        s.say(s.at(1, 3, 7), "The computer also prints the text on a Create Display Board and counts the announcements. Type the board's position into the display board node.");

        BlockState bogey = axis(create("small_bogey"), Direction.Axis.X);
        Structure train = new Structure()
            .add(s.at(2, 2, 4), bogey)
            .add(s.at(5, 2, 4), bogey)
            .fill(s.at(1, 3, 4), s.at(6, 3, 4), create("railway_casing"))
            .add(s.at(1, 4, 4), create("controls", Direction.WEST))
            .fill(s.at(4, 4, 4), s.at(6, 4, 4), create("railway_casing"))
            .add(s.at(2, 4, 4), vanilla("glass"))
            .add(s.at(3, 4, 4), vanilla("glass"));
        ElementLink<WorldSectionElement> trainLink = s.section(train, Direction.DOWN);
        scene.world().moveSection(trainLink, new Vec3(5, 0, 0), 0);
        int text = s.notice("When a train arrives, the station text changes: the board updates and the new text is announced.");
        scene.idle(20);
        scene.world().moveSection(trainLink, new Vec3(-5, 0, 0), 70);
        s.create.world().animateBogey(s.at(2, 2, 4), -5, 70);
        s.create.world().animateBogey(s.at(5, 2, 4), -5, 70);
        scene.idle(70);
        s.create.world().animateTrainStation(station, true);
        s.boardFrame(board, "station_board_2");
        s.create.world().flashDisplayLink(displayLink);
        s.notes(Vec3.atCenterOf(audio).add(0, 0.6, 0), 4);
        scene.idle(Math.max(20, text - 90));

        s.openComputer(computer);
        s.say(computer, "Right-click the computer, press Import, choose ★ Station announcer and press Save.");
        s.finish();
    }

    public static void searchlight(SceneBuilder scene, SceneBuildingUtil util) {
        PonderSteps s = PonderSteps.start(scene, util, "example_searchlight", "Example: Searchlight", 11);
        BlockPos computer = s.at(2, 1, 3);
        BlockPos motor = s.at(5, 1, 5);
        BlockPos servo = s.at(5, 3, 5);
        BlockPos bearing = s.at(5, 4, 5);
        BlockPos lamp = s.at(5, 5, 4);
        BlockPos power = s.at(5, 5, 5);
        BlockPos module = s.at(2, 1, 5);
        BlockPos link = s.at(1, 1, 6);
        BlockPos lever = s.at(1, 1, 7);
        BlockState bricks = vanilla("stone_bricks");
        s.show(new Structure()
            .fill(s.at(4, 1, 4), s.at(6, 2, 6), bricks)
            .add(motor, create("creative_motor", Direction.UP))
            .add(s.at(5, 2, 5), axis(create("shaft"), Direction.Axis.Y))
            .fill(s.at(2, 1, 8), s.at(4, 1, 9), vanilla("polished_andesite")), Direction.DOWN);
        s.put(computer, computer());
        s.mark("computer", computer);
        s.say(computer, "Searchlight: a lamp on a bearing turns to wherever the helmet wearer looks.");

        s.put(servo, facing(ModBlocks.SERVO_MOTOR.get(), Direction.UP));
        s.put(bearing, create("mechanical_bearing", Direction.UP));
        s.bearingMode(bearing, 2);
        s.kinetic(util.select().fromTo(motor, s.at(5, 2, 5)), 32);
        s.mark("servo", servo);
        s.mark("bearing", bearing);
        s.say(servo, "A Servo Motor under the bearing turns the lamp to exact angles.");

        ElementLink<WorldSectionElement> head = s.section(new Structure()
            .add(power, vanilla("redstone_block"))
            .add(lamp, with(vanilla("redstone_lamp"), BlockStateProperties.LIT, true)), Direction.DOWN);
        PonderRig.Body tower = s.rig.body(s.point(5.5, 5.0, 5.5), Direction.NORTH);
        PonderRig.Part turn = tower.part(head, s.point(5.5, 5.0, 5.5), new Vec3(0, 1, 0));
        scene.idle(10);
        s.glue(lamp, power, false);

        s.cable(servo, computer);
        s.say(servo, "Cable the Servo Motor to the computer: it becomes servo motor 0.");

        ElementLink<EntityElement> pilot = s.pilot(s.point(3.5, 2, 8.5), 0, false);
        PonderRig.Body watcher = s.rig.body(s.point(3.5, 2, 8.5), Direction.NORTH);
        s.ride(watcher, pilot, s.point(3.5, 2, 8.5));
        s.use(computer, ModItems.PILOT_HELMET.get());
        s.say(computer, "Right-click the computer with the Pilot Helmet to pair them.");

        s.show(new Structure()
            .add(module, module(ModBlocks.REDSTONE_LINK_MODULE.get()))
            .add(link, link())
            .add(lever, lever()), Direction.DOWN);
        s.frequency(link, Items.LEVER, Items.GLOWSTONE_DUST);
        s.cable(module, computer);
        s.mark("lever", lever);
        s.say(link, "A lever next to a Create Redstone Link tuned to Lever + Glowstone Dust switches tracking on. Off, the lamp turns back to its zero heading.");

        s.openComputer(computer);
        s.say(computer, "Right-click the computer, press Import, choose ★ Searchlight that follows your look and press Save.");

        flip(s, lever, true);
        int text = s.notice("Lever on: look around and the lamp turns with you.");
        s.kinetic(util.select().fromTo(servo, bearing), 16);
        s.look(watcher, 0, 90, 19);
        s.deflect(turn, -90, 19);
        s.create.world().rotateBearing(bearing, -90, 19);
        scene.idle(30);
        s.look(watcher, -5, -45, 28);
        s.deflect(turn, 45, 28);
        s.create.world().rotateBearing(bearing, 135, 28);
        scene.idle(35);
        s.kinetic(util.select().fromTo(servo, bearing), 0);
        scene.idle(Math.max(10, text - 65));

        flip(s, lever, false);
        s.kinetic(util.select().fromTo(servo, bearing), -16);
        s.deflect(turn, 0, 10);
        s.create.world().rotateBearing(bearing, -45, 10);
        scene.idle(10);
        s.kinetic(util.select().fromTo(servo, bearing), 0);
        s.note("Set 'zero heading' to the compass heading the lamp faces when the motor is at 0: 0 north, 90 east.");
        s.finish();
    }
}
