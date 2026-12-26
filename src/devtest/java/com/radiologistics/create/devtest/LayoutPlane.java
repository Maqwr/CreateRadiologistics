package com.radiologistics.create.devtest;

import com.radiologistics.create.block.GyroscopeSensorBlockEntity;
import com.radiologistics.create.block.IServoBearing;
import com.radiologistics.create.block.MainComputerBlockEntity;
import com.radiologistics.create.compat.SableIntegrationHelper;
import com.radiologistics.create.link.LinkRequests;
import com.radiologistics.create.link.ModuleLinker;
import com.radiologistics.create.ponder.PlaneLayout;
import com.radiologistics.create.registry.ModItems;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.redstone.link.LinkBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import dev.eriksonn.aeronautics.content.blocks.propeller.bearing.propeller_bearing.PropellerBearingBlockEntity;
import dev.simulated_team.simulated.content.blocks.physics_assembler.PhysicsAssemblerBlockEntity;
import dev.simulated_team.simulated.content.blocks.portable_engine.PortableEngineBlockEntity;
import dev.simulated_team.simulated.content.entities.honey_glue.HoneyGlueEntity;
import dev.simulated_team.simulated.util.extra_kinetics.ExtraKinetics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class LayoutPlane {
    public record Pose(Vec3 at, Vector3d velocity, double pitch, double roll, double yaw) {
        public double speed() {
            return velocity.length();
        }
    }

    private static final PlaneLayout.Palette PALETTE = (id, fallback) -> {
        ResourceLocation key = ResourceLocation.parse(id);
        return BuiltInRegistries.BLOCK.get(BuiltInRegistries.BLOCK.containsKey(key) ? key : ResourceLocation.parse(fallback)).defaultBlockState();
    };

    public final String name;
    public final PlaneLayout layout;
    final ServerLevel level;
    final BlockPos origin;
    private final List<BlockPos> bearingOrder;
    private final Set<Object> known = new HashSet<>();
    private BlockPos offset = BlockPos.ZERO;
    private Object subLevel;

    public LayoutPlane(String name, ServerLevel level, BlockPos origin, PlaneLayout layout, List<BlockPos> bearingOrder) {
        this.name = name;
        this.level = level;
        this.origin = origin;
        this.layout = layout;
        this.bearingOrder = bearingOrder;
    }

    public static PlaneLayout layout() {
        return new PlaneLayout(PALETTE);
    }

    private BlockPos at(BlockPos local) {
        return origin.offset(local);
    }

    public BlockPos live(BlockPos local) {
        return origin.offset(local).offset(offset);
    }

    public BlockEntity be(BlockPos local) {
        return MainComputerBlockEntity.resolveBlockEntity(level, live(local));
    }

    public MainComputerBlockEntity computer() {
        return be(PlaneLayout.COMPUTER) instanceof MainComputerBlockEntity c ? c : null;
    }

    public MainComputerBlockEntity placedComputer() {
        return (MainComputerBlockEntity) level.getBlockEntity(at(PlaneLayout.COMPUTER));
    }

    public Object subLevel() {
        return subLevel;
    }

    public void place() {
        Map<BlockPos, BlockState> blocks = layout.all();
        blocks.forEach((pos, state) -> level.setBlock(at(pos), state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
        blocks.forEach((pos, state) -> level.blockUpdated(at(pos), state.getBlock()));
        scroll(PlaneLayout.SPEED_CONTROLLER, layout.propellerSpeed);
        scroll(PlaneLayout.RIGHT_ENGINE, 1);
    }

    private void scroll(BlockPos local, int value) {
        BlockEntity be = level.getBlockEntity(at(local));
        CompoundTag tag = be.saveWithoutMetadata(level.registryAccess());
        tag.putInt("ScrollValue", value);
        be.loadWithComponents(tag, level.registryAccess());
    }

    public String wire(Player player, CompoundTag scheme) {
        MainComputerBlockEntity computer = placedComputer();
        player.moveTo(Vec3.atCenterOf(at(PlaneLayout.COMPUTER)).add(0, 2, 0));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.WIRE.get(), 64));
        List<BlockPos> modules = new ArrayList<>(List.of(PlaneLayout.GYROSCOPE));
        modules.addAll(bearingOrder);
        modules.add(PlaneLayout.LINK_MODULE);
        for (BlockPos module : modules) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.WIRE.get(), 64));
            LinkRequests.handle(player, InteractionHand.MAIN_HAND, at(module), at(PlaneLayout.COMPUTER), List.of());
            if (!ModuleLinker.isLinked(level, computer, at(module))) {
                return "no cable to " + module.toShortString();
            }
        }
        BlockEntity link = level.getBlockEntity(at(PlaneLayout.LINK));
        LinkBehaviour frequency = link == null ? null : BlockEntityBehaviour.get(link, LinkBehaviour.TYPE);
        if (frequency == null) {
            return "no redstone link";
        }
        frequency.setFrequency(true, new ItemStack(Items.LEVER));
        frequency.setFrequency(false, new ItemStack(Items.COMPASS));
        load(computer, scheme);
        glue(PlaneLayout.box(layout.all()));
        layout.surfaces().forEach(surface -> glue(PlaneLayout.box(surface)));
        return null;
    }

    public void load(MainComputerBlockEntity computer, CompoundTag scheme) {
        computer.getGraph().loadNBT(scheme);
        computer.getGraph().getVariables().put("plane", name);
        computer.updateListeners();
        computer.setChanged();
    }

    private void glue(PlaneLayout.Box box) {
        level.addFreshEntity(new HoneyGlueEntity(level, new AABB(at(box.from())).minmax(new AABB(at(box.to())))));
    }

    public String builtAs(Level built) {
        for (Map.Entry<BlockPos, BlockState> entry : layout.all().entrySet()) {
            Block wanted = entry.getValue().getBlock();
            Block found = built.getBlockState(at(entry.getKey())).getBlock();
            boolean optional = built.getBlockState(at(entry.getKey())).isAir() && layout.equipment.containsKey(entry.getKey());
            if (wanted != found && !optional) {
                return "wants " + wanted + " at " + entry.getKey().toShortString() + " but found " + found;
            }
        }
        return null;
    }

    public String assemble() {
        known.addAll(SableProbe.allSubLevels(level));
        if (!(level.getBlockEntity(at(PlaneLayout.ASSEMBLER)) instanceof PhysicsAssemblerBlockEntity assembler)) {
            return "no physics assembler";
        }
        assembler.assembleOrDisassemble();
        locate();
        return subLevel == null ? "the assembler made no moving structure" : null;
    }

    public boolean track() {
        return computer() == null && locate();
    }

    private boolean locate() {
        boolean found = false;
        for (Object sub : SableProbe.allSubLevels(level)) {
            if (known.contains(sub)) continue;
            for (var chunk : SableProbe.plotChunks(sub)) {
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof MainComputerBlockEntity computer && name.equals(computer.getGraph().getVariables().get("plane"))) {
                        offset = be.getBlockPos().subtract(at(PlaneLayout.COMPUTER));
                        subLevel = sub;
                        found = true;
                    }
                }
            }
        }
        if (found) {
            known.add(subLevel);
        }
        return found;
    }

    public void fuel(BlockPos local) {
        fuel(be(local));
    }

    static void fuel(BlockEntity be) {
        if (be instanceof PortableEngineBlockEntity engine) {
            engine.inventory.slot.setStack(new ItemStack(Items.COAL_BLOCK, 16));
            engine.setChanged();
        }
    }

    public String rotation() {
        StringBuilder out = new StringBuilder();
        for (BlockPos pos : layout.frame.keySet()) {
            BlockEntity be = be(pos);
            if (be instanceof ExtraKinetics extra && extra.getExtraKinetics() != null) {
                be = extra.getExtraKinetics();
            }
            if (be instanceof KineticBlockEntity kinetic) {
                out.append(pos.getX()).append(' ').append(pos.getY()).append(' ').append(pos.getZ()).append('=').append(Math.round(kinetic.getSpeed())).append("; ");
            }
        }
        return out.toString();
    }

    public void engage(boolean on) {
        BlockPos pos = live(PlaneLayout.LEVER);
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof LeverBlock lever && state.getValue(LeverBlock.POWERED) != on) {
            lever.pull(state, level, pos, null);
        }
    }

    public IServoBearing bearing(BlockPos local) {
        return be(local) instanceof IServoBearing bearing ? bearing : null;
    }

    public String surfaces() {
        StringBuilder out = new StringBuilder();
        for (BlockPos pos : bearingOrder) {
            IServoBearing bearing = bearing(pos);
            out.append(bearing == null ? "?" : String.format(Locale.US, "%.0f/%.0f", bearing.getTargetAngleFromComputer(), bearing.getActualCurrentAngle())).append(' ');
        }
        return out.toString().trim();
    }

    public String carried() {
        List<Map<BlockPos, BlockState>> surfaces = layout.surfaces();
        List<BlockPos> hinges = List.of(PlaneLayout.LEFT_AILERON, PlaneLayout.RIGHT_AILERON, PlaneLayout.LEFT_ELEVATOR, PlaneLayout.RIGHT_ELEVATOR, PlaneLayout.RUDDER);
        for (int i = 0; i < hinges.size(); i++) {
            IServoBearing bearing = bearing(hinges.get(i));
            if (bearing == null || !bearing.isAssembled()) {
                return "servo bearing " + hinges.get(i).toShortString() + " did not take its surface";
            }
            for (BlockPos pos : surfaces.get(i).keySet()) {
                if (!level.getBlockState(live(pos)).isAir()) {
                    return "servo bearing " + hinges.get(i).toShortString() + " left " + pos.toShortString() + " behind";
                }
            }
        }
        for (Map.Entry<BlockPos, BlockState> entry : layout.frame.entrySet()) {
            if (level.getBlockState(live(entry.getKey())).isAir()) {
                return "a surface tore " + entry.getKey().toShortString() + " off the airframe";
            }
        }
        return null;
    }

    public boolean overstressed() {
        return !(be(PlaneLayout.LEFT_ENGINE) instanceof KineticBlockEntity engine) || engine.getSpeed() == 0 || engine.isOverStressed();
    }

    public String power() {
        PropellerBearingBlockEntity propeller = be(PlaneLayout.PROPELLER_BEARING) instanceof PropellerBearingBlockEntity p ? p : null;
        KineticBlockEntity engine = be(PlaneLayout.LEFT_ENGINE) instanceof KineticBlockEntity k ? k : null;
        String stress = "?";
        if (engine != null) {
            CompoundTag tag = engine.saveWithoutMetadata(level.registryAccess()).getCompound("Network");
            stress = String.format(Locale.US, "%.0f/%.0f", tag.getFloat("Stress"), tag.getFloat("Capacity"));
        }
        return String.format(Locale.US, "engine %.0f rpm, propeller %.0f rpm, sails %.0f, thrust %.0f, stress %s, overstressed %s",
            engine == null ? 0 : engine.getSpeed(), propeller == null ? 0 : propeller.getSpeed(), propeller == null ? 0 : propeller.totalSailPower,
            propeller == null ? 0 : propeller.getScaledThrust(), stress, engine != null && engine.isOverStressed());
    }

    public String mass() {
        Vector3d center = SableProbe.centerOfMass(subLevel);
        Vector3d local = center == null ? new Vector3d() : center.sub(live(BlockPos.ZERO).getX(), live(BlockPos.ZERO).getY(), live(BlockPos.ZERO).getZ(), new Vector3d());
        double[] inertia = SableProbe.inertiaDiagonal(subLevel);
        return String.format(Locale.US, "mass %.2f, center (%.2f, %.2f, %.2f), inertia (%.0f, %.0f, %.0f)", SableProbe.mass(subLevel), local.x, local.y, local.z, inertia[0], inertia[1], inertia[2]);
    }

    public Pose pose() {
        double[] attitude = be(PlaneLayout.GYROSCOPE) instanceof GyroscopeSensorBlockEntity gyro ? gyro.getOrientation(level) : new double[]{Double.NaN, Double.NaN, Double.NaN};
        Vector3d velocity = SableProbe.linearVelocity(level, subLevel);
        return new Pose(SableIntegrationHelper.projectOutOfSubLevel(level, Vec3.atCenterOf(live(PlaneLayout.GYROSCOPE))),
            velocity == null ? new Vector3d() : velocity, attitude[0], attitude[1], attitude[2]);
    }
}
