package com.radiologistics.create.ponder;

import com.mojang.blaze3d.vertex.PoseStack;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.element.PonderSceneElement;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.level.PonderLevel;
import net.createmod.ponder.foundation.PonderScene;
import net.createmod.ponder.foundation.element.PonderElementBase;
import net.createmod.ponder.foundation.element.WorldSectionElementImpl;
import net.createmod.ponder.foundation.instruction.PonderInstruction;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.core.Rotations;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

final class PonderRig {
    private static Boolean swapped;

    final List<Body> bodies = new ArrayList<>();
    @Nullable
    Ground ground;
    private final List<Tween> tweens = new ArrayList<>();
    private final List<Consumer<PonderScene>> live = new ArrayList<>();
    private int tick;
    @Nullable
    private PonderScene scene;

    Body body(Vec3 pivot, Direction nose) {
        Body body = new Body(pivot, nose, null);
        bodies.add(body);
        return body;
    }

    Body child(Body parent, Vec3 hinge) {
        Body body = new Body(hinge, Direction.NORTH, parent);
        bodies.add(body);
        return body;
    }

    Ground ground(double minX, double minZ, double maxX, double maxZ, double top) {
        ground = new Ground(minX, minZ, maxX, maxZ, top);
        return ground;
    }

    PonderInstruction driver() {
        return new PonderInstruction() {
            @Override
            public boolean isComplete() {
                return true;
            }

            @Override
            public void reset(PonderScene scene) {
                PonderRig.this.reset();
            }

            @Override
            public void onScheduled(PonderScene scene) {
                PonderRig.this.reset();
            }

            @Override
            public void tick(PonderScene scene) {
            }
        };
    }

    PonderSceneElement element() {
        return new Renderer();
    }

    private void reset() {
        tick = 0;
        scene = null;
        tweens.clear();
        live.clear();
        for (Body body : bodies) {
            body.reset();
        }
        if (ground != null) {
            ground.reset();
        }
    }

    void live(Consumer<PonderScene> every) {
        live.add(every);
    }

    void start(Tween tween) {
        tween.begin = tick;
        tween.capture();
        tweens.add(tween);
    }

    private void advance(PonderScene scene) {
        this.scene = scene;
        tick++;
        for (Body body : bodies) {
            body.snapshot();
        }
        if (ground != null) {
            ground.snapshot();
        }
        for (Tween tween : new ArrayList<>(tweens)) {
            float t = tween.ticks <= 0 ? 1.0f : Math.min(1.0f, (tick - tween.begin) / (float) tween.ticks);
            tween.apply(t * t * (3.0f - 2.0f * t));
        }
        tweens.removeIf(tween -> tick - tween.begin >= tween.ticks);
        for (Body body : bodies) {
            body.time = tick;
            for (Part part : body.parts) {
                part.angle += part.spin;
                if (Math.abs(part.angle) > 3600.0f) {
                    float turns = 360.0f * (float) Math.floor(part.angle / 360.0f);
                    part.angle -= turns;
                    part.prevAngle -= turns;
                }
            }
        }
        if (ground != null) {
            ground.step();
        }
        for (Body body : bodies) {
            body.applySections(scene, 1.0f);
            body.placeRiders(scene);
        }
        live.forEach(every -> every.accept(scene));
    }

    private void render(float partialTicks) {
        if (scene == null) {
            return;
        }
        for (Body body : bodies) {
            body.applySections(scene, partialTicks);
        }
    }

    static boolean swapped() {
        if (swapped == null) {
            boolean result = false;
            try {
                WorldSectionElementImpl probe = new WorldSectionElementImpl();
                probe.setCenterOfRotation(Vec3.ZERO);
                probe.setAnimatedOffset(Vec3.ZERO, true);
                probe.setAnimatedRotation(new Vec3(0, 90, 90), true);
                PoseStack stack = new PoseStack();
                probe.transformMS(stack, 0.0f);
                Vector3f x = stack.last().pose().transformDirection(new Vector3f(1, 0, 0));
                result = Math.abs(x.y()) < 0.5f;
            } catch (RuntimeException ignored) {
            }
            swapped = result;
        }
        return swapped;
    }

    private static Vec3 euler(Quaternionf q) {
        Vector3f angles = RigEuler.degrees(q, swapped());
        return new Vec3(angles.x(), angles.y(), angles.z());
    }

