package com.radiologistics.create.ponder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class PlaneLayout {
    public interface Palette {
        BlockState get(String id, String fallback);
    }

    public record Box(BlockPos from, BlockPos to) {
    }

    public static final BlockPos PROPELLER_BEARING = new BlockPos(0, 0, 1);
    public static final BlockPos GEAR = new BlockPos(0, 0, 2);
    public static final BlockPos SPEED_CONTROLLER = new BlockPos(0, -1, 2);
    public static final BlockPos LEFT_ENGINE = new BlockPos(-2, -1, 2);
    public static final BlockPos RIGHT_ENGINE = new BlockPos(2, -1, 2);
    public static final BlockPos LINK = new BlockPos(0, 1, 3);
    public static final BlockPos LEVER = new BlockPos(0, 1, 4);
    public static final BlockPos SEAT = new BlockPos(0, 1, 5);
    public static final BlockPos COMPUTER = new BlockPos(0, 1, 6);
    public static final BlockPos GYROSCOPE = new BlockPos(0, 1, 7);
    public static final BlockPos LINK_MODULE = new BlockPos(0, 1, 8);
    public static final BlockPos ASSEMBLER = new BlockPos(0, 1, 9);
    public static final BlockPos LEFT_AILERON = new BlockPos(-1, 0, 8);
    public static final BlockPos RIGHT_AILERON = new BlockPos(1, 0, 8);
    public static final BlockPos LEFT_ELEVATOR = new BlockPos(-1, 0, 11);
    public static final BlockPos RIGHT_ELEVATOR = new BlockPos(1, 0, 11);
    public static final BlockPos RUDDER = new BlockPos(0, 1, 12);

    public static final int ENGINE_SPEED = 32;

    public int propellerSpeed = 192;
    public int wingSpan = 6;
    public int wingStart = 5;
    public int wingEnd = 6;
    public int aileronInner = 2;
    public int aileronOuter = 6;
    public int aileronChord = 1;
    public int elevatorSpan = 4;
    public int stabilizerSpan = 4;
    public int elevatorChord = 2;
    public int rudderHeight = 2;
    public int bladeLength = 2;

    public final Map<BlockPos, BlockState> frame = new LinkedHashMap<>();
    public final Map<BlockPos, BlockState> equipment = new LinkedHashMap<>();
    public final Map<BlockPos, BlockState> propeller = new LinkedHashMap<>();
    public final Map<BlockPos, BlockState> leftAileron = new LinkedHashMap<>();
    public final Map<BlockPos, BlockState> rightAileron = new LinkedHashMap<>();
    public final Map<BlockPos, BlockState> leftElevator = new LinkedHashMap<>();
    public final Map<BlockPos, BlockState> rightElevator = new LinkedHashMap<>();
    public final Map<BlockPos, BlockState> rudder = new LinkedHashMap<>();
    public final Map<BlockPos, Integer> rotation = new LinkedHashMap<>();
    private final Palette palette;

    public PlaneLayout(Palette palette) {
        this.palette = palette;
    }

    public PlaneLayout build() {
        BlockState wing = facing(get("create:white_sail"), Direction.UP);
        BlockState tip = facing(get("create:red_sail"), Direction.UP);
        BlockState planks = get("minecraft:spruce_planks");
        BlockState leg = get("minecraft:spruce_fence");

        frame.put(PROPELLER_BEARING, facing(palette.get("aeronautics:propeller_bearing", "create:mechanical_bearing"), Direction.NORTH));
        frame.put(GEAR, axis(get("create:large_cogwheel"), Direction.Axis.Z));
        frame.put(SPEED_CONTROLLER, horizontalAxis(get("create:rotation_speed_controller"), Direction.Axis.X));
        for (int side = -1; side <= 1; side += 2) {
            Direction inward = side < 0 ? Direction.EAST : Direction.WEST;
            frame.put(new BlockPos(side, -1, 2), axis(get("create:andesite_encased_shaft"), Direction.Axis.X));
            frame.put(new BlockPos(2 * side, -1, 2), facing(palette.get("simulated:white_portable_engine", "create:creative_motor"), inward));
        }
        for (int z = 3; z <= 9; z++) {
            frame.put(new BlockPos(0, 0, z), axis(get("create:andesite_encased_shaft"), Direction.Axis.Z));
        }
        gearboxRow(7);
        gearboxRow(10);
        frame.put(new BlockPos(0, 0, 11), axis(get("create:gearbox"), Direction.Axis.X));
        frame.put(new BlockPos(0, 1, 11), axis(get("create:cogwheel"), Direction.Axis.Y));
        frame.put(new BlockPos(0, 0, 12), planks);
        servo(LEFT_AILERON, Direction.WEST);
        servo(RIGHT_AILERON, Direction.EAST);
        servo(LEFT_ELEVATOR, Direction.WEST);
        servo(RIGHT_ELEVATOR, Direction.EAST);
        servo(RUDDER, Direction.UP);

        for (int x = 1; x <= wingSpan; x++) {
            for (int z = wingStart; z <= wingEnd; z++) {
                BlockState sail = x == wingSpan ? tip : wing;
                frame.put(new BlockPos(-x, 0, z), sail);
                frame.put(new BlockPos(x, 0, z), sail);
            }
        }
        for (int x = 2; x <= wingSpan; x++) {
            BlockState sail = x == wingSpan ? tip : wing;
            frame.put(new BlockPos(-x, 0, 7), sail);
            frame.put(new BlockPos(x, 0, 7), sail);
        }
        for (int x = 2; x <= stabilizerSpan; x++) {
            BlockState sail = x == elevatorSpan ? tip : wing;
            frame.put(new BlockPos(-x, 0, 10), sail);
            frame.put(new BlockPos(x, 0, 10), sail);
        }
        for (int y = -3; y <= -2; y++) {
            frame.put(new BlockPos(-2, y, 2), leg);
            frame.put(new BlockPos(2, y, 2), leg);
        }
        for (int y = -2; y <= -1; y++) {
            frame.put(new BlockPos(0, y, 12), leg);
        }

        equipment.put(LINK, facing(get("create:redstone_link"), Direction.UP));
        equipment.put(LEVER, floor(get("minecraft:lever")));
        equipment.put(SEAT, get("create:black_seat"));
        equipment.put(COMPUTER, facing(get("radiologistics:main_computer"), Direction.UP));
        equipment.put(GYROSCOPE, facing(get("radiologistics:gyroscope_sensor"), Direction.NORTH));
        equipment.put(LINK_MODULE, facing(get("radiologistics:redstone_link_module"), Direction.UP));
        equipment.put(ASSEMBLER, floor(palette.get("simulated:physics_assembler", "create:andesite_casing")));

        BlockState blade = facing(get("create:white_sail"), Direction.NORTH);
        propeller.put(new BlockPos(0, 0, 0), axis(get("minecraft:spruce_log"), Direction.Axis.Z));
        for (int i = 1; i <= bladeLength; i++) {
            propeller.put(new BlockPos(-i, 0, 0), blade);
            propeller.put(new BlockPos(i, 0, 0), blade);
            propeller.put(new BlockPos(0, i, 0), blade);
            propeller.put(new BlockPos(0, -i, 0), blade);
        }

        BlockState flat = axis(palette.get("simulated:white_symmetric_sail", "create:white_sail"), Direction.Axis.Y);
        BlockState flatTip = axis(palette.get("simulated:red_symmetric_sail", "create:red_sail"), Direction.Axis.Y);
        BlockState fin = axis(palette.get("simulated:red_symmetric_sail", "create:red_sail"), Direction.Axis.X);
        for (int x = aileronInner; x <= aileronOuter; x++) {
            for (int z = 0; z < aileronChord; z++) {
                BlockState sail = x == aileronOuter ? flatTip : flat;
                leftAileron.put(LEFT_AILERON.offset(1 - x, 0, z), sail);
                rightAileron.put(RIGHT_AILERON.offset(x - 1, 0, z), sail);
            }
        }
        for (int x = 2; x <= elevatorSpan; x++) {
            for (int z = 0; z < elevatorChord; z++) {
                BlockState sail = x == elevatorSpan ? flatTip : flat;
                leftElevator.put(LEFT_ELEVATOR.offset(1 - x, 0, z), sail);
                rightElevator.put(RIGHT_ELEVATOR.offset(x - 1, 0, z), sail);
            }
        }
        for (int y = 1; y <= rudderHeight; y++) {
            for (int z = 0; z < 2; z++) {
                rudder.put(RUDDER.offset(0, y, z), fin);
            }
        }

        for (int x = -2; x <= 2; x++) {
            rotation.put(new BlockPos(x, -1, 2), ENGINE_SPEED);
        }
        for (int z = 1; z <= 11; z++) {
            rotation.put(new BlockPos(0, 0, z), z >= 8 && z <= 10 ? -propellerSpeed : propellerSpeed);
        }
        rotation.put(new BlockPos(0, 1, 11), propellerSpeed);
        rotation.put(RUDDER, -propellerSpeed);
        for (int side = -1; side <= 1; side += 2) {
            rotation.put(new BlockPos(side, 0, 7), side * propellerSpeed);
            rotation.put(new BlockPos(side, 0, 8), -side * propellerSpeed);
            rotation.put(new BlockPos(side, 0, 10), -side * propellerSpeed);
            rotation.put(new BlockPos(side, 0, 11), side * propellerSpeed);
        }
        return this;
    }

    public List<Map<BlockPos, BlockState>> surfaces() {
        return List.of(leftAileron, rightAileron, leftElevator, rightElevator, rudder);
    }

    public Map<BlockPos, BlockState> all() {
        Map<BlockPos, BlockState> blocks = new LinkedHashMap<>(frame);
        blocks.putAll(equipment);
        blocks.putAll(propeller);
        surfaces().forEach(blocks::putAll);
        return blocks;
    }

    public static Box box(Map<BlockPos, BlockState> blocks) {
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (BlockPos pos : blocks.keySet()) {
            minX = Math.min(minX, pos.getX());
            minY = Math.min(minY, pos.getY());
            minZ = Math.min(minZ, pos.getZ());
            maxX = Math.max(maxX, pos.getX());
            maxY = Math.max(maxY, pos.getY());
            maxZ = Math.max(maxZ, pos.getZ());
        }
        return new Box(new BlockPos(minX, minY, minZ), new BlockPos(maxX, maxY, maxZ));
    }

    private void gearboxRow(int z) {
        frame.put(new BlockPos(0, 0, z), axis(get("create:gearbox"), Direction.Axis.Y));
        frame.put(new BlockPos(-1, 0, z), axis(get("create:cogwheel"), Direction.Axis.X));
        frame.put(new BlockPos(1, 0, z), axis(get("create:cogwheel"), Direction.Axis.X));
    }

    private void servo(BlockPos pos, Direction direction) {
        BlockState state = palette.get("radiologistics:servo_bearing", "create:mechanical_bearing");
        frame.put(pos, facing(state.hasProperty(BlockStateProperties.FACING) ? state : get("create:mechanical_bearing"), direction));
    }

    private BlockState get(String id) {
        return palette.get(id, id);
    }

    private static BlockState facing(BlockState state, Direction direction) {
        if (state.hasProperty(BlockStateProperties.FACING)) {
            return state.setValue(BlockStateProperties.FACING, direction);
        }
        return state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) && direction.getAxis().isHorizontal()
            ? state.setValue(BlockStateProperties.HORIZONTAL_FACING, direction) : state;
    }

    private static BlockState axis(BlockState state, Direction.Axis axis) {
        if (state.hasProperty(BlockStateProperties.AXIS)) {
            return state.setValue(BlockStateProperties.AXIS, axis);
        }
        return facing(state, axis == Direction.Axis.X ? Direction.EAST : axis == Direction.Axis.Y ? Direction.UP : Direction.NORTH);
    }

    private static BlockState horizontalAxis(BlockState state, Direction.Axis axis) {
        return state.hasProperty(BlockStateProperties.HORIZONTAL_AXIS) ? state.setValue(BlockStateProperties.HORIZONTAL_AXIS, axis) : state;
    }

    private static BlockState floor(BlockState state) {
        Property<AttachFace> face = BlockStateProperties.ATTACH_FACE;
        return state.hasProperty(face) ? state.setValue(face, AttachFace.FLOOR) : state;
    }
}
