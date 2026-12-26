package com.radiologistics.create.node;

import java.util.List;

public final class CanvasPlacement {
    public static final double CANVAS_W = 5120.0;
    public static final double CANVAS_H = 3200.0;
    private static final double GAP = 40.0;

    public record Box(double x, double y, double w, double h) {
        boolean clearOf(Box other) {
            return x >= other.x + other.w + GAP || other.x >= x + w + GAP || y >= other.y + other.h + GAP || other.y >= y + h + GAP;
        }

        Box at(double nx, double ny) {
            return new Box(nx, ny, w, h);
        }
    }

    private CanvasPlacement() {
    }

    public static Box bounds(List<Box> boxes) {
        double minX = Double.MAX_VALUE;
        double minY = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double maxY = -Double.MAX_VALUE;
        for (Box box : boxes) {
            minX = Math.min(minX, box.x);
            minY = Math.min(minY, box.y);
            maxX = Math.max(maxX, box.x + box.w);
            maxY = Math.max(maxY, box.y + box.h);
        }
        return new Box(minX, minY, maxX - minX, maxY - minY);
    }

    public static Box place(Box wanted, List<Box> occupied) {
        if (free(wanted, occupied)) {
            return wanted;
        }
        double lastX = CANVAS_W - wanted.w;
        double lastY = CANVAS_H - wanted.h;
        for (double x = wanted.x; x <= lastX; x += GAP) {
            for (double y = wanted.y; y <= lastY; y += GAP) {
                Box box = wanted.at(x, y);
                if (free(box, occupied)) return box;
            }
        }
        for (double y = 0; y <= lastY; y += GAP) {
            for (double x = 0; x <= lastX; x += GAP) {
                Box box = wanted.at(x, y);
                if (free(box, occupied)) return box;
            }
        }
        return wanted;
    }

    private static boolean free(Box box, List<Box> occupied) {
        for (Box other : occupied) {
            if (!box.clearOf(other)) return false;
        }
        return true;
    }
}
