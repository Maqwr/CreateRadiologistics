package com.radiologistics.create.devtest;

import com.radiologistics.create.block.GyroscopeSensorBlock;
import com.radiologistics.create.block.GyroscopeSensorBlockEntity;
import com.radiologistics.create.block.MainComputerBlockEntity;
import com.radiologistics.create.compat.SableIntegrationHelper;
import com.radiologistics.create.node.AngleMath;
import com.radiologistics.create.node.EvaluationContext;
import com.radiologistics.create.node.nodes.GyroscopeNode;
import com.radiologistics.create.registry.ModBlocks;
import dev.simulated_team.simulated.content.entities.honey_glue.HoneyGlueEntity;
import dev.simulated_team.simulated.util.SimAssemblyHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.joml.Quaterniond;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@GameTestHolder("radiologistics")
@PrefixGameTestTemplate(false)
public final class GyroscopeGameTests {
    private static final Direction[] ARROWS = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
    private static final double HEADING = 35.0;
    private static final int STEP = 10;

    private GyroscopeGameTests() {
    }

    private record Turn(String name, boolean aroundX, double bank, int angle) {
        Quaterniond rotation() {
            Quaterniond q = new Quaterniond().rotationAxis(Math.toRadians(-HEADING), 0, 1, 0);
            double angle = Math.toRadians(this.angle);
            if (aroundX) q.mul(new Quaterniond().rotationAxis(Math.toRadians(-bank), 0, 0, 1)).mul(new Quaterniond().rotationAxis(angle, 1, 0, 0));
            else q.mul(new Quaterniond().rotationAxis(Math.toRadians(-bank), 1, 0, 0)).mul(new Quaterniond().rotationAxis(angle, 0, 0, 1));
            return q;
        }
    }

    @GameTest(template = "empty", timeoutTicks = 2400)
    public static void gyroscope(GameTestHelper helper) {
        String scenario = FlightGameTests.scenario();
        if (!scenario.equals("features") && !scenario.equals("gyroscope")) {
            helper.succeed();
            return;
        }
        ServerLevel level = helper.getLevel();
        FlightGameTests.forceArea(level, 500, 500, 532, 532);
        awaitEntities(helper, level, 600);
    }

