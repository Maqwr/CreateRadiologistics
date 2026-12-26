package com.radiologistics.create.ponder;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.createmod.ponder.api.element.PonderSceneElement;
import net.createmod.ponder.api.level.PonderLevel;
import net.createmod.ponder.foundation.PonderScene;
import net.createmod.ponder.foundation.element.PonderElementBase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

final class PonderGroundElement extends PonderElementBase implements PonderSceneElement {
    private static final int WATER_TINT = 0x3F76E4;
    private static final int SEA_TINT = 0x2C5FC8;
    private static final double LAND_WATER_DROP = 0.14;
    private static final double LAND_BED_DROP = 0.55;
    private static final double SEA_DEPTH = 0.88;
    private static final Direction[] SIDES = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
    private static RenderType solidType;
    private static RenderType waterType;

    enum Kind { LAND, SEA }

    record Patch(int minX, int minZ, int maxX, int maxZ, @Nullable BlockState state, @Nullable BlockState stripe) {
        boolean contains(int x, int z) {
            return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
        }
    }

    static final class Prop {
        final List<Piece> pieces;
        final double radius;
        final int beacon;
        @Nullable
        final Vec3 home;
        @Nullable
        Vec3 at;

        Prop(List<Piece> pieces, double radius, int beacon, @Nullable Vec3 home) {
            this.pieces = List.copyOf(pieces);
            this.radius = radius;
            this.beacon = beacon;
            this.home = home;
            this.at = home;
        }
    }

    record Piece(Vec3 min, BlockState state) {
    }

    private record Tile(BlockState top, boolean water) {
    }

    private final PonderRig.Ground ground;
    private final Kind kind;
    private final List<Patch> patches;
    private final List<Prop> props;
    private final boolean trees;

    PonderGroundElement(PonderRig.Ground ground, Kind kind, List<Patch> patches, List<Prop> props, boolean trees) {
        this.ground = ground;
        this.kind = kind;
        this.patches = List.copyOf(patches);
        this.props = List.copyOf(props);
        this.trees = trees;
        setVisible(true);
    }

    @Override
    public void reset(PonderScene scene) {
        setVisible(true);
        for (Prop prop : props) {
            prop.at = prop.home;
        }
    }

