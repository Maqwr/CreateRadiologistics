package com.radiologistics.create.devtest;

import com.radiologistics.create.block.BaseModuleBlockEntity;
import com.radiologistics.create.block.GyroscopeSensorBlockEntity;
import com.radiologistics.create.block.IServoBearing;
import com.radiologistics.create.block.MainComputerBlockEntity;
import com.radiologistics.create.compat.SableIntegrationHelper;
import com.simibubi.create.content.redstone.link.LinkBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import dev.propulsionteam.propulsionsimulated.content.thruster.vector_thruster.VectorRedstoneLinkBehaviour;
import dev.propulsionteam.propulsionsimulated.content.thruster.vector_thruster.VectorThrusterBlockEntity;
import dev.simulated_team.simulated.content.blocks.portable_engine.PortableEngineBlockEntity;
import dev.simulated_team.simulated.content.entities.honey_glue.HoneyGlueEntity;
import dev.simulated_team.simulated.util.SimAssemblyHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class TestPlane {
    public static final String ENGAGE_FREQ_1 = "minecraft:lever";
    public static final String ENGAGE_FREQ_2 = "minecraft:compass";
    public static final String VECTOR_FREQ_1 = "minecraft:feather";
    public static final String[] VECTOR_SIDES = {"west", "east", "down", "up"};
    public static final String[] VECTOR_FREQ_2 = {"minecraft:red_dye", "minecraft:green_dye", "minecraft:blue_dye", "minecraft:yellow_dye"};
    public static final String THROTTLE_FREQ_1 = "minecraft:feather";
    public static final String THROTTLE_FREQ_2 = "minecraft:white_dye";
    public static final String[] BEARING_NAMES = {"flap_left", "flap_right"};
    public static final String FUEL = "minecraft:coal_block";
    public static final String RADAR_BLOCK = "create_radar:plane_radar";
    public static final String FILTERER_BLOCK = "create_radar:network_filterer";

    public record Part(BlockPos local, BlockState state) {
    }

    private final ServerLevel level;
    private final BlockPos origin;
    private final List<Part> parts = new ArrayList<>();
    private final List<Part> lateParts = new ArrayList<>();
    private final Map<String, BlockPos> named = new LinkedHashMap<>();
    private final List<AABB> surfaceGlues = new ArrayList<>();
    private BlockPos offset = BlockPos.ZERO;
    private Object subLevel;
    private boolean assembled;
    private String lastError = "";

    public int lift = 0;
    public int fuelCount = 16;
    public int cargoLength = 4;
    public String cargoBlock = "minecraft:barrel";
    public int mainSkidOffset = 4;
    public int flapSpan = 2;
    public int flapChord = 4;
    public String innerWings = "dduuu";
    public String outerWings = "uuduuu";
    public String frontWings = "uu";
    public String wingBlock = "createpropulsion:copycat_wing_8";
    public String skidBlock = "minecraft:spruce_planks";
    public boolean radar = false;
    public String radarFacing = "south";

    public TestPlane(ServerLevel level, BlockPos origin) {
        this.level = level;
        this.origin = origin;
        layout();
    }

    public void relayout() {
        parts.clear();
        lateParts.clear();
        named.clear();
        surfaceGlues.clear();
        layout();
    }

    public static BlockState state(String id, String... kv) {
        Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));
        if (block == Blocks.AIR && !id.equals("minecraft:air")) {
            throw new IllegalStateException("Unknown block " + id);
        }
        BlockState s = block.defaultBlockState();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            s = with(s, kv[i], kv[i + 1]);
        }
        return s;
    }

    private static <T extends Comparable<T>> BlockState withTyped(BlockState s, Property<T> p, String value) {
        Optional<T> v = p.getValue(value);
        if (v.isEmpty()) throw new IllegalStateException("Bad value " + value + " for " + p.getName());
        return s.setValue(p, v.get());
    }

    private static BlockState with(BlockState s, String name, String value) {
        Property<?> p = s.getBlock().getStateDefinition().getProperty(name);
        if (p == null) throw new IllegalStateException("No property " + name + " on " + s);
        return withTyped(s, p, value);
    }

    private void put(int x, int y, int z, BlockState s) {
        parts.add(new Part(new BlockPos(x, y + lift, z), s));
    }

    private void late(int x, int y, int z, BlockState s) {
        lateParts.add(new Part(new BlockPos(x, y + lift, z), s));
    }

    private void name(String key, int x, int y, int z) {
        named.put(key, new BlockPos(x, y + lift, z));
    }

    private void glue(int x0, int y0, int z0, int x1, int y1, int z1) {
        surfaceGlues.add(new AABB(x0, y0 + lift, z0, x1 + 1, y1 + 1 + lift, z1 + 1));
    }

    private void layout() {
        BlockState wool = state("minecraft:white_wool");
        BlockState skid = state(skidBlock);
        BlockState cog = state("create:cogwheel", "axis", "x");
        BlockState wing = state(wingBlock, "facing", "up");
        BlockState wingDown = state(wingBlock, "facing", "down");
        BlockState finEast = state(wingBlock, "facing", "east");
        BlockState finWest = state(wingBlock, "facing", "west");
        int c = Math.max(3, Math.min(5, cargoLength));

        for (int y = -lift; y <= 0; y++) {
            put(0, y, 0, skid);
            put(-1, y, c + mainSkidOffset, skid);
            put(1, y, c + mainSkidOffset, skid);
        }
        for (int z = 0; z < c; z++) {
            put(0, 1, z, state(cargoBlock));
        }
        name("cargo", 0, 1, 0);

        put(0, 1, c, state("radiologistics:gyroscope_sensor", "facing", "north"));
        name("gyroscope", 0, 1, c);
        put(0, 2, c, state("create:white_seat"));
        name("seat", 0, 2, c);
        put(0, 1, c + 1, state("radiologistics:main_computer", "facing", "north"));
        name("computer", 0, 1, c + 1);
        put(0, 2, c + 1, wool);
        put(1, 2, c + 1, state("minecraft:lever", "face", "wall", "facing", "east"));
        name("lever", 1, 2, c + 1);
        put(-1, 2, c + 1, state("create:redstone_link", "facing", "west", "receiver", "false"));
        name("engage_link", -1, 2, c + 1);

        late(0, 1, c + 4, cog);
        late(0, 1, c + 5, cog);
        late(1, 1, c + 5, cog);
        late(1, 1, c + 6, cog);
        put(-1, 1, c + 6, state("simulated:white_portable_engine", "facing", "east"));
        name("engine", -1, 1, c + 6);
        put(0, 1, c + 6, state("createaddition:alternator", "facing", "east"));
        name("alternator", 0, 1, c + 6);
        put(0, 1, c + 7, state("createpropulsion:vector_thruster", "facing", "north"));
        name("thruster", 0, 1, c + 7);
        put(1, 1, c + 7, state("create:redstone_link", "facing", "east", "receiver", "true"));
        name("throttle_link", 1, 1, c + 7);

        put(0, 2, c + 4, state("radiologistics:servo_bearing", "facing", "east"));
        name("flap_right", 0, 2, c + 4);
        put(0, 2, c + 5, state("radiologistics:servo_bearing", "facing", "west"));
        name("flap_left", 0, 2, c + 5);
        for (int x = 1; x <= flapSpan; x++) {
            for (int z = c + 4; z < c + 4 + flapChord; z++) {
                BlockState s = (x + z) % 2 == 0 ? wing : wingDown;
                put(-x, 2, z, s);
                put(x, 2, z, s);
            }
        }
        glue(-flapSpan, 2, c + 4, -1, 2, c + 3 + flapChord);
        glue(1, 2, c + 4, flapSpan, 2, c + 3 + flapChord);

        put(0, 2, c + 6, finEast);
        put(0, 2, c + 7, finWest);
        put(0, 2, c + 2, finWest);
        put(0, 2, c + 3, finEast);

        side(1, 1, c, innerWings, wing, wingDown);
        side(2, 1, c + 2, outerWings, wing, wingDown);
        side(1, 1, c - 2, frontWings, wing, wingDown);
        if (radar) {
            put(0, 2, 0, state(RADAR_BLOCK, "facing", radarFacing));
            name("radar", 0, 2, 0);
            put(0, 2, 1, state(FILTERER_BLOCK));
            name("filterer", 0, 2, 1);
        }
    }

    private void side(int x, int y, int z0, String pattern, BlockState up, BlockState down) {
        for (int i = 0; i < pattern.length(); i++) {
            BlockState s = facing(pattern.charAt(i), up, down);
            if (s == null) continue;
            put(-x, y, z0 + i, s);
            put(x, y, z0 + i, s);
        }
    }

    private static BlockState facing(char c, BlockState up, BlockState down) {
        return c == 'u' ? up : c == 'd' ? down : null;
    }

    public BlockPos world(BlockPos local) {
        return origin.offset(local);
    }

    public BlockPos live(BlockPos local) {
        return origin.offset(local).offset(offset);
    }

    public BlockPos live(String key) {
        BlockPos local = named.get(key);
        if (local == null) throw new IllegalArgumentException(key);
        return live(local);
    }

    public BlockEntity be(String key) {
        return MainComputerBlockEntity.resolveBlockEntity(level, live(key));
    }

    public MainComputerBlockEntity computer() {
        BlockEntity be = be("computer");
        return be instanceof MainComputerBlockEntity c ? c : null;
    }

    public GyroscopeSensorBlockEntity gyroscope() {
        BlockEntity be = be("gyroscope");
        return be instanceof GyroscopeSensorBlockEntity g ? g : null;
    }

    public IServoBearing bearing(int index) {
        BlockEntity be = be(BEARING_NAMES[index]);
        return be instanceof IServoBearing b ? b : null;
    }

    public VectorThrusterBlockEntity thruster() {
        BlockEntity be = be("thruster");
        return be instanceof VectorThrusterBlockEntity t ? t : null;
    }

    public PortableEngineBlockEntity engine() {
        BlockEntity be = be("engine");
        return be instanceof PortableEngineBlockEntity e ? e : null;
    }

    public Object subLevel() {
        return subLevel;
    }

    public boolean isAssembled() {
        return assembled;
    }

    public String lastError() {
        return lastError;
    }

    public AABB bounds() {
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        List<Part> all = new ArrayList<>(parts);
        all.addAll(lateParts);
        for (Part p : all) {
            BlockPos w = world(p.local());
            minX = Math.min(minX, w.getX());
            minY = Math.min(minY, w.getY());
            minZ = Math.min(minZ, w.getZ());
            maxX = Math.max(maxX, w.getX());
            maxY = Math.max(maxY, w.getY());
            maxZ = Math.max(maxZ, w.getZ());
        }
        return new AABB(minX, minY, minZ, maxX + 1, maxY + 1, maxZ + 1);
    }

    public void place() {
        relayout();
        AABB box = bounds();
        for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ),
                BlockPos.containing(box.maxX - 1, box.maxY + 2, box.maxZ - 1))) {
            if (!level.getBlockState(p).isAir()) {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            }
        }
        for (Part p : parts) {
            level.setBlock(world(p.local()), p.state(), 3);
        }
        for (Part p : lateParts) {
            level.setBlock(world(p.local()), p.state(), 3);
        }
        initLink(world(named.get("engage_link")));
        initLink(world(named.get("throttle_link")));
    }

    private void initLink(BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be == null || BlockEntityBehaviour.get(be, LinkBehaviour.TYPE) != null) return;
        CompoundTag tag = be.saveWithoutMetadata(level.registryAccess());
        BlockState s = level.getBlockState(pos);
        Property<?> receiver = s.getBlock().getStateDefinition().getProperty("receiver");
        boolean isReceiver = receiver != null && Boolean.TRUE.equals(s.getValue(receiver));
        tag.putBoolean("Transmitter", !isReceiver);
        be.loadWithComponents(tag, level.registryAccess());
    }

    public boolean configureLinks() {
        BlockEntity be = level.getBlockEntity(world(named.get("engage_link")));
        LinkBehaviour link = be == null ? null : BlockEntityBehaviour.get(be, LinkBehaviour.TYPE);
        if (link == null) {
            lastError = "no link behaviour on the engage transmitter";
            return false;
        }
        link.setFrequency(true, new ItemStack(item(ENGAGE_FREQ_1)));
        link.setFrequency(false, new ItemStack(item(ENGAGE_FREQ_2)));
        BlockEntity tl = level.getBlockEntity(world(named.get("throttle_link")));
        LinkBehaviour throttleLink = tl == null ? null : BlockEntityBehaviour.get(tl, LinkBehaviour.TYPE);
        if (throttleLink == null) {
            lastError = "no link behaviour on the throttle receiver";
            return false;
        }
        throttleLink.setFrequency(true, new ItemStack(item(THROTTLE_FREQ_1)));
        throttleLink.setFrequency(false, new ItemStack(item(THROTTLE_FREQ_2)));
        BlockEntity tb = level.getBlockEntity(world(named.get("thruster")));
        if (!(tb instanceof VectorThrusterBlockEntity thruster)) {
            lastError = "no vector thruster";
            return false;
        }
        VectorRedstoneLinkBehaviour[] slots = {thruster.westLink, thruster.eastLink, thruster.downLink, thruster.upLink};
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == null) {
                lastError = "vector link slot " + VECTOR_SIDES[i] + " missing";
                return false;
            }
            slots[i].setFrequency(true, new ItemStack(item(VECTOR_FREQ_1)));
            slots[i].setFrequency(false, new ItemStack(item(VECTOR_FREQ_2[i])));
        }
        return true;
    }

    public void configure(CompoundTag scheme) {
        BlockPos computerPos = world(named.get("computer"));
        MainComputerBlockEntity computer = (MainComputerBlockEntity) level.getBlockEntity(computerPos);
        for (String type : new String[]{"gyroscope"}) {
            BlockPos pos = world(named.get(type));
            if (computer.linkModule(type, pos) && level.getBlockEntity(pos) instanceof BaseModuleBlockEntity module) {
                module.setComputerPos(computerPos);
                module.setChanged();
            }
        }
        for (String bearingName : BEARING_NAMES) {
            BlockPos pos = world(named.get(bearingName));
            if (computer.linkModule("servo_bearing", pos) && level.getBlockEntity(pos) instanceof IServoBearing bearing) {
                bearing.setComputerPos(computerPos);
            }
        }
        if (radar) {
            computer.linkModule("network_controller", world(named.get("filterer")));
        }
        if (scheme != null) {
            computer.getGraph().loadNBT(scheme);
        }
        computer.updateListeners();
        computer.setChanged();

        AABB main = bounds();
        level.addFreshEntity(new HoneyGlueEntity(level, main));
        for (AABB g : surfaceGlues) {
            level.addFreshEntity(new HoneyGlueEntity(level, g.move(origin.getX(), origin.getY(), origin.getZ())));
        }
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    public boolean assemble() {
        BlockPos startPos = world(named.get("gyroscope"));
        try {
            SimAssemblyHelper.AssemblyResult result = SimAssemblyHelper.assembleFromSingleBlock(level, startPos, startPos, true, true);
            if (result == null) {
                lastError = "assembly returned null";
                return false;
            }
            offset = result.offset();
            subLevel = SableProbe.subLevelAt(level, live("computer"));
            assembled = subLevel != null;
            if (!assembled) lastError = "no sub-level at computer";
            return assembled;
        } catch (Exception e) {
            lastError = e.getClass().getSimpleName() + ": " + e.getMessage();
            return false;
        }
    }

    public boolean linkRadar() {
        if (!radar) return true;
        try {
            BlockPos filterer = live("filterer");
            MainComputerBlockEntity computer = computer();
            if (computer == null) {
                lastError = "no computer after assembly";
                return false;
            }
            computer.linkModule("network_controller", filterer);
            var data = com.happysg.radar.block.behavior.networks.NetworkData.get(level);
            var group = data.getOrCreateGroup(level.dimension(), filterer);
            data.attachRadar(group, live("radar"), com.happysg.radar.block.behavior.networks.NetworkData.RadarKind.STATIONARY);
            data.setDirty();
            return true;
        } catch (Throwable e) {
            lastError = "radar link: " + e;
            return false;
        }
    }

    public boolean relocate() {
        if (subLevel != null && !SableProbe.isRemoved(subLevel) && computer() != null) return true;
        BlockPos computerLocal = named.get("computer");
        BlockPos thrusterLocal = named.get("thruster");
        BlockPos engineLocal = named.get("engine");
        for (Object sub : SableProbe.allSubLevels(level)) {
            if (SableProbe.isRemoved(sub)) continue;
            for (var chunk : SableProbe.plotChunks(sub)) {
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (!(be instanceof MainComputerBlockEntity)) continue;
                    BlockPos candidate = be.getBlockPos().subtract(origin).subtract(computerLocal);
                    if (level.getBlockEntity(origin.offset(thrusterLocal).offset(candidate)) instanceof VectorThrusterBlockEntity
                            && level.getBlockEntity(origin.offset(engineLocal).offset(candidate)) instanceof PortableEngineBlockEntity) {
                        offset = candidate;
                        subLevel = sub;
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public boolean fuel() {
        PortableEngineBlockEntity engine = engine();
        if (engine == null) return false;
        engine.inventory.slot.setStack(new ItemStack(item(FUEL), fuelCount));
        engine.setChanged();
        return true;
    }

    public void setLever(boolean on) {
        BlockPos pos = live("lever");
        BlockState s = level.getBlockState(pos);
        if (s.getBlock() instanceof LeverBlock lever && s.getValue(LeverBlock.POWERED) != on) {
            lever.pull(s, level, pos, null);
        }
    }

    public Vec3 worldPoint(String key) {
        return SableIntegrationHelper.projectOutOfSubLevel(level, Vec3.atCenterOf(live(key)));
    }

    public Map<String, BlockPos> named() {
        return named;
    }

    public BlockPos origin() {
        return origin;
    }

    public BlockPos offset() {
        return offset;
    }
}