    private final class Renderer extends PonderElementBase implements PonderSceneElement {
        Renderer() {
            setVisible(true);
        }

        @Override
        public void tick(PonderScene scene) {
            advance(scene);
        }

        @Override
        public void renderFirst(PonderLevel level, MultiBufferSource buffer, GuiGraphics graphics, float partialTicks) {
            render(partialTicks);
        }

        @Override
        public void renderLayer(PonderLevel level, MultiBufferSource buffer, RenderType type, GuiGraphics graphics, float partialTicks) {
        }

        @Override
        public void renderLast(PonderLevel level, MultiBufferSource buffer, GuiGraphics graphics, float partialTicks) {
        }
    }

    abstract static class Tween {
        final int ticks;
        int begin;

        Tween(int ticks) {
            this.ticks = ticks;
        }

        abstract void capture();

        abstract void apply(float t);
    }

    static final class Ground {
        final double minX;
        final double minZ;
        final double maxX;
        final double maxZ;
        final double top;
        final List<Vec3[]> shadow = new ArrayList<>();
        @Nullable
        Body plane;
        float startHeading;
        float startSpeed;
        float startAltitude;
        float heading;
        float speed;
        float altitude;
        float prevAltitude;
        double travelX;
        double travelZ;
        double prevTravelX;
        double prevTravelZ;
        int time;

        Ground(double minX, double minZ, double maxX, double maxZ, double top) {
            this.minX = minX;
            this.minZ = minZ;
            this.maxX = maxX;
            this.maxZ = maxZ;
            this.top = top;
        }

        void reset() {
            heading = startHeading;
            speed = startSpeed;
            altitude = prevAltitude = startAltitude;
            travelX = travelZ = prevTravelX = prevTravelZ = 0;
            time = 0;
        }

        void snapshot() {
            prevAltitude = altitude;
            prevTravelX = travelX;
            prevTravelZ = travelZ;
        }

        void step() {
            double h = Math.toRadians(heading());
            travelX += Math.sin(h) * speed;
            travelZ -= Math.cos(h) * speed;
            time++;
        }

        float heading() {
            return plane != null ? plane.baseYaw + plane.yaw : heading;
        }

        double travelX(float pt) {
            return Mth.lerp(pt, prevTravelX, travelX);
        }

        double travelZ(float pt) {
            return Mth.lerp(pt, prevTravelZ, travelZ);
        }

        double surface(float pt) {
            return top - Mth.lerp(pt, prevAltitude, altitude);
        }

        double centerX() {
            return (minX + maxX) / 2.0;
        }

        double centerZ() {
            return (minZ + maxZ) / 2.0;
        }
    }

    static final class Body {
        final Vec3 pivot;
        final float baseYaw;
        @Nullable
        final Body parent;
        final List<ElementLink<WorldSectionElement>> sections = new ArrayList<>();
        final List<Part> parts = new ArrayList<>();
        final List<Rider> riders = new ArrayList<>();
        Vec3 offset = Vec3.ZERO;
        float yaw;
        float pitch;
        float roll;
        float lookPitch;
        float lookYaw;
        float follow = 1.0f;
        float wavePitch;
        float waveRoll;
        float bob;
        int time;
        @Nullable
        Body gimbal;
        Vector3f gimbalAxis = new Vector3f(0, 0, 1);
        Vector3f gimbalRef = new Vector3f(1, 0, 0);
        private Vec3 prevOffset = Vec3.ZERO;
        private float prevYaw;
        private float prevPitch;
        private float prevRoll;
        private float prevFollow = 1.0f;
        private float prevWavePitch;
        private float prevWaveRoll;
        private float prevBob;
        private int prevTime;

        Body(Vec3 pivot, Direction nose, @Nullable Body parent) {
            this.pivot = pivot;
            this.baseYaw = nose.getAxis().isHorizontal() ? nose.toYRot() - 180.0f : 0.0f;
            this.parent = parent;
        }

        void reset() {
            offset = Vec3.ZERO;
            yaw = pitch = roll = 0;
            lookPitch = lookYaw = 0;
            follow = 1.0f;
            wavePitch = waveRoll = bob = 0;
            time = 0;
            for (Part part : parts) {
                part.angle = 0;
                part.spin = 0;
            }
            snapshot();
        }

