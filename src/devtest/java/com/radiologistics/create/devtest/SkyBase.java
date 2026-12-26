package com.radiologistics.create.devtest;

import dev.simulated_team.simulated.content.entities.honey_glue.HoneyGlueEntity;
import dev.simulated_team.simulated.util.SimAssemblyHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

public final class SkyBase {
    private final ServerLevel level;
    private final BlockPos rearCenter;
    public int width = 9;
    public int length = 40;
    public String name = "Sky Base";
    public String deckBlock = "minecraft:smooth_stone";
    public String stripeBlock = "minecraft:yellow_concrete";
    public int stripeFromRear = 10;
    public double speed = 25;
    public Direction heading = Direction.NORTH;
    public double holdGain = 0.5;
    private Object subLevel;
    private BlockPos offset = BlockPos.ZERO;
    private double holdY;
    private String lastError = "";

    public SkyBase(ServerLevel level, BlockPos rearCenter) {
        this.level = level;
        this.rearCenter = rearCenter;
    }

    public static Direction direction(String name) {
        Direction d = Direction.byName(name.toLowerCase(java.util.Locale.ROOT));
        return d == null || d.getAxis().isVertical() ? Direction.NORTH : d;
    }

    private BlockPos local(int along, int across) {
        Direction side = heading.getClockWise();
        return rearCenter.relative(heading, along).relative(side, across);
    }

    public void build() {
        BlockState deck = TestPlane.state(deckBlock);
        BlockState stripe = TestPlane.state(stripeBlock);
        int half = width / 2;
        for (int along = 0; along < length; along++) {
            for (int across = -half; across <= half; across++) {
                level.setBlock(local(along, across), along == stripeFromRear ? stripe : deck, 2);
            }
        }
        level.addFreshEntity(new HoneyGlueEntity(level, footprint()));
    }

    public AABB footprint() {
        int half = width / 2;
        BlockPos a = local(0, -half);
        BlockPos b = local(length - 1, half);
        return new AABB(Vec3.atLowerCornerOf(a), Vec3.atLowerCornerOf(b)).expandTowards(1, 1, 1).inflate(0.01);
    }

    public Vec3 deckCenter() {
        Vec3 a = Vec3.atCenterOf(local(0, 0));
        Vec3 b = Vec3.atCenterOf(local(length - 1, 0));
        return a.add(b).scale(0.5);
    }

    public boolean assemble() {
        try {
            SimAssemblyHelper.AssemblyResult result = SimAssemblyHelper.assembleFromSingleBlock(level, rearCenter, rearCenter, true, true);
            if (result == null) {
                lastError = "base assembly returned null";
                return false;
            }
            offset = result.offset();
            subLevel = SableProbe.subLevelAt(level, rearCenter.offset(offset));
            if (subLevel == null) {
                lastError = "no base sub-level";
                return false;
            }
            if (name != null && !name.isEmpty() && !SableProbe.setName(subLevel, name)) {
                lastError = "cannot name the base";
                return false;
            }
            holdY = rearCenter.getY() + 0.5;
            return true;
        } catch (Exception e) {
            lastError = e.getClass().getSimpleName() + ": " + e.getMessage();
            return false;
        }
    }

    public Object subLevel() {
        return subLevel;
    }

    public String lastError() {
        return lastError;
    }

    public Vec3 position() {
        Vector3d p = SableProbe.posePosition(subLevel);
        return p == null ? Vec3.ZERO : new Vec3(p.x, p.y, p.z);
    }

    public Vec3 deckPoint(double along, double across) {
        BlockPos rear = rearCenter.offset(offset);
        Direction side = heading.getClockWise();
        Vec3 local = Vec3.atCenterOf(rear)
                .add(Vec3.atLowerCornerOf(heading.getNormal()).scale(along))
                .add(Vec3.atLowerCornerOf(side.getNormal()).scale(across))
                .add(0, 0.5, 0);
        return com.radiologistics.create.compat.SableIntegrationHelper.projectOutOfSubLevel(level, local);
    }

    public Vec3 velocity() {
        Vector3d v = SableProbe.linearVelocity(level, subLevel);
        return v == null ? Vec3.ZERO : new Vec3(v.x, v.y, v.z);
    }

    public void drive() {
        if (subLevel == null) return;
        Vector3d v = SableProbe.linearVelocity(level, subLevel);
        Vector3d w = SableProbe.angularVelocity(level, subLevel);
        if (v == null || w == null) return;
        double y = deckPoint(length / 2.0, 0).y - 0.5;
        double vy = Math.max(-3, Math.min(3, holdGain * (holdY - y))) + 0.275;
        Vector3d target = new Vector3d(heading.getStepX() * speed, vy, heading.getStepZ() * speed);
        SableProbe.addVelocity(level, subLevel, target.sub(v, new Vector3d()), w.negate(new Vector3d()));
    }
}
