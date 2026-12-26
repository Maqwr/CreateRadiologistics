package com.radiologistics.create.ponder;

import com.radiologistics.create.link.LinkPorts;
import com.radiologistics.create.block.AntennaBlock;
import com.radiologistics.create.block.SmartOpticalSensorBlock;
import com.radiologistics.create.block.SmartOpticalSensorBlockEntity;
import com.radiologistics.create.registry.ModBlocks;
import com.radiologistics.create.registry.ModItems;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import static com.radiologistics.create.ponder.PonderSteps.Structure;
import static com.radiologistics.create.ponder.PonderSteps.computer;
import static com.radiologistics.create.ponder.PonderSteps.create;
import static com.radiologistics.create.ponder.PonderSteps.facing;
import static com.radiologistics.create.ponder.PonderSteps.lever;
import static com.radiologistics.create.ponder.PonderSteps.vanilla;
import static com.radiologistics.create.ponder.PonderSteps.with;

public class RadiologisticsPonderScenes {
    private static final int RADIO_BLUE = 0x4FB2FF;

    public static void radioTransmitterScene(SceneBuilder scene, SceneBuildingUtil util) {
        PonderSteps s = PonderSteps.start(scene, util, "radio_transmitter", "Radio Transmitter", 7);
        BlockPos transmitter = s.at(3, 1, 3);
        BlockPos antenna = s.at(5, 1, 3);
        BlockPos lever = s.at(3, 1, 2);
        s.put(transmitter, facing(ModBlocks.RADIO_TRANSMITTER.get(), Direction.UP));
        s.mark("transmitter", transmitter);
        s.mark("antenna", antenna);
        s.mark("lever", lever);
        s.say(transmitter, "The Radio Transmitter broadcasts a text message on a radio channel while it gets redstone power.");

        scene.overlay().showControls(util.vector().topOf(transmitter), Pointing.DOWN, 40).rightClick();
        scene.idle(20);
        s.say(transmitter, "Right-click it to set the channel, a number from 0 to 255, and the message.");

        s.use(transmitter, ModItems.ANTENNA.get());
        s.put(antenna, ModBlocks.ANTENNA.get().defaultBlockState());
        s.transmitter(transmitter, antenna, "7", "OPEN");
        s.outline(PonderPalette.OUTPUT, transmitter, new AABB(transmitter), 60);
        s.say(antenna, "To pair an Antenna, right-click the transmitter with it, then place the Antenna within 16 blocks.");

        BlockState segment = ModBlocks.ANTENNA.get().defaultBlockState();
        s.put(antenna.above(), segment.setValue(AntennaBlock.TYPE, AntennaBlock.AntennaSegmentType.MIDDLE));
        s.put(antenna.above(2), segment.setValue(AntennaBlock.TYPE, AntennaBlock.AntennaSegmentType.TOP));
        s.say(antenna.above(2), "Stack more Antenna blocks to raise the range: 100 blocks plus 150 for every block of height, up to 3000.");

        s.put(lever, lever());
        s.modify(lever, st -> with(st, BlockStateProperties.POWERED, true));
        scene.effects().indicateRedstone(lever);
        ElementLink<PonderWaveElement> waves = s.waves(s.point(5.5, 3.8, 3.5), RADIO_BLUE, 6);
        s.waves(waves, true);
        s.say(lever, "While the lever is on, it keeps sending the message. Computers with an Antenna hear it on the same channel.");
        s.modify(lever, st -> with(st, BlockStateProperties.POWERED, false));
        s.waves(waves, false);
        s.finish();
    }