    private static void awaitEntities(GameTestHelper helper, ServerLevel level, int ticksLeft) {
        if (level.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(new BlockPos(516, 0, 516)))) {
            helper.runAfterDelay(5, () -> run(helper, level));
            return;
        }
        if (ticksLeft <= 0) {
            helper.fail("the gyroscope test area did not load");
            return;
        }
        java.util.concurrent.locks.LockSupport.parkNanos(10_000_000L);
        helper.runAfterDelay(1, () -> awaitEntities(helper, level, ticksLeft - 1));
    }

    private static void run(GameTestHelper helper, ServerLevel level) {
        FeatureGameTests.Check check = new FeatureGameTests.Check();
        BlockPos o = new BlockPos(516, FlightGameTests.groundY(level, 516, 516) + 30, 516);
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) level.setBlock(o.offset(x, 0, z), Blocks.IRON_BLOCK.defaultBlockState(), 3);
        }
        BlockPos computerPos = o.above();
        MainComputerBlockEntity computer = FeatureGameTests.computer(level, computerPos);
        List<BlockPos> gyros = new ArrayList<>();
        for (Direction arrow : ARROWS) {
            BlockPos pos = computerPos.relative(arrow, 2);
            level.setBlock(pos, ModBlocks.GYROSCOPE_SENSOR.get().defaultBlockState().setValue(GyroscopeSensorBlock.FACING, arrow), 3);
            check.that(FeatureGameTests.radioLink(level, computer, pos), "the gyroscope with its arrow to the " + arrow + " links");
            gyros.add(pos);
        }
        level.addFreshEntity(new HoneyGlueEntity(level, new AABB(o).inflate(3, 0, 3).expandTowards(0, 2, 0)));

        BlockPos offset;
        try {
            SimAssemblyHelper.AssemblyResult result = SimAssemblyHelper.assembleFromSingleBlock(level, o, o, true, true);
            offset = result == null ? null : result.offset();
        } catch (Exception e) {
            helper.fail("assembly failed: " + e);
            return;
        }
        if (offset == null) {
            helper.fail("the platform did not assemble");
            return;
        }
        BlockPos movedComputer = computerPos.offset(offset);
        Object sub = SableProbe.subLevelAt(level, movedComputer);
        check.that(sub != null && level.getBlockEntity(movedComputer) instanceof MainComputerBlockEntity, "the platform becomes a moving structure");
        List<BlockPos> moved = gyros.stream().map(p -> p.offset(offset)).toList();

        List<Turn> turns = new ArrayList<>();
        for (double bank : new double[]{0, 3}) {
            for (boolean aroundX : new boolean[]{true, false}) {
                String name = "loop around " + (aroundX ? "X" : "Z") + (bank == 0 ? "" : " with a 3 degree bank");
                for (int angle = 0; angle <= 360; angle += STEP) turns.add(new Turn(name, aroundX, bank, angle));
            }
        }
        double[] worst = new double[3];
        List<String> wrong = new ArrayList<>();
        step(helper, level, check, sub, movedComputer, moved, turns, 0, worst, wrong);
    }

    private static void step(GameTestHelper helper, ServerLevel level, FeatureGameTests.Check check, Object sub, BlockPos computerPos,
                             List<BlockPos> gyros, List<Turn> turns, int index, double[] worst, List<String> wrong) {
        if (index >= turns.size()) {
            check.that(wrong.isEmpty(), String.format(Locale.ROOT, "pitch, roll and yaw follow full loops on a moving structure, worst error %.2f / %.2f / %.2f %s",
                    worst[0], worst[1], worst[2], wrong.subList(0, Math.min(8, wrong.size()))));
            FlightRecorder.LOG.info("[gyroscope] {} checks passed, {} failed", check.passed, check.failures.size());
            if (check.failures.isEmpty()) helper.succeed();
            else helper.fail(String.join("; ", check.failures));
            return;
        }
        Turn turn = turns.get(index);
        if (!SableProbe.turnTo(level, sub, turn.rotation())) {
            helper.fail("the structure could not be turned");
            return;
        }
        helper.runAfterDelay(1, () -> {
            for (int i = 0; i < ARROWS.length; i++) read(level, computerPos, gyros.get(i), i, turn, worst, wrong);
            step(helper, level, check, sub, computerPos, gyros, turns, index + 1, worst, wrong);
        });
    }

    private static void read(ServerLevel level, BlockPos computerPos, BlockPos gyroPos, int i, Turn turn, double[] worst, List<String> wrong) {
        MainComputerBlockEntity computer = (MainComputerBlockEntity) level.getBlockEntity(computerPos);
        GyroscopeSensorBlockEntity gyro = (GyroscopeSensorBlockEntity) level.getBlockEntity(gyroPos);
        if (computer == null || gyro == null) {
            wrong.add(turn.name + " " + turn.angle + ": block entity missing");
            return;
        }
        Direction arrow = ARROWS[i];
        GyroscopeNode node = new GyroscopeNode("probe", 0, 0);
        node.setGyroIndex(i);
        EvaluationContext context = new EvaluationContext(level, computerPos, computer, computer.getGraph());
        double pitch = FeatureGameTests.num(node.evaluate("Pitch", Map.of(), context));
        double roll = FeatureGameTests.num(node.evaluate("Roll", Map.of(), context));
        double yaw = FeatureGameTests.num(node.evaluate("Yaw", Map.of(), context));

        boolean along = (arrow.getAxis() == Direction.Axis.Z) == turn.aroundX;
        int sign = arrow == Direction.NORTH || arrow == Direction.EAST ? 1 : -1;
        double tolerance = turn.bank == 0 ? 0.5 : 4.0;
        double wantPitch = along ? sign * turn.angle : 0;
        double wantRoll = along ? 0 : (turn.aroundX ? 1 : -1) * sign * turn.angle;
        double wantYaw = HEADING + arrow.getOpposite().toYRot();
        if (!turn.aroundX && along) wantPitch = sign * turn.angle;
        double pitchError = Math.abs(AngleMath.wrap180(pitch - wantPitch));
        double rollError = Math.abs(AngleMath.wrap180(roll - wantRoll));
        double yawError = Math.abs(AngleMath.wrap180(yaw - wantYaw));

        Vec3 center = SableIntegrationHelper.projectOutOfSubLevel(level, Vec3.atCenterOf(gyroPos));
        Vec3 nose = SableIntegrationHelper.projectOutOfSubLevel(level, Vec3.atCenterOf(gyroPos.relative(arrow))).subtract(center);
        boolean noseAgrees = Math.abs(nose.y - Math.sin(Math.toRadians(pitch))) < 0.1;

        double[] q = gyro.getWorldQuaternion(level);
        double[] old = GyroscopeSensorBlockEntity.computeOrientation(q[0], q[1], q[2], q[3], arrow);
        FlightRecorder.LOG.info(String.format(Locale.ROOT, "[gyroscope] %s %3d arrow %-5s nose %+.2f | before %7.1f %7.1f %7.1f | now %7.1f %7.1f %7.1f",
                turn.name, turn.angle, arrow, nose.y, old[0], old[1], old[2], pitch, roll, yaw));
        if (turn.bank != 0 && !along) return;
        worst[0] = Math.max(worst[0], pitchError);
        worst[1] = Math.max(worst[1], rollError);
        worst[2] = Math.max(worst[2], turn.bank == 0 ? yawError : 0);
        double yawTolerance = turn.bank == 0 ? 0.5 : 20.0;
        if (pitchError > tolerance || rollError > (turn.bank == 0 ? 0.5 : 20.0) || yawError > yawTolerance || !noseAgrees) {
            wrong.add(String.format(Locale.ROOT, "%s %d arrow %s: %.1f %.1f %.1f nose %.2f", turn.name, turn.angle, arrow, pitch, roll, yaw, nose.y));
        }
    }
}