        void snapshot() {
            prevOffset = offset;
            prevYaw = yaw;
            prevPitch = pitch;
            prevRoll = roll;
            prevFollow = follow;
            prevWavePitch = wavePitch;
            prevWaveRoll = waveRoll;
            prevBob = bob;
            prevTime = time;
            for (Part part : parts) {
                part.prevAngle = part.angle;
            }
        }

        Part part(ElementLink<WorldSectionElement> section, Vec3 hinge, Vec3 axis) {
            Part part = new Part(section, hinge, new Vector3f((float) axis.x, (float) axis.y, (float) axis.z).normalize());
            parts.add(part);
            return part;
        }

        private float pitchAt(float t, float pt) {
            return Mth.lerp(pt, prevPitch, pitch) + Mth.lerp(pt, prevWavePitch, wavePitch) * (float) Math.sin(t * 0.09);
        }

        private float rollAt(float t, float pt) {
            return Mth.lerp(pt, prevRoll, roll) + Mth.lerp(pt, prevWaveRoll, waveRoll) * (float) Math.sin(t * 0.065 + 1.3);
        }

        float pitchNow() {
            return pitchAt(time, 1.0f);
        }

        float rollNow() {
            return rollAt(time, 1.0f);
        }

        Quaternionf attitude(float pt) {
            if (gimbal != null && parent != null) {
                Quaternionf carrier = parent.attitude(pt);
                Quaternionf relative = new Quaternionf(carrier).conjugate().mul(gimbal.attitude(pt));
                Vector3f v = relative.transform(new Vector3f(gimbalRef));
                Vector3f along = new Vector3f(gimbalAxis).mul(v.dot(gimbalAxis));
                v.sub(along);
                float angle = (float) Math.atan2(new Vector3f(gimbalRef).cross(v).dot(gimbalAxis), gimbalRef.dot(v));
                return carrier.mul(new Quaternionf().rotateAxis(angle, gimbalAxis));
            }
            float base = (float) Math.toRadians(baseYaw);
            float t = Mth.lerp(pt, prevTime, time);
            float p = pitchAt(t, pt);
            float r = rollAt(t, pt);
            Quaternionf own = new Quaternionf()
                .rotateY(-base - (float) Math.toRadians(Mth.lerp(pt, prevYaw, yaw)))
                .rotateX((float) Math.toRadians(p))
                .rotateZ(-(float) Math.toRadians(r))
                .rotateY(base);
            if (parent == null) {
                return own;
            }
            Quaternionf carried = new Quaternionf().slerp(parent.attitude(pt), Mth.lerp(pt, prevFollow, follow));
            return carried.mul(own);
        }

        Vec3 position(float pt) {
            Vec3 moved = prevOffset.lerp(offset, pt);
            Vec3 base = parent == null ? moved : parent.transform(pivot, pt).subtract(pivot).add(moved);
            float t = Mth.lerp(pt, prevTime, time);
            return base.add(0, Mth.lerp(pt, prevBob, bob) * Math.sin(t * 0.12), 0);
        }

        Vec3 transform(Vec3 point, float pt) {
            Vector3f local = new Vector3f((float) (point.x - pivot.x), (float) (point.y - pivot.y), (float) (point.z - pivot.z));
            attitude(pt).transform(local);
            return pivot.add(position(pt)).add(local.x(), local.y(), local.z());
        }

        private void applySections(PonderScene scene, float pt) {
            Quaternionf q = attitude(pt);
            Vec3 angles = euler(q);
            Vec3 moved = position(pt);
            for (ElementLink<WorldSectionElement> link : sections) {
                WorldSectionElement section = scene.resolve(link);
                if (section == null) continue;
                section.setCenterOfRotation(pivot);
                section.setAnimatedRotation(angles, true);
                section.setAnimatedOffset(moved, true);
            }
            for (Part part : parts) {
                WorldSectionElement section = scene.resolve(part.section);
                if (section == null) continue;
                float angle = Mth.lerp(pt, part.prevAngle, part.angle);
                Quaternionf total = new Quaternionf(q).mul(new Quaternionf().rotateAxis((float) Math.toRadians(angle), part.axis));
                Vec3 hinge = part.hinge;
                section.setCenterOfRotation(hinge);
                section.setAnimatedRotation(euler(total), true);
                section.setAnimatedOffset(transform(hinge, pt).subtract(hinge), true);
            }
        }