    public static void networkScene(SceneBuilder scene, SceneBuildingUtil util) {
        PonderSteps s = PonderSteps.start(scene, util, "network_scene", "Linking Modules to the Computer", 7);
        BlockPos computer = s.at(1, 1, 1);
        BlockPos mount = s.at(4, 1, 1);
        BlockPos module = s.at(4, 1, 3);
        BlockPos radioComputer = s.at(1, 1, 5);
        BlockPos gyro = s.at(5, 1, 5);

        s.put(computer, PonderSteps.computer());
        s.say(computer, "The Main Computer runs your node scheme. Modules give it sensors and outputs, and placing one never links it.");

        s.put(module, PonderSteps.facing(ModBlocks.REDSTONE_LINK_MODULE.get(), Direction.UP));
        s.use(computer, ModItems.WIRE.get());
        s.use(module, ModItems.WIRE.get());
        s.cable(module, computer);
        s.say(module, "Right-click the computer's port with a Signal Cable, then the module's port. Both ports must be empty.");

        s.put(mount, PonderSteps.facing(ModBlocks.CABLE_MOUNT.get(), Direction.UP));
        s.cable(module, mount, computer);
        s.say(mount, "Right-click Cable Mounts on the way to route the cable. A cable reaches 24 blocks and costs one Signal Cable per two blocks.");

        s.put(radioComputer, PonderSteps.computer());
        s.put(gyro, PonderSteps.facing(ModBlocks.GYROSCOPE_SENSOR.get(), Direction.NORTH));
        s.use(radioComputer, ModItems.VACUUM_TUBE.get());
        s.put(radioComputer, PonderSteps.tube(PonderSteps.computer()));
        s.use(gyro, ModItems.VACUUM_TUBE.get());
        s.put(gyro, PonderSteps.tube(PonderSteps.facing(ModBlocks.GYROSCOPE_SENSOR.get(), Direction.NORTH)));
        s.say(gyro, "For a radio link, right-click both ports with a Vacuum Tube.");

        s.use(gyro, ModItems.TUNING_FORK.get());
        s.radio(gyro, radioComputer);
        s.say(radioComputer, "Hold right-click on one tube with the Tuning Fork and release it on the other. Radio links reach 16 blocks.");

        s.note("A port holds either cables or a tube, never both.");

        s.use(mount, com.simibubi.create.AllItems.WRENCH.get());
        s.say(mount, "Take a cable down with a Wrench or Shears. Sneak-right-click a tube with an empty hand to pull it out; its radio links break.");

        BlockPos displayLink = s.at(3, 1, 5);
        s.put(displayLink, PonderSteps.create("display_link", Direction.UP));
        s.say(displayLink, "Blocks from other mods have no port and take both kinds of link, like a Display Link or a Network Controller from Create Radars.");

        BlockPos board = s.at(6, 1, 1);
        s.put(board, PonderSteps.create("display_board", Direction.NORTH));
        s.say(board, "A Display Board needs no link: set its position on the display board node to print train-station style text.");

        s.note("A Cannon Mount from Create Big Cannons can be linked too, to read its current pitch and yaw angles.");
        s.finish();
    }

    public static void screenScene(SceneBuilder scene, SceneBuildingUtil util) {
        PonderSteps s = PonderSteps.start(scene, util, "transparent_screen", "Transparent Screen", 7);
        BlockPos computer = s.at(6, 1, 3);
        BlockPos screen = s.at(4, 1, 5);
        BlockPos corner = s.at(3, 2, 5);
        BlockState screenState = facing(ModBlocks.TRANSPARENT_SCREEN.get(), Direction.NORTH);
        s.put(computer, computer());
        s.put(screen, screenState);
        s.say(screen, "The Transparent Screen shows what a scheme draws on it: shapes, text, charts and camera images.");

        s.use(computer, ModItems.WIRE.get());
        s.use(screen, ModItems.WIRE.get());
        s.cable(computer, screen);
        s.say(screen, "Cable it to the computer. Screens are numbered in link order: the first one you link is screen 0 in the screen node.");

        s.screen(screen, "stock_chart_1");
        s.say(screen, "Here the ★ Stock exchange example draws its price chart.");
        scene.idle(10);

        Structure joined = new Structure().fill(screen, corner, screenState);
        s.swap(screen, joined.blocks.remove(screen));
        s.show(joined, Direction.DOWN);
        s.screen(screen, "stock_chart_2");
        s.outline(PonderPalette.FAST, screen, new AABB(screen).minmax(new AABB(corner)).inflate(0.02), 90);
        s.say(corner, "Put more screens next to it or on top. A full rectangle, like 2x1, 2x2 or 3x3, joins into one big screen with one picture.");
        scene.rotateCameraY(145);
        scene.idle(25);
        s.outline(PonderPalette.OUTPUT, "port", LinkPorts.localSocketBox(screenState).move(screen).inflate(0.02), 90);
        s.say(screen, "A joined screen has one port, on its bottom corner block. The cable stays plugged in, and the scheme still sees one screen.");
        s.mark("screen", screen);
        s.mark("computer", computer);
        s.finish();
    }

