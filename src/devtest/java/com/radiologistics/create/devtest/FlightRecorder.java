package com.radiologistics.create.devtest;

import com.radiologistics.create.block.GyroscopeSensorBlockEntity;
import com.radiologistics.create.block.IServoBearing;
import com.radiologistics.create.block.MainComputerBlockEntity;
import dev.propulsionteam.propulsionsimulated.content.thruster.vector_thruster.VectorThrusterBlockEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;

public final class FlightRecorder implements AutoCloseable {
    public static final Logger LOG = LoggerFactory.getLogger("RLTEST");

    public record Sample(long tick, double x, double y, double z, double vx, double vy, double vz,
                         double pitch, double roll, double yaw, double[] servoTarget, double[] servoAngle,
                         int throttle, double thrust, int energy, Map<String, Object> vars) {
        public double groundSpeed() {
            return Math.hypot(vx, vz);
        }

        public double speed() {
            return Math.sqrt(vx * vx + vy * vy + vz * vz);
        }
    }

    private final PrintWriter out;
    private final Path path;

    public FlightRecorder(String name) {
        Path dir = Path.of("flightlogs");
        PrintWriter w = null;
        Path p = dir.resolve(name + ".csv");
        try {
            Files.createDirectories(dir);
            w = new PrintWriter(Files.newBufferedWriter(p));
            w.println("tick,x,y,z,vx,vy,vz,speed,pitch,roll,yaw,t0,t1,a0,a1,throttle,thrust,energy,vars");
        } catch (IOException e) {
            LOG.error("cannot open flight log", e);
        }
        this.out = w;
        this.path = p.toAbsolutePath();
    }

    public Path path() {
        return path;
    }

    public static Sample sample(ServerLevel level, TestPlane plane, long tick) {
        Vec3 p = plane.worldPoint("gyroscope");
        Vector3d v = plane.subLevel() != null ? SableProbe.linearVelocity(level, plane.subLevel()) : null;
        if (v == null) v = new Vector3d();
        double[] o = new double[]{0, 0, 0};
        GyroscopeSensorBlockEntity gyro = plane.gyroscope();
        if (gyro != null) o = gyro.getOrientation(level);
        int n = TestPlane.BEARING_NAMES.length;
        double[] st = new double[n];
        double[] sa = new double[n];
        for (int i = 0; i < n; i++) {
            IServoBearing b = plane.bearing(i);
            st[i] = b != null ? b.getTargetAngleFromComputer() : Double.NaN;
            sa[i] = b != null ? b.getActualCurrentAngle() : Double.NaN;
        }
        int throttle = 0;
        double thrust = Double.NaN;
        int energy = -1;
        VectorThrusterBlockEntity thr = plane.thruster();
        if (thr != null) {
            throttle = Math.round(thr.getThrottle() * 15f);
            thrust = thr.getCurrentThrust();
            energy = thr.getEnergyStoredFe();
        }
        Map<String, Object> vars = Map.of();
        MainComputerBlockEntity computer = plane.computer();
        if (computer != null) {
            vars = Map.copyOf(computer.getGraph().getVariables());
        }
        return new Sample(tick, p.x, p.y, p.z, v.x, v.y, v.z, o[0], o[1], o[2], st, sa, throttle, thrust, energy, vars);
    }

    public void write(Sample s) {
        if (out == null) return;
        StringBuilder b = new StringBuilder();
        b.append(s.tick());
        for (double d : new double[]{s.x(), s.y(), s.z(), s.vx(), s.vy(), s.vz(), s.speed(), s.pitch(), s.roll(), s.yaw()}) {
            b.append(',').append(String.format(Locale.US, "%.3f", d));
        }
        for (double d : s.servoTarget()) b.append(',').append(String.format(Locale.US, "%.1f", d));
        for (double d : s.servoAngle()) b.append(',').append(String.format(Locale.US, "%.1f", d));
        b.append(',').append(s.throttle());
        b.append(',').append(String.format(Locale.US, "%.0f", s.thrust()));
        b.append(',').append(s.energy());
        StringBuilder vb = new StringBuilder();
        s.vars().entrySet().stream().sorted(Map.Entry.comparingByKey())
                .forEach(e -> vb.append(e.getKey()).append('=').append(e.getValue()).append(' '));
        b.append(',').append(vb.toString().trim().replace(',', ';'));
        out.println(b);
    }

    @Override
    public void close() {
        if (out != null) out.close();
    }
}
