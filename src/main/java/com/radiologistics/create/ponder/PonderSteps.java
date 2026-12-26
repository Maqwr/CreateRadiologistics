package com.radiologistics.create.ponder;

import com.radiologistics.create.block.AntennaBlock;
import com.radiologistics.create.block.ScreenBlock;
import com.radiologistics.create.block.ScreenBlockEntity;
import com.radiologistics.create.link.ScreenGroups;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import com.radiologistics.create.link.ModuleLink;
import com.radiologistics.create.link.PortSocket;
import com.radiologistics.create.registry.ModBlocks;
import com.radiologistics.create.registry.ModItems;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltPart;
import com.simibubi.create.content.kinetics.belt.BeltSlope;
import com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity;
import com.simibubi.create.content.kinetics.press.PressingBehaviour;
import com.simibubi.create.content.redstone.analogLever.AnalogLeverBlockEntity;
import com.simibubi.create.content.redstone.link.RedstoneLinkBlockEntity;
import com.simibubi.create.content.trains.display.FlapDisplayBlock;
import com.simibubi.create.content.trains.display.FlapDisplayBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.createmod.ponder.foundation.PonderScene;
import net.createmod.ponder.foundation.element.ElementLinkImpl;
import net.createmod.ponder.foundation.instruction.PonderInstruction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

final class PonderSteps {
    static final int TEMPLATE = 11;

    final SceneBuilder scene;
    final SceneBuildingUtil util;
    final CreateSceneBuilder create;
    final PonderRig rig = new PonderRig();
    private final int offset;
    private int size;
    private PonderBuild build;
    private final Map<BlockPos, ElementLink<WorldSectionElement>> sectionOf = new HashMap<>();

    private PonderSteps(SceneBuilder scene, SceneBuildingUtil util, int size) {
        this.scene = scene;
        this.util = util;
        this.create = new CreateSceneBuilder(scene);
        this.offset = Math.max(0, (TEMPLATE - size) / 2);
    }

    private void drive() {
        scene.addInstruction(rig.driver());
        scene.addInstruction(s -> s.addElement(rig.element()));
    }

    static PonderSteps start(SceneBuilder scene, SceneBuildingUtil util, String id, String title, int size) {
        return start(scene, util, id, title, size, null);
    }

    static PonderSteps start(SceneBuilder scene, SceneBuildingUtil util, String id, String title, int size, BlockState ground) {
        PonderSteps steps = new PonderSteps(scene, util, size);
        steps.build = PonderBuild.start(id);
        scene.title(id, title);
        scene.configureBasePlate(steps.offset, steps.offset, size);
        scene.scaleSceneView(size <= 7 ? 0.85f : size <= 9 ? 0.72f : 0.62f);
        if (ground != null) {
            scene.world().setBlocks(util.select().fromTo(steps.offset, 0, steps.offset, steps.offset + size - 1, 0, steps.offset + size - 1), ground, false);
        }
        steps.drive();
        scene.showBasePlate();
        scene.idle(10);
        return steps;
    }

    static PonderSteps startOpen(SceneBuilder scene, SceneBuildingUtil util, String id, String title, int size) {
        PonderSteps steps = new PonderSteps(scene, util, size);
        steps.build = PonderBuild.start(id);
        scene.title(id, title);
        scene.configureBasePlate(steps.offset, steps.offset, size);
        scene.scaleSceneView(size <= 7 ? 0.85f : size <= 9 ? 0.72f : size <= 11 ? 0.62f : 0.5f);
        scene.removeShadow();
        steps.drive();
        steps.size = size;
        return steps;
    }

    PonderRig.Ground ground(PonderGroundElement.Kind kind, double top, float altitude, float speed, float heading,
                            List<PonderGroundElement.Patch> patches, List<PonderGroundElement.Prop> props, boolean trees) {
        PonderRig.Ground ground = rig.ground(offset, offset, offset + size, offset + size, top);
        ground.startAltitude = altitude;
        ground.startSpeed = speed;
        ground.startHeading = heading;
        ground.reset();
        PonderGroundElement element = new PonderGroundElement(ground, kind, patches, props, trees);
        scene.addInstruction(s -> {
            element.reset(s);
            s.addElement(element);
        });
        scene.idle(10);
        return ground;
    }