    @Override
    public void renderFirst(PonderLevel level, MultiBufferSource buffer, GuiGraphics graphics, float partialTicks) {
        Matrix4f m = graphics.pose().last().pose();
        double tx = ground.travelX(partialTicks);
        double tz = ground.travelZ(partialTicks);
        double top = ground.surface(partialTicks);
        double base = kind == Kind.SEA ? top - SEA_DEPTH : top;
        double time = ground.time + partialTicks;
        int x0 = Mth.floor(ground.minX + tx);
        int x1 = Mth.ceil(ground.maxX + tx) - 1;
        int z0 = Mth.floor(ground.minZ + tz);
        int z1 = Mth.ceil(ground.maxZ + tz) - 1;

        VertexConsumer solid = buffer.getBuffer(solidType());
        List<Runnable> water = new ArrayList<>();
        for (int gx = x0; gx <= x1; gx++) {
            for (int gz = z0; gz <= z1; gz++) {
                double ax = Math.max(ground.minX, gx - tx);
                double bx = Math.min(ground.maxX, gx + 1 - tx);
                double az = Math.max(ground.minZ, gz - tz);
                double bz = Math.min(ground.maxZ, gz + 1 - tz);
                if (bx - ax < 1.0E-4 || bz - az < 1.0E-4) continue;
                float s0 = (float) (ax - (gx - tx));
                float s1 = (float) (bx - (gx - tx));
                float t0 = (float) (az - (gz - tz));
                float t1 = (float) (bz - (gz - tz));
                Tile tile = tile(gx, gz);
                RandomSource random = RandomSource.create(seed(gx, gz));
                double floor = tile.water ? base - LAND_BED_DROP : base;
                Vec3 corner = new Vec3(gx - tx, 0, gz - tz);
                face(solid, m, tile.top, Direction.UP, random, corner.add(0, floor, 0), s0, s1, t0, t1);
                face(solid, m, tile.top, Direction.DOWN, random, corner.add(0, base - 1, 0), s0, s1, t0, t1);
                float wallTop = (float) (floor - (base - 1));
                if (ax <= ground.minX + 1.0E-4) {
                    face(solid, m, tile.top, Direction.WEST, random, new Vec3(ground.minX, base - 1, gz - tz), t0, t1, 0, wallTop);
                }
                if (bx >= ground.maxX - 1.0E-4) {
                    face(solid, m, tile.top, Direction.EAST, random, new Vec3(ground.maxX, base - 1, gz - tz), t0, t1, 0, wallTop);
                }
                if (az <= ground.minZ + 1.0E-4) {
                    face(solid, m, tile.top, Direction.NORTH, random, new Vec3(gx - tx, base - 1, ground.minZ), s0, s1, 0, wallTop);
                }
                if (bz >= ground.maxZ - 1.0E-4) {
                    face(solid, m, tile.top, Direction.SOUTH, random, new Vec3(gx - tx, base - 1, ground.maxZ), s0, s1, 0, wallTop);
                }
                if (tile.water) {
                    bank(solid, m, gx, gz, tx, tz, base, ax, bx, az, bz);
                    final double fax = ax, fbx = bx, faz = az, fbz = bz;
                    final int fx = gx, fz = gz;
                    water.add(() -> landWater(m, buffer, fx, fz, tx, tz, base, fax, fbx, faz, fbz));
                }
                decorate(solid, m, gx, gz, tx, tz, base, tile);
            }
        }
        for (Prop prop : props) {
            drawProp(solid, m, prop, tx, tz, top);
        }
        VertexConsumer translucent = buffer.getBuffer(waterType());
        for (Runnable task : water) {
            task.run();
        }
        if (kind == Kind.SEA) {
            sea(translucent, m, tx, tz, top, time);
        }
        VertexConsumer glow = buffer.getBuffer(com.radiologistics.create.gui.LinkVisuals.shellType());
        drawShadow(glow, m, top, partialTicks);
        for (Prop prop : props) {
            if (prop.beacon != 0) {
                beacon(glow, m, prop, tx, tz, top, time);
            }
        }
    }

    @Override
    public void renderLayer(PonderLevel level, MultiBufferSource buffer, RenderType type, GuiGraphics graphics, float partialTicks) {
    }

    @Override
    public void renderLast(PonderLevel level, MultiBufferSource buffer, GuiGraphics graphics, float partialTicks) {
    }

