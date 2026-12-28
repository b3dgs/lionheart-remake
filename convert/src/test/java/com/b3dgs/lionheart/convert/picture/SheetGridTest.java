/*
 * Copyright (C) 2013-2026 Byron 3D Games Studio (www.b3dgs.com) Pierre-Alexandre (contact@b3dgs.com)
 * 
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 * 
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 * 
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
package com.b3dgs.lionheart.convert.picture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Test {@link SheetGrid}: the grid of a sheet, and a picture arranged in it.
 */
final class SheetGridTest
{
    /**
     * Test the grids: no empty cell when a grid allows it, near a square, the wide one of two.
     */
    @Test
    void testGrid()
    {
        assertEquals(new SheetGrid(1, 1), SheetGrid.of(1, 16, 16));
        assertEquals(new SheetGrid(3, 1), SheetGrid.of(3, 16, 16));
        assertEquals(new SheetGrid(1, 3), SheetGrid.of(3, 48, 16));
        assertEquals(new SheetGrid(3, 2), SheetGrid.of(5, 16, 16));
        assertEquals(new SheetGrid(4, 2), SheetGrid.of(8, 16, 16));
        assertEquals(new SheetGrid(3, 3), SheetGrid.of(9, 16, 16));
        assertEquals(new SheetGrid(4, 4), SheetGrid.of(16, 96, 80));
    }

    /**
     * Test the bounds of a picture over a large range of cells: the longest side, the ratio but for few cells that are
     * long themselves.
     */
    @Test
    void testBounds()
    {
        for (int count = 1; count <= 128; count++)
        {
            final SheetGrid grid = SheetGrid.of(count, 74, 79);
            final int width = grid.columns() * 74;
            final int height = grid.rows() * 79;
            assertTrue(grid.columns() * grid.rows() >= count, "cells " + count);
            assertTrue(Math.max(width, height) <= SheetGrid.MAX_SIZE, "size " + count);
            assertTrue(Math.max(width, height) <= SheetGrid.MAX_RATIO * Math.min(width, height), "ratio " + count);
        }
        assertEquals(new SheetGrid(1, 16), SheetGrid.of(16, 288, 11));
    }

    /**
     * Test cells arranged again: those kept, in their new order, the last ones transparent.
     */
    @Test
    void testArrange()
    {
        final IndexedPicture source = new IndexedPicture(4, 1, new int[8], 0);
        for (int x = 0; x < 4; x++)
        {
            source.set(x, 0, x + 1);
        }

        final IndexedPicture sheet = new SheetGrid(2, 2).arrange(source, 1, 1, 3, 0, 2);

        assertEquals(2, sheet.getWidth());
        assertEquals(2, sheet.getHeight());
        assertEquals(4, sheet.get(0, 0));
        assertEquals(1, sheet.get(1, 0));
        assertEquals(3, sheet.get(0, 1));
        assertTrue(sheet.isTransparent(1, 1));
    }
}