    PonderGroundElement.Prop prop(Structure structure, double radius, int beacon, boolean placed) {
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (BlockPos pos : structure.blocks.keySet()) {
            minX = Math.min(minX, pos.getX());
            minY = Math.min(minY, pos.getY());
            minZ = Math.min(minZ, pos.getZ());
            maxX = Math.max(maxX, pos.getX());
            maxZ = Math.max(maxZ, pos.getZ());
        }
        Vec3 base = new Vec3((minX + maxX + 1) / 2.0, minY, (minZ + maxZ + 1) / 2.0);
        List<PonderGroundElement.Piece> pieces = new ArrayList<>();
        for (Map.Entry<BlockPos, BlockState> entry : structure.blocks.entrySet()) {
            pieces.add(new PonderGroundElement.Piece(Vec3.atLowerCornerOf(entry.getKey()).subtract(base), entry.getValue()));
        }
        return new PonderGroundElement.Prop(pieces, radius, beacon, placed ? base : null);
    }

    void drop(PonderGroundElement.Prop prop, Vec3 at) {
        PonderRig.Ground ground = rig.ground;
        scene.addInstruction(s -> {
            if (ground != null) {
                prop.at = at.add(ground.travelX, 0, ground.travelZ);
            }
        });
    }

    void pursue(PonderRig.Body body, PonderGroundElement.Prop target, PonderRig.Part left, PonderRig.Part right, List<PonderRig.Part> elevators, PonderRig.Part rudder, int ticks) {
        PonderRig.Ground ground = rig.ground;
        tween(PonderRig.pursue(ground, body, () -> target.at, left, right, elevators, rudder, 2.6f, 32.0f, ticks));
    }

    void cruise(float speed, int ticks) {
        PonderRig.Ground ground = rig.ground;
        tween(PonderRig.value(() -> ground.speed, v -> ground.speed = v, speed, ticks));
    }

    void altitude(float altitude, int ticks) {
        PonderRig.Ground ground = rig.ground;
        tween(PonderRig.value(() -> ground.altitude, v -> ground.altitude = v, altitude, ticks));
    }

    void finish() {
        scene.idle(10);
        scene.markAsFinished();
    }

    BlockPos at(int x, int y, int z) {
        return util.grid().at(x + offset, y, z + offset);
    }

    Vec3 point(double x, double y, double z) {
        return new Vec3(x + offset, y, z + offset);
    }

    static BlockState facing(Block block, Direction direction) {
        return facing(block.defaultBlockState(), direction);
    }

