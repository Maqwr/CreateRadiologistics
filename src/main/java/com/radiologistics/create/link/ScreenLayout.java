package com.radiologistics.create.link;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class ScreenLayout {
    public record Cell(int right, int up) {
    }

    public record Panel(int right, int bottom, int width, int height) {
        public Cell main() {
            return new Cell(right, bottom);
        }

        public boolean contains(int cellRight, int cellUp) {
            return cellRight <= right && cellRight > right - width && cellUp >= bottom && cellUp < bottom + height;
        }

        public boolean joins(Cell cell, int stepRight, int stepUp) {
            return contains(cell.right(), cell.up()) && contains(cell.right() + stepRight, cell.up() + stepUp);
        }

        public List<Cell> cells() {
            List<Cell> cells = new ArrayList<>(width * height);
            for (int up = bottom; up < bottom + height; up++) {
                for (int r = right; r > right - width; r--) {
                    cells.add(new Cell(r, up));
                }
            }
            return cells;
        }
    }

    private ScreenLayout() {
    }

    public static List<Panel> split(Collection<Cell> cells) {
        List<Cell> order = new ArrayList<>(cells);
        order.sort(Comparator.comparingInt(Cell::up).thenComparing(Comparator.comparingInt(Cell::right).reversed()));
        Set<Cell> free = new HashSet<>(cells);
        List<Panel> panels = new ArrayList<>();
        for (Cell corner : order) {
            if (!free.contains(corner)) {
                continue;
            }
            int width = 1;
            while (free.contains(new Cell(corner.right() - width, corner.up()))) {
                width++;
            }
            int height = 1;
            while (rowIsFree(free, corner, width, height)) {
                height++;
            }
            Panel panel = new Panel(corner.right(), corner.up(), width, height);
            panel.cells().forEach(free::remove);
            panels.add(panel);
        }
        return panels;
    }

    private static boolean rowIsFree(Set<Cell> free, Cell corner, int width, int row) {
        for (int i = 0; i < width; i++) {
            if (!free.contains(new Cell(corner.right() - i, corner.up() + row))) {
                return false;
            }
        }
        return true;
    }
}