    public static void helmetScene(SceneBuilder scene, SceneBuildingUtil util) {
        PonderSteps s = PonderSteps.start(scene, util, "pilot_helmet", "Pilot Helmet", 7);
        BlockPos computer = s.at(3, 1, 2);
        s.put(computer, computer());
        s.say(computer, "The Pilot Helmet shows a scheme's pictures on its visor: text, gauges and camera images.");

        s.use(computer, ModItems.PILOT_HELMET.get());
        s.outline(PonderPalette.OUTPUT, computer, new AABB(computer), 60);
        s.say(computer, "Right-click the computer with the helmet to pair them. The helmet needs no cable.");

        Vec3 feet = s.point(3.5, 1, 4.5);
        ElementLink<EntityElement> wearer = s.pilot(feet, 0, false);
        PonderRig.Body body = s.rig.body(feet, Direction.NORTH);
        s.ride(body, wearer, feet);
        ElementLink<PonderHudElement> hud = s.hud("pilot_hud", 88, (scheme, ponder) -> {
            scheme.set("pos", "x", 0.0);
            scheme.set("pos", "y", 72.0);
            scheme.set("pos", "z", 0.0);
            scheme.set("look", "pitch", (double) body.lookPitch);
            scheme.set("look", "yaw", (double) body.lookYaw);
            scheme.number("home_y", 72.0);
            scheme.number("home_z", -24.0);
        });
        int text = s.notice("Wear it on your head. Helmet nodes draw on the visor, play sounds in it and read where you look.");
        scene.idle(30);
        s.look(body, 0, 60, 30);
        scene.idle(45);
        s.look(body, 0, -60, 40);
        scene.idle(55);
        s.look(body, 0, 0, 30);
        scene.idle(Math.max(40, text - 130));
        s.hideHud(hud);
        s.finish();
    }

    public static void servoMotorScene(SceneBuilder scene, SceneBuildingUtil util) {
        PonderSteps s = PonderSteps.start(scene, util, "servo_motor", "Servo Motor", 7);
        BlockPos computer = s.at(1, 1, 3);
        BlockPos motor = s.at(4, 1, 3);
        BlockPos servo = s.at(4, 2, 3);
        BlockPos bearing = s.at(4, 3, 3);
        s.show(new Structure().add(motor, create("creative_motor", Direction.UP)), Direction.DOWN);
        s.put(servo, facing(ModBlocks.SERVO_MOTOR.get(), Direction.UP));
        s.kinetic(motor, 32);
        s.say(servo, "The Servo Motor passes rotation from its back to its front, and a computer decides how.");

        s.put(computer, computer());
        s.mark("computer", computer);
        s.cable(servo, computer);
        s.say(computer, "Cable it to the computer like any module.");

        s.put(bearing, create("mechanical_bearing", Direction.UP));
        s.bearingMode(bearing, 2);
        s.mark("servo", servo);
        s.mark("bearing", bearing);
        ElementLink<WorldSectionElement> arm = s.section(new Structure()
            .add(s.at(4, 4, 3), create("andesite_casing"))
            .add(s.at(4, 4, 2), create("andesite_casing"))
            .add(s.at(4, 4, 1), vanilla("redstone_lamp")), Direction.DOWN);
        PonderRig.Body base = s.rig.body(s.point(4.5, 4.0, 3.5), Direction.NORTH);
        PonderRig.Part turn = base.part(arm, s.point(4.5, 4.0, 3.5), new Vec3(0, 1, 0));
        scene.idle(10);
        s.glue(s.at(4, 4, 1), s.at(4, 4, 3), false);
        scene.idle(10);

        int text = s.tell(servo, "The Servo Rotation node sets the output speed as a share of the input: 1 is full speed, 0 stops, -1 runs in reverse.");
        s.kinetic(util.select().fromTo(servo, bearing), 32);
        s.spin(turn, 9.6f, 10);
        scene.idle(50);
        s.kinetic(util.select().fromTo(servo, bearing), -16);
        s.spin(turn, -4.8f, 10);
        scene.idle(Math.max(30, text - 50));
        s.kinetic(util.select().fromTo(servo, bearing), 0);
        s.spin(turn, 0, 10);
        scene.idle(10);
        s.deflect(turn, 0, 20);
        scene.idle(20);

        text = s.tell(bearing, "The Servo Angle node turns the output to an exact angle and holds it there.");
        s.kinetic(util.select().fromTo(servo, bearing), 16);
        s.deflect(turn, 90, 19);
        scene.idle(19);
        s.kinetic(util.select().fromTo(servo, bearing), 0);
        scene.idle(30);
        s.kinetic(util.select().fromTo(servo, bearing), -16);
        s.deflect(turn, -45, 28);
        scene.idle(28);
        s.kinetic(util.select().fromTo(servo, bearing), 0);
        scene.idle(Math.max(20, text - 77));
        s.finish();
    }

