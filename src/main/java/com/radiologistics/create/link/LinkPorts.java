package com.radiologistics.create.link;

import com.radiologistics.create.Radiologistics;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

public final class LinkPorts {
    public enum Convention {
        FIXED,
        UP_BASED,
        NORTH_BASED,
        HORIZONTAL
    }

    public record Port(Convention convention, Vec3 pixels, Vec3 normal, Vec3 slotHalf, Vec3 tubeHalf) {
        public Port(Convention convention, Vec3 pixels, Vec3 normal) {
            this(convention, pixels, normal, SOCKET_HALF, SOCKET_HALF);
        }

        public Vec3 tubePixels() {
            return pixels.add(normal.scale(TUBE_GLOW_OFFSET));
        }
    }

    public static final double TUBE_GLOW_OFFSET = 2.5;
    public static final Vec3 SOCKET_HALF = new Vec3(1.5, 1.5, 1.5);
    public static final double SOCKET_DEPTH = 0.5;
    public static final double TUBE_HEIGHT = 5.5;
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final Vec3 SOUTH = new Vec3(0, 0, 1);
    private static final Vec3 SLAB = new Vec3(13.5, 4.5, 13.5);
    private static final Map<String, Port> PORTS = Map.ofEntries(
        Map.entry("main_computer", new Port(Convention.UP_BASED, SLAB, UP)),
        Map.entry("redstone_link_module", new Port(Convention.UP_BASED, SLAB, UP)),
        Map.entry("memory_module", new Port(Convention.UP_BASED, SLAB, UP)),
        Map.entry("jammer", new Port(Convention.UP_BASED, SLAB, UP)),
        Map.entry("audio_module", new Port(Convention.UP_BASED, SLAB, UP)),
        Map.entry("gyroscope_sensor", new Port(Convention.HORIZONTAL, SLAB, UP)),
        Map.entry("antenna", new Port(Convention.FIXED, SLAB, UP)),
        Map.entry("servo_motor", new Port(Convention.UP_BASED, new Vec3(12.5, 3.5, 15.5), SOUTH)),
        Map.entry("servo_motor_cog", new Port(Convention.UP_BASED, new Vec3(12.5, 3.5, 15.5), SOUTH)),
        Map.entry("smart_optical_sensor", new Port(Convention.NORTH_BASED, new Vec3(12.5, 16.5, 12.5), UP)),
        Map.entry("servo_bearing", new Port(Convention.UP_BASED, new Vec3(13.5, 6.5, 13.5), UP)),
        Map.entry("transparent_screen", new Port(Convention.HORIZONTAL, new Vec3(13.5, 1.0, 10.5), SOUTH, new Vec3(1.5, 1.0, 1.5), new Vec3(1.0, 1.0, 1.0)))
    );

    private LinkPorts() {
    }

    @Nullable
    public static Port portOf(String blockPath) {
        return PORTS.get(blockPath);
    }

    @Nullable
    public static Vec3 localPort(BlockState state) {
        return localPort(state, false);
    }

    @Nullable
    public static Vec3 localRadioPort(BlockState state) {
        return localPort(state, PortSocket.hasTube(state));
    }