        private void placeRiders(PonderScene scene) {
            if (riders.isEmpty()) {
                return;
            }
            Quaternionf q = attitude(1.0f);
            for (Rider rider : riders) {
                EntityElement element = scene.resolve(rider.entity);
                if (element == null) continue;
                Vec3 at = transform(rider.seat, 1.0f);
                Vector3f forward = q.transform(new Vector3f(0, 0, -1).rotateY(-(float) Math.toRadians(baseYaw)));
                float bodyYaw = (float) Math.toDegrees(Math.atan2(-forward.x(), forward.z()));
                float tilt = pitch;
                element.ifPresent(entity -> place(entity, at, bodyYaw, lookPitch - tilt, lookYaw));
            }
        }

        private static void place(Entity entity, Vec3 at, float bodyYaw, float lookPitch, float lookYaw) {
            entity.setOldPosAndRot();
            entity.setPos(at.x, at.y, at.z);
            entity.setYRot(bodyYaw);
            if (entity instanceof ArmorStand stand) {
                stand.yBodyRotO = stand.yBodyRot;
                stand.yHeadRotO = stand.yHeadRot;
                stand.yBodyRot = bodyYaw;
                stand.setYHeadRot(bodyYaw);
                stand.setHeadPose(new Rotations(-lookPitch, lookYaw, 0));
            }
        }
    }

    static final class Part {
        final ElementLink<WorldSectionElement> section;
        final Vec3 hinge;
        final Vector3f axis;
        float angle;
        float prevAngle;
        float spin;

        Part(ElementLink<WorldSectionElement> section, Vec3 hinge, Vector3f axis) {
            this.section = section;
            this.hinge = hinge;
            this.axis = axis;
        }
    }

    record Rider(ElementLink<EntityElement> entity, Vec3 seat) {
    }

    static Tween value(Supplier<Float> getter, Consumer<Float> setter, float target, int ticks) {
        return new Tween(ticks) {
            float from;

            @Override
            void capture() {
                from = getter.get();
            }

            @Override
            void apply(float t) {
                setter.accept(from + (target - from) * t);
            }
        };
    }

    static Tween pursue(Ground ground, Body body, Supplier<Vec3> target, Part left, Part right, List<Part> elevators, Part rudder, float maxRate, float maxBank, int ticks) {
        return new Tween(ticks) {
            float rate;

            @Override
            void capture() {
                rate = 0;
            }

            @Override
            void apply(float t) {
                Vec3 at = target.get();
                if (at == null) {
                    return;
                }
                double dx = at.x - ground.travelX - body.pivot.x;
                double dz = at.z - ground.travelZ - body.pivot.z;
                float desired = (float) Math.toDegrees(Math.atan2(dx, -dz));
                float error = Mth.wrapDegrees(desired - (body.baseYaw + body.yaw));
                float want = Mth.clamp(error * 0.08f, -maxRate, maxRate);
                rate += Mth.clamp(want - rate, -0.12f, 0.12f);
                body.yaw += rate;
                float bank = rate / maxRate * maxBank;
                float before = body.roll;
                body.roll += (bank - body.roll) * 0.12f;
                float aileron = Mth.clamp((bank - before) * 2.0f, -20.0f, 20.0f);
                left.angle = aileron;
                right.angle = -aileron;
                rudder.angle = Mth.clamp(rate * 5.0f, -18.0f, 18.0f);
                for (Part elevator : elevators) {
                    elevator.angle = -Math.abs(body.roll) * 0.25f;
                }
            }
        };
    }

    static Tween fly(Body body, Vec3 offset, float yaw, float pitch, float roll, int ticks) {
        return new Tween(ticks) {
            Vec3 fromOffset;
            float fromYaw;
            float fromPitch;
            float fromRoll;

            @Override
            void capture() {
                fromOffset = body.offset;
                fromYaw = body.yaw;
                fromPitch = body.pitch;
                fromRoll = body.roll;
            }

            @Override
            void apply(float t) {
                body.offset = fromOffset.lerp(offset, t);
                body.yaw = fromYaw + (yaw - fromYaw) * t;
                body.pitch = fromPitch + (pitch - fromPitch) * t;
                body.roll = fromRoll + (roll - fromRoll) * t;
            }
        };
    }
}