    public static void smartOpticalSensorScene(SceneBuilder scene, SceneBuildingUtil util) {
        PonderSteps s = PonderSteps.start(scene, util, "smart_optical_sensor", "Smart Optical Sensor", 7);
        BlockPos sensor = s.at(1, 2, 3);
        BlockPos target = s.at(5, 2, 3);
        BlockPos computer = s.at(1, 1, 5);
        BlockPos displayLink = s.at(1, 3, 3);
        BlockPos boardFrom = s.at(3, 2, 5);
        BlockPos boardTo = s.at(4, 2, 5);
        BlockPos motor = s.at(5, 2, 5);
        BlockState sensorState = ModBlocks.SMART_OPTICAL_SENSOR.get().defaultBlockState().setValue(SmartOpticalSensorBlock.FACING, Direction.EAST);
        s.put(sensor.below(), vanilla("stripped_oak_log"));
        s.put(sensor, sensorState);
        s.say(sensor, "The Smart Optical Sensor looks straight out of its lens and reports the first block or creature it sees.");

        s.show(new Structure().add(target.below(), vanilla("stripped_oak_log")).add(target, vanilla("target")), Direction.DOWN);
        s.modify(sensor, st -> st.setValue(SmartOpticalSensorBlock.POWERED, true));
        scene.world().modifyBlockEntity(sensor, SmartOpticalSensorBlockEntity.class, be -> be.setTargetDistance(3.0f));
        scene.effects().indicateRedstone(sensor);
        s.say(target, "While it sees something it gives a redstone signal and marks the spot with a red dot.");

        scene.overlay().showControls(util.vector().blockSurface(sensor, Direction.UP), Pointing.DOWN, 40).rightClick();
        scene.idle(10);
        s.say(sensor, "Hold right-click on its value box to set the range, from 1 to 500 blocks.");

        s.put(computer, computer());
        s.cable(sensor, computer);
        s.say(computer, "Cable it to a computer like a module. The Display Link node then reads the name of what it sees.");

        s.put(displayLink, create("display_link", Direction.UP));
        s.show(new Structure().add(motor.below(), create("andesite_casing")).add(motor, create("creative_motor", Direction.WEST)), Direction.DOWN);
        s.kinetic(motor, -16);
        BlockPos board = s.showBoard(boardFrom, boardTo, Direction.NORTH, null);
        s.mark("sensor", sensor);
        s.mark("display_link", displayLink);
        s.mark("board", board);
        s.displayTarget(displayLink, board);
        s.boardText(board, "Target");
        s.create.world().flashDisplayLink(displayLink);
        s.say(displayLink, "A Create Display Link placed on the sensor can also print that name on a Display Board.");
        s.finish();
    }
}