    static BlockState facing(BlockState state, Direction direction) {
        if (state.hasProperty(BlockStateProperties.FACING)) {
            return state.setValue(BlockStateProperties.FACING, direction);
        }
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) && direction.getAxis().isHorizontal()) {
            return state.setValue(BlockStateProperties.HORIZONTAL_FACING, direction);
        }
        return state;
    }

    static BlockState block(String id) {
        ResourceLocation key = ResourceLocation.parse(id);
        if (!BuiltInRegistries.BLOCK.containsKey(key)) {
            PonderBuild.MISSING.add(id);
            return Blocks.AIR.defaultBlockState();
        }
        return BuiltInRegistries.BLOCK.get(key).defaultBlockState();
    }

    static BlockState create(String path) {
        return block("create:" + path);
    }

    static BlockState create(String path, Direction direction) {
        return facing(create(path), direction);
    }

    static BlockState vanilla(String path) {
        return block("minecraft:" + path);
    }

    static BlockState axis(BlockState state, Direction.Axis axis) {
        return state.hasProperty(BlockStateProperties.AXIS) ? state.setValue(BlockStateProperties.AXIS, axis) : state;
    }

    static <T extends Comparable<T>> BlockState with(BlockState state, net.minecraft.world.level.block.state.properties.Property<T> property, T value) {
        return state.hasProperty(property) ? state.setValue(property, value) : state;
    }

    static BlockState lever() {
        return with(vanilla("lever"), BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR);
    }

    static BlockState tube(BlockState state) {
        return with(state, PortSocket.TUBE, true);
    }

    static BlockState computer() {
        return facing(ModBlocks.MAIN_COMPUTER.get(), Direction.UP);
    }

    static BlockState module(Block block) {
        return facing(block, Direction.UP);
    }

    static BlockState servoBearing(Direction direction) {
        BlockState state = ModBlocks.SERVO_BEARING.get().defaultBlockState();
        return state.hasProperty(BlockStateProperties.FACING) ? state.setValue(BlockStateProperties.FACING, direction) : create("mechanical_bearing", direction);
    }

    static final class Structure {
        final Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();

        Structure add(BlockPos pos, BlockState state) {
            if (!state.isAir()) {
                blocks.put(pos.immutable(), state);
            }
            return this;
        }

        Structure fill(BlockPos from, BlockPos to, BlockState state) {
            for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
                add(pos, state.getBlock() instanceof ScreenBlock ? joined(state, from, to, pos) : state);
            }
            return this;
        }

        private static BlockState joined(BlockState state, BlockPos from, BlockPos to, BlockPos pos) {
            BoundingBox box = BoundingBox.fromCorners(from, to);
            Direction right = ScreenGroups.right(state);
            return state.setValue(ScreenBlock.UP, box.isInside(pos.above()))
                .setValue(ScreenBlock.DOWN, box.isInside(pos.below()))
                .setValue(ScreenBlock.RIGHT, box.isInside(pos.relative(right)))
                .setValue(ScreenBlock.LEFT, box.isInside(pos.relative(right.getOpposite())));
        }
    }

    void put(BlockPos pos, BlockState state) {
        scene.world().setBlock(pos, state, false);
        scene.world().showSection(util.select().position(pos), Direction.DOWN);
        scene.idle(5);
    }

    void swap(BlockPos pos, BlockState state) {
        scene.world().setBlock(pos, state, false);
    }

    void show(Structure structure, Direction from) {
        Selection selection = place(structure);
        if (selection != null) {
            scene.world().showSection(selection, from);
            scene.idle(12);
        }
    }

    ElementLink<WorldSectionElement> section(Structure structure, Direction from) {
        Selection selection = place(structure);
        ElementLink<WorldSectionElement> link = scene.world().showIndependentSection(selection, from);
        for (BlockPos pos : structure.blocks.keySet()) {
            sectionOf.put(pos, link);
        }
        return link;
    }

    void merge(Structure structure, ElementLink<WorldSectionElement> into, Direction from) {
        Selection selection = place(structure);
        if (selection == null) {
            return;
        }
        scene.world().showSectionAndMerge(selection, from, into);
        for (BlockPos pos : structure.blocks.keySet()) {
            sectionOf.put(pos, into);
        }
        scene.idle(8);
    }

    void merge(BlockPos pos, BlockState state, ElementLink<WorldSectionElement> into) {
        merge(new Structure().add(pos, state), into, Direction.DOWN);
    }

    private Selection place(Structure structure) {
        Selection selection = null;
        for (Map.Entry<BlockPos, BlockState> entry : structure.blocks.entrySet()) {
            scene.world().setBlock(entry.getKey(), entry.getValue(), false);
            Selection one = util.select().position(entry.getKey());
            selection = selection == null ? one : selection.add(one);
        }
        return selection;
    }

    void modify(BlockPos pos, Function<BlockState, BlockState> change) {
        scene.world().modifyBlock(pos, change::apply, false);
    }

    void light(BlockPos pos, boolean on) {
        scene.world().modifyBlock(pos, s -> s.hasProperty(BlockStateProperties.LIT) ? s.setValue(BlockStateProperties.LIT, on)
            : s.hasProperty(BlockStateProperties.POWERED) ? s.setValue(BlockStateProperties.POWERED, on) : s, false);
        if (on) {
            scene.effects().indicateRedstone(pos);
        }
    }

    void antenna(Structure structure, BlockPos base, int height, boolean tube) {
        BlockState state = ModBlocks.ANTENNA.get().defaultBlockState();
        structure.add(base, tube ? tube(state) : state);
        for (int i = 1; i < height; i++) {
            AntennaBlock.AntennaSegmentType type = i == height - 1 ? AntennaBlock.AntennaSegmentType.TOP : AntennaBlock.AntennaSegmentType.MIDDLE;
            structure.add(base.above(i), state.setValue(AntennaBlock.TYPE, type));
        }
    }

    static void door(Structure structure, BlockPos lower, Direction direction, String id, boolean rightHinge) {
        BlockState state = facing(block(id), direction);
        state = with(state, BlockStateProperties.DOOR_HINGE, rightHinge ? net.minecraft.world.level.block.state.properties.DoorHingeSide.RIGHT : net.minecraft.world.level.block.state.properties.DoorHingeSide.LEFT);
        structure.add(lower, with(state, BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER));
        structure.add(lower.above(), with(state, BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
    }

    void open(BlockPos lower, boolean open) {
        scene.world().modifyBlocks(util.select().fromTo(lower, lower.above()), s -> s.hasProperty(BlockStateProperties.OPEN) ? s.setValue(BlockStateProperties.OPEN, open) : s, false);
    }

    ElementLink<PonderLinkElement> cable(BlockPos... path) {
        return link(false, ModuleLink.DEFAULT_CABLE_COLOR, path);
    }

    ElementLink<PonderLinkElement> cable(int color, BlockPos... path) {
        return link(false, color, path);
    }

    ElementLink<PonderLinkElement> radio(BlockPos module, BlockPos computer) {
        return link(true, ModuleLink.RADIO_COLOR, module, computer);
    }

    private ElementLink<PonderLinkElement> link(boolean radio, int color, BlockPos... path) {
        List<PonderLinkElement.Anchor> anchors = new ArrayList<>();
        for (BlockPos pos : path) {
            anchors.add(new PonderLinkElement.Anchor(pos, sectionOf.get(pos)));
        }
        if (build != null) {
            build.links.add(new PonderBuild.Link(List.of(path), radio));
        }
        ElementLink<PonderLinkElement> link = new ElementLinkImpl<>(PonderLinkElement.class);
        scene.addInstruction(s -> {
            PonderLinkElement element = new PonderLinkElement(anchors, radio, color);
            s.addElement(element);
            s.linkElement(element, link);
        });
        scene.idle(radio ? 10 : 14);
        return link;
    }

    void mark(String name, BlockPos pos) {
        if (build != null) {
            build.marks.put(name, pos.immutable());
        }
    }

    void glue(BlockPos from, BlockPos to, boolean honey) {
        AABB box = new AABB(from).minmax(new AABB(to));
        if (build != null) {
            build.glue.add(new PonderBuild.Glue(box, honey));
        }
    }

    static ItemLike item(String id, ItemLike fallback) {
        ResourceLocation key = ResourceLocation.parse(id);
        return BuiltInRegistries.ITEM.containsKey(key) ? BuiltInRegistries.ITEM.get(key) : fallback;
    }

    static BlockState block(String id, BlockState fallback) {
        ResourceLocation key = ResourceLocation.parse(id);
        return BuiltInRegistries.BLOCK.containsKey(key) ? BuiltInRegistries.BLOCK.get(key).defaultBlockState() : fallback;
    }

    void pulse(ElementLink<PonderLinkElement> link) {
        scene.addInstruction(s -> s.runWith(link, PonderLinkElement::pulse));
    }

    void unlink(ElementLink<PonderLinkElement> link) {
        scene.addInstruction(s -> s.runWith(link, element -> element.setVisible(false)));
    }

    ElementLink<PonderWaveElement> waves(Vec3 center, int color, float reach) {
        ElementLink<PonderWaveElement> link = new ElementLinkImpl<>(PonderWaveElement.class);
        scene.addInstruction(s -> {
            PonderWaveElement element = new PonderWaveElement(center, color, reach);
            s.addElement(element);
            s.linkElement(element, link);
        });
        return link;
    }

    void waves(ElementLink<PonderWaveElement> link, boolean on) {
        scene.addInstruction(s -> s.runWith(link, element -> element.setActive(on)));
    }

    void say(BlockPos pos, String text) {
        say(util.vector().topOf(pos), text);
    }

    void say(Vec3 target, String text) {
        int ticks = duration(text);
        scene.overlay().showText(ticks).text(text).pointAt(target).placeNearTarget().attachKeyFrame();
        scene.idle(ticks + 10);
    }

    int tell(Vec3 target, String text) {
        int ticks = duration(text);
        scene.overlay().showText(ticks).text(text).pointAt(target).placeNearTarget().attachKeyFrame();
        return ticks + 10;
    }

    int tell(BlockPos pos, String text) {
        return tell(util.vector().topOf(pos), text);
    }

    int notice(String text) {
        int ticks = duration(text);
        scene.overlay().showText(ticks).text(text).independent().attachKeyFrame();
        return ticks + 10;
    }

    void note(String text) {
        int ticks = duration(text);
        scene.overlay().showText(ticks).text(text).independent().attachKeyFrame();
        scene.idle(ticks + 10);
    }

    private static int duration(String text) {
        return Math.min(200, 50 + text.length() * 3 / 5);
    }

    void use(BlockPos pos, ItemLike item) {
        scene.overlay().showControls(util.vector().topOf(pos), Pointing.DOWN, 40).rightClick().withItem(new ItemStack(item));
        scene.idle(25);
    }

    void sneakUse(BlockPos pos) {
        scene.overlay().showControls(util.vector().topOf(pos), Pointing.DOWN, 40).rightClick().whileSneaking();
        scene.idle(25);
    }

    void openComputer(BlockPos computer) {
        scene.overlay().showControls(util.vector().topOf(computer), Pointing.DOWN, 50).rightClick();
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.OUTPUT, computer, new AABB(computer), 60);
        scene.idle(20);
    }

    void outline(PonderPalette palette, Object slot, AABB box, int ticks) {
        scene.overlay().chaseBoundingBoxOutline(palette, slot, box, ticks);
    }

    ElementLink<EntityElement> pilot(Vec3 at, float compassYaw, boolean small) {
        return stand(at, compassYaw, small, true);
    }

    ElementLink<EntityElement> visitor(Vec3 at, float compassYaw) {
        return stand(at, compassYaw, false, false);
    }

    private ElementLink<EntityElement> stand(Vec3 at, float compassYaw, boolean small, boolean helmet) {
        float yaw = compassYaw + 180.0f;
        ElementLink<EntityElement> link = scene.world().createEntity(level -> {
            ArmorStand stand = new ArmorStand(EntityType.ARMOR_STAND, level);
            place(stand, at, yaw);
            stand.setShowArms(true);
            stand.setNoBasePlate(true);
            if (small) {
                CompoundTag tag = stand.saveWithoutId(new CompoundTag());
                tag.putBoolean("Small", true);
                stand.load(tag);
            }
            if (helmet) {
                stand.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.PILOT_HELMET.get()));
            }
            return stand;
        });
        scene.idle(10);
        return link;
    }

    ElementLink<EntityElement> mob(EntityType<?> type, Vec3 at, float compassYaw) {
        float yaw = compassYaw + 180.0f;
        ElementLink<EntityElement> link = scene.world().createEntity(level -> {
            Entity entity = type.create(level);
            if (entity == null) {
                entity = new ArmorStand(EntityType.ARMOR_STAND, level);
            }
            place(entity, at, yaw);
            if (entity instanceof net.minecraft.world.entity.Mob mob) {
                mob.setNoAi(true);
                mob.yBodyRot = yaw;
                mob.yBodyRotO = yaw;
            }
            return entity;
        });
        scene.idle(10);
        return link;
    }

    private static void place(Entity entity, Vec3 at, float yaw) {
        entity.setPos(at.x, at.y, at.z);
        entity.xo = at.x;
        entity.yo = at.y;
        entity.zo = at.z;
        entity.setYRot(yaw);
        entity.yRotO = yaw;
        entity.setYHeadRot(yaw);
        if (entity instanceof net.minecraft.world.entity.LivingEntity living) {
            living.yHeadRotO = yaw;
            living.yBodyRot = yaw;
            living.yBodyRotO = yaw;
        }
    }

    void ride(PonderRig.Body body, ElementLink<EntityElement> entity, Vec3 seat) {
        body.riders.add(new PonderRig.Rider(entity, seat));
    }

    void walk(ElementLink<EntityElement> entity, Vec3 to, float compassYaw, int ticks) {
        float yaw = compassYaw + 180.0f;
        scene.addInstruction(new PonderInstruction() {
            private int left = -1;
            private Vec3 from;

            @Override
            public boolean isComplete() {
                return left == 0;
            }

            @Override
            public void reset(PonderScene s) {
                left = -1;
            }

            @Override
            public void tick(PonderScene s) {
                EntityElement element = s.resolve(entity);
                if (element == null) {
                    left = 0;
                    return;
                }
                element.ifPresent(e -> {
                    if (left < 0) {
                        left = ticks;
                        from = e.position();
                    }
                    left--;
                    float t = 1.0f - left / (float) ticks;
                    Vec3 p = from.lerp(to, t);
                    e.setOldPosAndRot();
                    e.setPos(p.x, p.y, p.z);
                    e.setYRot(yaw);
                    if (e instanceof net.minecraft.world.entity.LivingEntity living) {
                        living.yBodyRotO = living.yBodyRot;
                        living.yHeadRotO = living.yHeadRot;
                        living.yBodyRot = yaw;
                        living.setYHeadRot(yaw);
                        living.walkAnimation.update(left == 0 ? 0.0f : 0.8f, 0.4f);
                    }
                });
            }
        });
    }

    void hide(ElementLink<EntityElement> entity) {
        scene.world().modifyEntity(entity, Entity::discard);
    }

    void fly(PonderRig.Body body, Vec3 offset, float yaw, float pitch, float roll, int ticks) {
        tween(PonderRig.fly(body, offset, yaw, pitch, roll, ticks));
    }

    void deflect(PonderRig.Part part, float angle, int ticks) {
        tween(PonderRig.value(() -> part.angle, v -> part.angle = v, angle, ticks));
    }

    void spin(PonderRig.Part part, float degreesPerTick, int ticks) {
        tween(PonderRig.value(() -> part.spin, v -> part.spin = v, degreesPerTick, ticks));
    }

    void look(PonderRig.Body body, float pitch, float yaw, int ticks) {
        tween(PonderRig.value(() -> body.lookPitch, v -> body.lookPitch = v, pitch, ticks));
        tween(PonderRig.value(() -> body.lookYaw, v -> body.lookYaw = v, yaw, ticks));
    }

    void rock(PonderRig.Body body, float pitch, float roll, int ticks) {
        tween(PonderRig.value(() -> body.wavePitch, v -> body.wavePitch = v, pitch, ticks));
        tween(PonderRig.value(() -> body.waveRoll, v -> body.waveRoll = v, roll, ticks));
    }

    void bob(PonderRig.Body body, float amount, int ticks) {
        tween(PonderRig.value(() -> body.bob, v -> body.bob = v, amount, ticks));
    }

    void follow(PonderRig.Body body, float amount, int ticks) {
        tween(PonderRig.value(() -> body.follow, v -> body.follow = v, amount, ticks));
    }

    private void tween(PonderRig.Tween tween) {
        scene.addInstruction(s -> rig.start(tween));
    }

    void kinetic(BlockPos pos, float speed) {
        create.world().setKineticSpeed(util.select().position(pos), speed);
    }

    void kinetic(Selection selection, float speed) {
        create.world().setKineticSpeed(selection, speed);
    }

    void frequency(BlockPos link, ItemLike first, ItemLike last) {
        scene.world().modifyBlockEntityNBT(util.select().position(link), RedstoneLinkBlockEntity.class, nbt -> {
            nbt.put("FrequencyFirst", stack(first));
            nbt.put("FrequencyLast", stack(last));
        });
    }

    private static CompoundTag stack(ItemLike item) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", BuiltInRegistries.ITEM.getKey(item.asItem()).toString());
        tag.putInt("count", 1);
        return tag;
    }

    void analog(BlockPos lever, int state) {
        scene.world().modifyBlockEntityNBT(util.select().position(lever), AnalogLeverBlockEntity.class, nbt -> nbt.putInt("State", state));
        if (state > 0) {
            scene.effects().indicateRedstone(lever);
        }
    }

    void press(BlockPos press) {
        scene.world().modifyBlockEntity(press, MechanicalPressBlockEntity.class, be -> be.getPressingBehaviour().start(PressingBehaviour.Mode.BELT));
    }

    void depot(BlockPos depot, ItemLike item) {
        create.world().removeItemsFromBelt(depot);
        if (item != null) {
            create.world().createItemOnBeltLike(depot, Direction.UP, new ItemStack(item));
        }
    }

    static Structure belt(Structure structure, BlockPos start, Direction direction, int length, int pulley) {
        for (int i = 0; i < length; i++) {
            BeltPart part = i == 0 ? BeltPart.START : i == length - 1 ? BeltPart.END : i == pulley ? BeltPart.PULLEY : BeltPart.MIDDLE;
            BlockState state = create("belt");
            if (state.hasProperty(BeltBlock.PART)) {
                state = state.setValue(BeltBlock.PART, part).setValue(BeltBlock.HORIZONTAL_FACING, direction).setValue(BeltBlock.SLOPE, BeltSlope.HORIZONTAL);
            }
            structure.add(start.relative(direction, i), state);
        }
        return structure;
    }

    void beltData(BlockPos start, Direction direction, int length) {
        for (int i = 0; i < length; i++) {
            int index = i;
            scene.world().modifyBlockEntityNBT(util.select().position(start.relative(direction, i)), BeltBlockEntity.class, tag -> {
                tag.putBoolean("IsController", index == 0);
                tag.put("Controller", NbtUtils.writeBlockPos(start));
                tag.putInt("Index", index);
                tag.putInt("Length", length);
            });
        }
    }

    void displayTarget(BlockPos link, BlockPos target) {
        BlockPos offset = target.subtract(link);
        scene.world().modifyBlockEntityNBT(util.select().position(link), DisplayLinkBlockEntity.class, tag -> tag.put("TargetOffset", NbtUtils.writeBlockPos(offset)));
    }

    void transmitter(BlockPos transmitter, BlockPos antenna, String channel, String message) {
        BlockPos offset = antenna.subtract(transmitter);
        scene.world().modifyBlockEntityNBT(util.select().position(transmitter), com.radiologistics.create.block.RadioTransmitterBlockEntity.class, tag -> {
            tag.putString("channel", channel);
            tag.putString("message", message);
            CompoundTag rel = new CompoundTag();
            rel.putInt("dx", offset.getX());
            rel.putInt("dy", offset.getY());
            rel.putInt("dz", offset.getZ());
            tag.put("antennaPosRelative", rel);
        });
    }

    void scroll(BlockPos pos, int value) {
        scene.world().modifyBlockEntityNBT(util.select().position(pos), KineticBlockEntity.class, tag -> tag.putInt("ScrollValue", value));
    }

    void motorSpeed(BlockPos motor, int rpm) {
        scene.world().modifyBlockEntityNBT(util.select().position(motor), com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity.class, tag -> tag.putInt("ScrollValue", rpm));
    }

    void bearingMode(BlockPos bearing, int mode) {
        scene.world().modifyBlockEntityNBT(util.select().position(bearing), com.simibubi.create.content.contraptions.bearing.MechanicalBearingBlockEntity.class, tag -> tag.putInt("ScrollValue", mode));
    }

    void notes(Vec3 at, int cycles) {
        scene.effects().emitParticles(at, scene.effects().simpleParticleEmitter(ParticleTypes.NOTE, new Vec3(0, 0.2, 0)), 1, cycles);
    }

    void sparkle(Vec3 at, int cycles) {
        scene.effects().emitParticles(at, scene.effects().simpleParticleEmitter(ParticleTypes.END_ROD, new Vec3(0, 0.05, 0)), 1, cycles);
    }

    void screen(BlockPos pos, String frame) {
        String json = PonderScreens.frame(frame);
        scene.world().modifyBlockEntity(pos, ScreenBlockEntity.class, be -> be.setGizmosJson(json));
    }

    void instrument(BlockPos pos, String scheme, String node, Consumer<PonderScheme> feed) {
        scene.addInstruction(s -> {
            PonderScheme running = PonderScheme.load(scheme);
            rig.live(ponder -> {
                feed.accept(running);
                running.tick();
                if (ponder.getWorld().getBlockEntity(pos) instanceof ScreenBlockEntity screen) {
                    screen.setGizmosJson(running.text(node, "gizmos"));
                }
            });
        });
    }

    static Structure board(Structure structure, BlockPos from, BlockPos to, Direction front) {
        int top = Math.max(from.getY(), to.getY());
        int bottom = Math.min(from.getY(), to.getY());
        for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
            BlockState state = facing(create("display_board"), front);
            if (state.hasProperty(FlapDisplayBlock.UP)) {
                state = state.setValue(FlapDisplayBlock.UP, pos.getY() < top).setValue(FlapDisplayBlock.DOWN, pos.getY() > bottom);
            }
            structure.add(pos.immutable(), state);
        }
        return structure;
    }

    BlockPos showBoard(BlockPos from, BlockPos to, Direction front, String frame) {
        Selection selection = place(board(new Structure(), from, to, front));
        BlockPos main = assembleBoard(from, to, front);
        if (frame != null) {
            boardFrame(main, frame);
        }
        scene.world().showSection(selection, Direction.DOWN);
        scene.idle(12);
        return main;
    }

    private BlockPos assembleBoard(BlockPos from, BlockPos to, Direction front) {
        Direction start = front.getClockWise();
        int top = Math.max(from.getY(), to.getY());
        BlockPos controller = null;
        for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
            if (pos.getY() != top) {
                continue;
            }
            if (controller == null || start.getAxis().choose(pos.getX(), pos.getY(), pos.getZ()) * start.getAxisDirection().getStep()
                    > start.getAxis().choose(controller.getX(), controller.getY(), controller.getZ()) * start.getAxisDirection().getStep()) {
                controller = pos.immutable();
            }
        }
        int width = start.getAxis() == Direction.Axis.X ? Math.abs(to.getX() - from.getX()) + 1 : Math.abs(to.getZ() - from.getZ()) + 1;
        int height = Math.abs(to.getY() - from.getY()) + 1;
        BlockPos main = controller;
        for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
            BlockPos at = pos.immutable();
            boolean isMain = at.equals(main);
            scene.world().modifyBlockEntityNBT(util.select().position(at), FlapDisplayBlockEntity.class, tag -> {
                tag.putBoolean("Controller", isMain);
                tag.putInt("XSize", isMain ? width : 1);
                tag.putInt("YSize", isMain ? height : 1);
                for (int line = 0; line < height * 2 && isMain; line++) {
                    tag.putBoolean("GlowingLine" + line, true);
                }
            });
        }
        kinetic(util.select().fromTo(from, to), 32);
        return main;
    }

    void boardFrame(BlockPos pos, String frame) {
        boardText(pos, PonderScreens.frame(frame).split("\n"));
    }

    void boardText(BlockPos pos, String... lines) {
        List<String> copy = List.of(lines);
        scene.world().modifyBlockEntity(pos, FlapDisplayBlockEntity.class, be -> {
            FlapDisplayBlockEntity controller = be.isController ? be : be.getController();
            if (controller == null) {
                controller = be;
            }
            controller.markVirtual();
            if (controller.getLines().size() < controller.ySize * 2) {
                controller.lines = null;
            }
            int rows = controller.getLines().size();
            for (int i = 0; i < Math.min(rows, copy.size()); i++) {
                controller.applyTextManually(i, Component.literal(copy.get(i)));
            }
        });
        scene.world().modifyBlockEntityNBT(util.select().position(pos), FlapDisplayBlockEntity.class, tag -> {
        });
    }

    ElementLink<PonderHudElement> hud(String scheme, int height, BiConsumer<PonderScheme, PonderScene> feed) {
        ElementLink<PonderHudElement> link = new ElementLinkImpl<>(PonderHudElement.class);
        scene.addInstruction(s -> {
            PonderHudElement element = new PonderHudElement(PonderScheme.load(scheme), height, feed);
            s.addElement(element);
            s.linkElement(element, link);
        });
        return link;
    }

    void hideHud(ElementLink<PonderHudElement> link) {
        scene.addInstruction(s -> s.runWith(link, element -> element.setVisible(false)));
    }
}