    @Nullable
    private static Vec3 localPort(BlockState state, boolean tube) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (!Radiologistics.MODID.equals(id.getNamespace())) {
            return null;
        }
        Port port = PORTS.get(id.getPath());
        if (port == null) {
            return null;
        }
        if (id.getPath().equals("antenna") && (!"base".equals(propertyName(state, "type")) || !"up".equals(propertyName(state, "orient")))) {
            return null;
        }
        if (id.getPath().equals("transparent_screen") && ("true".equals(propertyName(state, "down")) || "true".equals(propertyName(state, "right")))) {
            return null;
        }
        Direction facing = facingOf(state);
        if (facing == null && port.convention() != Convention.FIXED) {
            return null;
        }
        return place(port, facing, tube);
    }

    @Nullable
    public static Vec3 portNormal(BlockState state) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        Port port = Radiologistics.MODID.equals(id.getNamespace()) ? PORTS.get(id.getPath()) : null;
        if (port == null || localPort(state) == null) {
            return null;
        }
        return normal(port, facingOf(state));
    }

    @Nullable
    public static AABB localSocketBox(BlockState state) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (!Radiologistics.MODID.equals(id.getNamespace()) || localPort(state) == null) {
            return null;
        }
        return socketBox(PORTS.get(id.getPath()), facingOf(state), PortSocket.hasTube(state));
    }

    public static AABB socketBox(Port port, @Nullable Direction facing, boolean tube) {
        double from = tube ? 0.0 : -SOCKET_DEPTH;
        double to = tube ? TUBE_HEIGHT : 0.0;
        double[] center = {port.pixels().x, port.pixels().y, port.pixels().z};
        double[] normal = {port.normal().x, port.normal().y, port.normal().z};
        Vec3 size = tube ? port.tubeHalf() : port.slotHalf();
        double[] half = {size.x, size.y, size.z};
        double[] min = new double[3];
        double[] max = new double[3];
        for (int axis = 0; axis < 3; axis++) {
            if (Math.abs(normal[axis]) > 0.5) {
                double a = center[axis] + normal[axis] * from;
                double b = center[axis] + normal[axis] * to;
                min[axis] = Math.min(a, b);
                max[axis] = Math.max(a, b);
            } else {
                min[axis] = center[axis] - half[axis];
                max[axis] = center[axis] + half[axis];
            }
        }
        int[] rotation = rotationFor(port.convention(), facing);
        Vec3 a = rotate(new Vec3(min[0], min[1], min[2]).scale(1.0 / 16.0).subtract(0.5, 0.5, 0.5), rotation[0], rotation[1]).add(0.5, 0.5, 0.5);
        Vec3 b = rotate(new Vec3(max[0], max[1], max[2]).scale(1.0 / 16.0).subtract(0.5, 0.5, 0.5), rotation[0], rotation[1]).add(0.5, 0.5, 0.5);
        return new AABB(a, b);
    }

    public static Vec3 normal(Port port, @Nullable Direction facing) {
        int[] rotation = rotationFor(port.convention(), facing);
        return rotate(port.normal(), rotation[0], rotation[1]);
    }

    public static Vec3 place(Port port, @Nullable Direction facing) {
        return place(port, facing, false);
    }

    public static Vec3 place(Port port, @Nullable Direction facing, boolean tube) {
        int[] rotation = rotationFor(port.convention(), facing);
        Vec3 pixels = tube ? port.tubePixels() : port.pixels();
        Vec3 centered = pixels.scale(1.0 / 16.0).subtract(0.5, 0.5, 0.5);
        return rotate(centered, rotation[0], rotation[1]).add(0.5, 0.5, 0.5);
    }

    public static int[] rotationFor(Convention convention, @Nullable Direction facing) {
        if (convention == Convention.FIXED || facing == null) {
            return new int[] {0, 0};
        }
        return switch (convention) {
            case UP_BASED -> switch (facing) {
                case UP -> new int[] {0, 0};
                case DOWN -> new int[] {180, 0};
                case NORTH -> new int[] {90, 0};
                case SOUTH -> new int[] {90, 180};
                case EAST -> new int[] {90, 90};
                case WEST -> new int[] {90, 270};
            };
            case NORTH_BASED -> switch (facing) {
                case NORTH -> new int[] {0, 0};
                case SOUTH -> new int[] {0, 180};
                case EAST -> new int[] {0, 90};
                case WEST -> new int[] {0, 270};
                case DOWN -> new int[] {90, 0};
                case UP -> new int[] {270, 0};
            };
            case HORIZONTAL -> switch (facing) {
                case SOUTH -> new int[] {0, 180};
                case EAST -> new int[] {0, 90};
                case WEST -> new int[] {0, 270};
                default -> new int[] {0, 0};
            };
            default -> new int[] {0, 0};
        };
    }

    public static Vec3 rotate(Vec3 v, int xDegrees, int yDegrees) {
        Vec3 out = v;
        for (int i = 0; i < Math.floorMod(xDegrees, 360) / 90; i++) {
            out = new Vec3(out.x, out.z, -out.y);
        }
        for (int i = 0; i < Math.floorMod(yDegrees, 360) / 90; i++) {
            out = new Vec3(-out.z, out.y, out.x);
        }
        return out;
    }

    @Nullable
    private static Direction facingOf(BlockState state) {
        for (Property<?> property : state.getProperties()) {
            if (property.getName().equals("facing") && property.getValueClass() == Direction.class) {
                return (Direction) state.getValue(property);
            }
        }
        return null;
    }

    @Nullable
    private static String propertyName(BlockState state, String name) {
        for (Property<?> property : state.getProperties()) {
            if (property.getName().equals(name)) {
                return valueName(property, state);
            }
        }
        return null;
    }

    private static <T extends Comparable<T>> String valueName(Property<T> property, BlockState state) {
        return property.getName(state.getValue(property));
    }
}
