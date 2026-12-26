package com.radiologistics.create.test;

import com.radiologistics.create.link.ScreenLayout;
import com.radiologistics.create.link.ScreenLayout.Cell;
import com.radiologistics.create.link.ScreenLayout.Panel;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ScreenLayoutTest {
    private static List<Cell> rows(String... rows) {
        List<Cell> cells = new ArrayList<>();
        for (int row = 0; row < rows.length; row++) {
            for (int i = 0; i < rows[row].length(); i++) {
                if (rows[row].charAt(i) == '#') {
                    cells.add(new Cell(i, rows.length - 1 - row));
                }
            }
        }
        return cells;
    }

    @Test
    public void fullRectanglesBecomeOneScreen() {
        assertEquals(List.of(new Panel(0, 0, 1, 1)), ScreenLayout.split(rows("#")));
        assertEquals(List.of(new Panel(1, 0, 2, 1)), ScreenLayout.split(rows("##")));
        assertEquals(List.of(new Panel(0, 0, 1, 3)), ScreenLayout.split(rows("#", "#", "#")));
        assertEquals(List.of(new Panel(1, 0, 2, 2)), ScreenLayout.split(rows("##", "##")));
        assertEquals(List.of(new Panel(2, 0, 3, 3)), ScreenLayout.split(rows("###", "###", "###")));
        assertEquals(List.of(new Panel(4, 0, 5, 2)), ScreenLayout.split(rows("#####", "#####")));
    }

    @Test
    public void unfinishedShapesSplitIntoRectangles() {
        assertEquals(List.of(new Panel(1, 0, 2, 1), new Panel(0, 1, 1, 1)), ScreenLayout.split(rows("#.", "##")));
        assertEquals(List.of(new Panel(2, 0, 3, 2), new Panel(1, 2, 2, 1)), ScreenLayout.split(rows("##.", "###", "###")));
        assertEquals(List.of(new Panel(2, 0, 1, 3), new Panel(0, 0, 1, 3), new Panel(1, 2, 1, 1)), ScreenLayout.split(rows("###", "#.#", "#.#")));
    }

    @Test
    public void everyScreenHasExactlyOneMainAtTheBottomCorner() {
        for (Panel panel : ScreenLayout.split(rows("####", "####", "##.."))) {
            int mains = 0;
            for (Cell cell : panel.cells()) {
                if (!panel.joins(cell, 0, -1) && !panel.joins(cell, 1, 0)) {
                    mains++;
                    assertEquals(panel.main(), cell);
                }
            }
            assertEquals(1, mains);
        }
    }

    @Test
    public void theSplitCoversEveryScreenOnceAndIgnoresTheOrder() {
        Random random = new Random(7);
        for (int round = 0; round < 200; round++) {
            List<Cell> cells = new ArrayList<>();
            for (int up = 0; up < 5; up++) {
                for (int right = 0; right < 6; right++) {
                    if (random.nextInt(4) != 0) {
                        cells.add(new Cell(right, up));
                    }
                }
            }
            List<Panel> panels = ScreenLayout.split(cells);
            Set<Cell> covered = new HashSet<>();
            for (Panel panel : panels) {
                for (Cell cell : panel.cells()) {
                    assertTrue(cells.contains(cell));
                    assertTrue(covered.add(cell), "covered twice " + cell);
                }
            }
            assertEquals(cells.size(), covered.size());
            Collections.shuffle(cells, random);
            assertEquals(panels, ScreenLayout.split(cells));
        }
    }

    @Test
    public void neighboursOfTwoScreensDoNotJoin() {
        Panel panel = new Panel(1, 0, 2, 2);
        assertTrue(panel.joins(new Cell(1, 0), -1, 0));
        assertTrue(panel.joins(new Cell(1, 0), 0, 1));
        assertFalse(panel.joins(new Cell(1, 0), 1, 0));
        assertFalse(panel.joins(new Cell(1, 0), 0, -1));
        assertFalse(panel.joins(new Cell(2, 0), -1, 0));
    }
}