    private Tile tile(int x, int z) {
        for (Patch patch : patches) {
            if (patch.contains(x, z)) {
                if (patch.stripe != null && Math.floorMod(z, 4) < 2 && x == (patch.minX + patch.maxX) / 2) {
                    return new Tile(patch.stripe, false);
                }
                if (patch.state != null) {
                    return new Tile(patch.state, false);
                }
                return new Tile(Blocks.GRASS_BLOCK.defaultBlockState(), false);
            }
        }
        if (kind == Kind.SEA) {
            double n = fbm(x * 0.21 + 3.1, z * 0.21 - 7.4);
            double h = hash(x, z, 11);
            if (n > 0.6) return new Tile(Blocks.GRAVEL.defaultBlockState(), false);
            if (n < 0.34 && h < 0.6) return new Tile(Blocks.CLAY.defaultBlockState(), false);
            if (n < 0.42) return new Tile(Blocks.SAND.defaultBlockState(), false);
            return new Tile((h < 0.5 ? Blocks.GRAVEL : Blocks.SAND).defaultBlockState(), false);
        }
        double land = fbm(x * 0.085 + 11.3, z * 0.085 - 4.7);
        if (land < 0.3) return new Tile(Blocks.SAND.defaultBlockState(), true);
        if (land < 0.35) return new Tile(Blocks.SAND.defaultBlockState(), false);
        double field = fbm(x * 0.12 - 21.7, z * 0.12 + 9.2);
        if (field > 0.63 && Math.floorMod(x, 5) != 0) {
            return new Tile(Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7), false);
        }
        if (field > 0.63) return new Tile(Blocks.DIRT.defaultBlockState(), true);
        double path = fbm(x * 0.05 + 70.0, z * 0.05 - 33.0);
        if (Math.abs(path - 0.5) < 0.018) return new Tile(Blocks.DIRT_PATH.defaultBlockState(), false);
        return new Tile(Blocks.GRASS_BLOCK.defaultBlockState(), false);
    }

    private boolean free(int x, int z) {
        for (Patch patch : patches) {
            if (patch.contains(x, z)) return false;
        }
        return true;
    }

    private boolean land(int x, int z) {
        Tile tile = tile(x, z);
        return !tile.water && tile.top.is(Blocks.GRASS_BLOCK);
    }

    private void decorate(VertexConsumer c, Matrix4f m, int x, int z, double tx, double tz, double top, Tile tile) {
        if (!free(x, z)) return;
        double h = hash(x, z, 3);
        Vec3 base = new Vec3(x + 0.5 - tx, top, z + 0.5 - tz);
        if (kind == Kind.SEA) {
            if (tile.top.is(Blocks.SAND) && h < 0.07) {
                drawGroup(c, m, base, 0.5, List.of(new Piece(new Vec3(-0.5, 0, -0.5), Blocks.SEAGRASS.defaultBlockState())));
            }
            return;
        }
        if (tile.water) return;
        if (tile.top.is(Blocks.FARMLAND)) {
            BlockState wheat = Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, Math.min(7, 5 + (int) (h * 3)));
            drawGroup(c, m, base, 0.5, List.of(new Piece(new Vec3(-0.5, 0, -0.5), wheat)));
            return;
        }
        if (!tile.top.is(Blocks.GRASS_BLOCK)) return;
        if (trees && h < 0.035 && land(x - 1, z) && land(x + 1, z) && land(x, z - 1) && land(x, z + 1)) {
            drawGroup(c, m, base, 1.5, tree(hash(x, z, 5) < 0.35));
        } else if (h < 0.11) {
            drawGroup(c, m, base, 0.5, List.of(new Piece(new Vec3(-0.5, 0, -0.5), Blocks.SHORT_GRASS.defaultBlockState())));
        } else if (h < 0.125) {
            BlockState flower = hash(x, z, 9) < 0.5 ? Blocks.POPPY.defaultBlockState() : Blocks.DANDELION.defaultBlockState();
            drawGroup(c, m, base, 0.5, List.of(new Piece(new Vec3(-0.5, 0, -0.5), flower)));
        }
    }

    private static List<Piece> tree(boolean birch) {
        BlockState log = (birch ? Blocks.BIRCH_LOG : Blocks.OAK_LOG).defaultBlockState();
        BlockState leaves = (birch ? Blocks.BIRCH_LEAVES : Blocks.OAK_LEAVES).defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        List<Piece> pieces = new ArrayList<>();
        pieces.add(new Piece(new Vec3(-0.5, 0, -0.5), log));
        pieces.add(new Piece(new Vec3(-0.5, 1, -0.5), log));
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) continue;
                pieces.add(new Piece(new Vec3(dx - 0.5, 1, dz - 0.5), leaves));
            }
        }
        pieces.add(new Piece(new Vec3(-0.5, 2, -0.5), leaves));
        for (Direction d : SIDES) {
            pieces.add(new Piece(new Vec3(d.getStepX() - 0.5, 2, d.getStepZ() - 0.5), leaves));
        }
        return pieces;
    }

    private void drawProp(VertexConsumer c, Matrix4f m, Prop prop, double tx, double tz, double top) {
        if (prop.at == null) return;
        Vec3 base = new Vec3(prop.at.x - tx, prop.at.y + top - ground.top, prop.at.z - tz);
        drawGroup(c, m, base, prop.radius, prop.pieces);
    }

    private void drawGroup(VertexConsumer c, Matrix4f m, Vec3 base, double radius, List<Piece> pieces) {
        float scale = edgeScale(base, radius);
        if (scale <= 0.0f) return;
        RandomSource random = RandomSource.create(42L);
        Set<BlockPos> full = new HashSet<>();
        for (Piece piece : pieces) {
            if (piece.state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) {
                full.add(cell(piece));
            }
        }
        for (Piece piece : pieces) {
            BlockPos cell = cell(piece);
            block(c, m, piece.state, random, base.add(piece.min), base, scale, d -> full.contains(cell.relative(d)));
        }
    }

    private static BlockPos cell(Piece piece) {
        return BlockPos.containing(piece.min.x + 0.5, piece.min.y + 0.5, piece.min.z + 0.5);
    }

    private float edgeScale(Vec3 base, double radius) {
        double edge = Math.min(Math.min(base.x - ground.minX, ground.maxX - base.x), Math.min(base.z - ground.minZ, ground.maxZ - base.z));
        return (float) Mth.clamp((edge - 0.04) / radius, 0.0, 1.0);
    }

    private void bank(VertexConsumer c, Matrix4f m, int x, int z, double tx, double tz, double top, double ax, double bx, double az, double bz) {
        float drop = (float) LAND_BED_DROP;
        for (Direction d : SIDES) {
            Tile other = tile(x + d.getStepX(), z + d.getStepZ());
            if (other.water) continue;
            RandomSource random = RandomSource.create(seed(x + d.getStepX(), z + d.getStepZ()));
            double ex = d == Direction.WEST ? x - tx : d == Direction.EAST ? x + 1 - tx : 0;
            double ez = d == Direction.NORTH ? z - tz : d == Direction.SOUTH ? z + 1 - tz : 0;
            if (d.getAxis() == Direction.Axis.X) {
                if (ex < ground.minX || ex > ground.maxX) continue;
                float t0 = (float) (az - (z - tz));
                float t1 = (float) (bz - (z - tz));
                face(c, m, other.top, d.getOpposite(), random, new Vec3(ex, top - 1, z - tz), t0, t1, 1 - drop, 1);
            } else {
                if (ez < ground.minZ || ez > ground.maxZ) continue;
                float s0 = (float) (ax - (x - tx));
                float s1 = (float) (bx - (x - tx));
                face(c, m, other.top, d.getOpposite(), random, new Vec3(x - tx, top - 1, ez), s0, s1, 1 - drop, 1);
            }
        }
    }

    private void landWater(Matrix4f m, MultiBufferSource buffer, int x, int z, double tx, double tz, double top, double ax, double bx, double az, double bz) {
        VertexConsumer c = buffer.getBuffer(waterType());
        TextureAtlasSprite sprite = waterSprite();
        double y = top - LAND_WATER_DROP;
        float s0 = (float) (ax - (x - tx));
        float s1 = (float) (bx - (x - tx));
        float t0 = (float) (az - (z - tz));
        float t1 = (float) (bz - (z - tz));
        quad(c, m, sprite, ax, y, az, bx, y, az, bx, y, bz, ax, y, bz, s0, t0, s1, t0, s1, t1, s0, t1, WATER_TINT, 0.78f);
        double bed = top - LAND_BED_DROP;
        float h = (float) (LAND_BED_DROP - LAND_WATER_DROP);
        if (ax <= ground.minX + 1.0E-4) quad(c, m, sprite, ax, bed, az, ax, bed, bz, ax, y, bz, ax, y, az, t0, 0, t1, 0, t1, h, t0, h, WATER_TINT, 0.7f);
        if (bx >= ground.maxX - 1.0E-4) quad(c, m, sprite, bx, bed, az, bx, bed, bz, bx, y, bz, bx, y, az, t0, 0, t1, 0, t1, h, t0, h, WATER_TINT, 0.7f);
        if (az <= ground.minZ + 1.0E-4) quad(c, m, sprite, ax, bed, az, bx, bed, az, bx, y, az, ax, y, az, s0, 0, s1, 0, s1, h, s0, h, WATER_TINT, 0.7f);
        if (bz >= ground.maxZ - 1.0E-4) quad(c, m, sprite, ax, bed, bz, bx, bed, bz, bx, y, bz, ax, y, bz, s0, 0, s1, 0, s1, h, s0, h, WATER_TINT, 0.7f);
    }

    private void sea(VertexConsumer c, Matrix4f m, double tx, double tz, double top, double time) {
        TextureAtlasSprite sprite = waterSprite();
        double step = 0.5;
        double bed = top - SEA_DEPTH;
        int x0 = Mth.floor((ground.minX + tx) / step);
        int x1 = Mth.ceil((ground.maxX + tx) / step) - 1;
        int z0 = Mth.floor((ground.minZ + tz) / step);
        int z1 = Mth.ceil((ground.maxZ + tz) / step) - 1;
        for (int i = x0; i <= x1; i++) {
            for (int j = z0; j <= z1; j++) {
                double ax = Math.max(ground.minX, i * step - tx);
                double bx = Math.min(ground.maxX, (i + 1) * step - tx);
                double az = Math.max(ground.minZ, j * step - tz);
                double bz = Math.min(ground.maxZ, (j + 1) * step - tz);
                if (bx - ax < 1.0E-4 || bz - az < 1.0E-4) continue;
                float u0 = cell(i, step, ax + tx);
                float u1 = cell(i, step, bx + tx);
                float v0 = cell(j, step, az + tz);
                float v1 = cell(j, step, bz + tz);
                quad(c, m, sprite,
                    ax, top + wave(ax + tx, az + tz, time), az,
                    bx, top + wave(bx + tx, az + tz, time), az,
                    bx, top + wave(bx + tx, bz + tz, time), bz,
                    ax, top + wave(ax + tx, bz + tz, time), bz,
                    u0, v0, u1, v0, u1, v1, u0, v1, SEA_TINT, 0.84f);
                if (az <= ground.minZ) wall(c, m, sprite, ax, az, bx, az, bed, top, tx, tz, time, u0, u1);
                if (bz >= ground.maxZ) wall(c, m, sprite, ax, bz, bx, bz, bed, top, tx, tz, time, u0, u1);
                if (ax <= ground.minX) wall(c, m, sprite, ax, az, ax, bz, bed, top, tx, tz, time, v0, v1);
                if (bx >= ground.maxX) wall(c, m, sprite, bx, az, bx, bz, bed, top, tx, tz, time, v0, v1);
            }
        }
    }

    private static float cell(int index, double step, double at) {
        return (float) (Math.floorMod(index, (int) Math.round(1.0 / step)) * step + Mth.clamp(at - index * step, 0.0, step));
    }

    private void wall(VertexConsumer c, Matrix4f m, TextureAtlasSprite sprite, double ax, double az, double bx, double bz, double bed, double top, double tx, double tz, double time, float u0, float u1) {
        double ha = top + wave(ax + tx, az + tz, time);
        double hb = top + wave(bx + tx, bz + tz, time);
        quad(c, m, sprite, ax, bed, az, bx, bed, bz, bx, hb, bz, ax, ha, az, u0, 0.0f, u1, 0.0f, u1, (float) (hb - bed), u0, (float) (ha - bed), SEA_TINT, 0.78f);
    }

    private static double wave(double x, double z, double time) {
        return 0.045 * Math.sin(x * 1.3 + time * 0.11) + 0.035 * Math.sin(z * 1.7 - time * 0.09 + x * 0.4);
    }

    private void drawShadow(VertexConsumer c, Matrix4f m, double top, float pt) {
        PonderRig.Body body = ground.plane;
        if (body == null || ground.shadow.isEmpty()) return;
        double height = body.transform(body.pivot, pt).y - top;
        float alpha = (float) Mth.clamp(0.42 - height * 0.045, 0.12, 0.42);
        double y = top + 0.02;
        for (Vec3[] rect : ground.shadow) {
            Vec3[] p = new Vec3[4];
            for (int i = 0; i < 4; i++) {
                Vec3 w = body.transform(rect[i], pt);
                p[i] = new Vec3(Mth.clamp(w.x, ground.minX, ground.maxX), y, Mth.clamp(w.z, ground.minZ, ground.maxZ));
            }
            for (int i = 0; i < 4; i++) {
                c.addVertex(m, (float) p[i].x, (float) p[i].y, (float) p[i].z).setColor(0.05f, 0.07f, 0.05f, alpha);
            }
        }
    }

    private void beacon(VertexConsumer c, Matrix4f m, Prop prop, double tx, double tz, double top, double time) {
        if (prop.at == null) return;
        Vec3 base = new Vec3(prop.at.x - tx, prop.at.y + top - ground.top, prop.at.z - tz);
        float scale = edgeScale(base, 0.5);
        if (scale <= 0.0f) return;
        float pulse = 0.75f + 0.25f * (float) Math.sin(time * 0.25);
        float r = ((prop.beacon >> 16) & 255) / 255.0f;
        float g = ((prop.beacon >> 8) & 255) / 255.0f;
        float b = (prop.beacon & 255) / 255.0f;
        double height = 7.0 * scale;
        for (int layer = 0; layer < 2; layer++) {
            double w = layer == 0 ? 0.32 : 0.1;
            float a = (layer == 0 ? 0.22f : 0.6f) * pulse * scale;
            for (int k = 0; k < 2; k++) {
                double dx = k == 0 ? w : 0;
                double dz = k == 0 ? 0 : w;
                c.addVertex(m, (float) (base.x - dx), (float) base.y, (float) (base.z - dz)).setColor(r, g, b, a);
                c.addVertex(m, (float) (base.x + dx), (float) base.y, (float) (base.z + dz)).setColor(r, g, b, a);
                c.addVertex(m, (float) (base.x + dx), (float) (base.y + height), (float) (base.z + dz)).setColor(r, g, b, 0.0f);
                c.addVertex(m, (float) (base.x - dx), (float) (base.y + height), (float) (base.z - dz)).setColor(r, g, b, 0.0f);
            }
        }
    }

    private static void face(VertexConsumer c, Matrix4f m, BlockState state, Direction face, RandomSource random, Vec3 origin,
                             float s0, float s1, float t0, float t1) {
        BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
        BlockColors colors = Minecraft.getInstance().getBlockColors();
        long seed = random.nextLong();
        for (BakedQuad quad : model.getQuads(state, face, RandomSource.create(seed))) {
            int[] data = quad.getVertices();
            float[] s = new float[4];
            float[] t = new float[4];
            float[] u = new float[4];
            float[] v = new float[4];
            for (int i = 0; i < 4; i++) {
                float x = Float.intBitsToFloat(data[i * 8]);
                float y = Float.intBitsToFloat(data[i * 8 + 1]);
                float z = Float.intBitsToFloat(data[i * 8 + 2]);
                s[i] = face.getAxis() == Direction.Axis.X ? z : x;
                t[i] = face.getAxis() == Direction.Axis.Y ? z : y;
                u[i] = Float.intBitsToFloat(data[i * 8 + 4]);
                v[i] = Float.intBitsToFloat(data[i * 8 + 5]);
            }
            float qs0 = Math.max(s0, min(s));
            float qs1 = Math.min(s1, max(s));
            float qt0 = Math.max(t0, min(t));
            float qt1 = Math.min(t1, max(t));
            if (qs1 - qs0 < 1.0E-4f || qt1 - qt0 < 1.0E-4f) continue;
            float[] uc = affine(s, t, u);
            float[] vc = affine(s, t, v);
            if (uc == null || vc == null) continue;
            int color = quad.isTinted() ? colors.getColor(state, null, null, quad.getTintIndex()) : 0xFFFFFF;
            float shade = shade(face);
            float r = ((color >> 16) & 255) / 255.0f * shade;
            float g = ((color >> 8) & 255) / 255.0f * shade;
            float b = (color & 255) / 255.0f * shade;
            float[][] corners = {{qs0, qt0}, {qs1, qt0}, {qs1, qt1}, {qs0, qt1}};
            for (float[] corner : corners) {
                double wx;
                double wy;
                double wz;
                if (face.getAxis() == Direction.Axis.Y) {
                    wx = origin.x + corner[0];
                    wy = origin.y;
                    wz = origin.z + corner[1];
                } else if (face.getAxis() == Direction.Axis.Z) {
                    wx = origin.x + corner[0];
                    wy = origin.y + corner[1];
                    wz = origin.z;
                } else {
                    wx = origin.x;
                    wy = origin.y + corner[1];
                    wz = origin.z + corner[0];
                }
                float cu = uc[0] * corner[0] + uc[1] * corner[1] + uc[2];
                float cv = vc[0] * corner[0] + vc[1] * corner[1] + vc[2];
                c.addVertex(m, (float) wx, (float) wy, (float) wz).setUv(cu, cv).setColor(r, g, b, 1.0f);
            }
        }
    }

    private static void block(VertexConsumer c, Matrix4f m, BlockState state, RandomSource random, Vec3 min, Vec3 pivot, float scale, Predicate<Direction> hidden) {
        BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
        BlockColors colors = Minecraft.getInstance().getBlockColors();
        long seed = random.nextLong();
        List<BakedQuad> quads = new ArrayList<>(model.getQuads(state, null, RandomSource.create(seed)));
        for (Direction d : Direction.values()) {
            if (!hidden.test(d)) {
                quads.addAll(model.getQuads(state, d, RandomSource.create(seed)));
            }
        }
        for (BakedQuad quad : quads) {
            int[] data = quad.getVertices();
            int color = quad.isTinted() ? colors.getColor(state, null, null, quad.getTintIndex()) : 0xFFFFFF;
            float shade = quad.isShade() ? shade(quad.getDirection()) : 1.0f;
            float r = ((color >> 16) & 255) / 255.0f * shade;
            float g = ((color >> 8) & 255) / 255.0f * shade;
            float b = (color & 255) / 255.0f * shade;
            for (int i = 0; i < 4; i++) {
                double x = pivot.x + (min.x + Float.intBitsToFloat(data[i * 8]) - pivot.x) * scale;
                double y = pivot.y + (min.y + Float.intBitsToFloat(data[i * 8 + 1]) - pivot.y) * scale;
                double z = pivot.z + (min.z + Float.intBitsToFloat(data[i * 8 + 2]) - pivot.z) * scale;
                c.addVertex(m, (float) x, (float) y, (float) z)
                    .setUv(Float.intBitsToFloat(data[i * 8 + 4]), Float.intBitsToFloat(data[i * 8 + 5]))
                    .setColor(r, g, b, 1.0f);
            }
        }
    }

    private static void quad(VertexConsumer c, Matrix4f m, TextureAtlasSprite sprite,
                             double x0, double y0, double z0, double x1, double y1, double z1,
                             double x2, double y2, double z2, double x3, double y3, double z3,
                             float a0, float b0, float a1, float b1, float a2, float b2, float a3, float b3, int tint, float alpha) {
        float r = ((tint >> 16) & 255) / 255.0f;
        float g = ((tint >> 8) & 255) / 255.0f;
        float b = (tint & 255) / 255.0f;
        vertex(c, m, sprite, x0, y0, z0, a0, b0, r, g, b, alpha);
        vertex(c, m, sprite, x1, y1, z1, a1, b1, r, g, b, alpha);
        vertex(c, m, sprite, x2, y2, z2, a2, b2, r, g, b, alpha);
        vertex(c, m, sprite, x3, y3, z3, a3, b3, r, g, b, alpha);
    }

    private static void vertex(VertexConsumer c, Matrix4f m, TextureAtlasSprite sprite, double x, double y, double z, float a, float b,
                               float r, float g, float bl, float alpha) {
        float u = sprite.getU0() + (sprite.getU1() - sprite.getU0()) * Mth.clamp(a, 0.0f, 1.0f);
        float v = sprite.getV0() + (sprite.getV1() - sprite.getV0()) * Mth.clamp(b, 0.0f, 1.0f);
        c.addVertex(m, (float) x, (float) y, (float) z).setUv(u, v).setColor(r, g, bl, alpha);
    }

    @Nullable
    private static float[] affine(float[] s, float[] t, float[] value) {
        for (int a = 0; a < 4; a++) {
            int b = (a + 1) % 4;
            int c = (a + 2) % 4;
            float det = (s[b] - s[a]) * (t[c] - t[a]) - (s[c] - s[a]) * (t[b] - t[a]);
            if (Math.abs(det) < 1.0E-6f) continue;
            float dv1 = value[b] - value[a];
            float dv2 = value[c] - value[a];
            float ks = (dv1 * (t[c] - t[a]) - dv2 * (t[b] - t[a])) / det;
            float kt = ((s[b] - s[a]) * dv2 - (s[c] - s[a]) * dv1) / det;
            return new float[]{ks, kt, value[a] - ks * s[a] - kt * t[a]};
        }
        return null;
    }

    private static float min(float[] values) {
        float r = values[0];
        for (float f : values) r = Math.min(r, f);
        return r;
    }

    private static float max(float[] values) {
        float r = values[0];
        for (float f : values) r = Math.max(r, f);
        return r;
    }

    private static float shade(@Nullable Direction direction) {
        if (direction == null) return 1.0f;
        return switch (direction) {
            case UP -> 1.0f;
            case DOWN -> 0.5f;
            case NORTH, SOUTH -> 0.8f;
            case WEST, EAST -> 0.6f;
        };
    }

    private static TextureAtlasSprite waterSprite() {
        return Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(ResourceLocation.withDefaultNamespace("block/water_still"));
    }

    private static long seed(int x, int z) {
        return BlockPos.asLong(x, 0, z) * 31L + 7L;
    }

    static double hash(int x, int z, int salt) {
        long h = x * 374761393L + z * 668265263L + salt * 2246822519L;
        h = (h ^ (h >>> 13)) * 1274126177L;
        h ^= h >>> 16;
        return (h & 0xFFFFFFL) / (double) 0x1000000L;
    }

    private static double noise(double x, double z) {
        int xi = Mth.floor(x);
        int zi = Mth.floor(z);
        double fx = x - xi;
        double fz = z - zi;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        double a = Mth.lerp(fx, hash(xi, zi, 1), hash(xi + 1, zi, 1));
        double b = Mth.lerp(fx, hash(xi, zi + 1, 1), hash(xi + 1, zi + 1, 1));
        return Mth.lerp(fz, a, b);
    }

    private static double fbm(double x, double z) {
        return 0.6 * noise(x, z) + 0.3 * noise(x * 2.1 + 5.3, z * 2.1 - 1.7) + 0.1 * noise(x * 4.3 - 2.2, z * 4.3 + 8.1);
    }

    static RenderType solidType() {
        if (solidType == null) {
            solidType = RenderType.create("radiologistics_ponder_ground", DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 262144, false, false,
                RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getPositionTexColorShader))
                    .setTextureState(new RenderStateShard.TextureStateShard(TextureAtlas.LOCATION_BLOCKS, false, true))
                    .setTransparencyState(RenderStateShard.NO_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
                    .createCompositeState(false));
        }
        return solidType;
    }

    static RenderType waterType() {
        if (waterType == null) {
            waterType = RenderType.create("radiologistics_ponder_water", DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 65536, false, true,
                RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getPositionTexColorShader))
                    .setTextureState(new RenderStateShard.TextureStateShard(TextureAtlas.LOCATION_BLOCKS, false, false))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
                    .createCompositeState(false));
        }
        return waterType;
    }
}
