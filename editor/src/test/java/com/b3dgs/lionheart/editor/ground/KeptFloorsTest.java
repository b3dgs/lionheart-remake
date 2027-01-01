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
package com.b3dgs.lionheart.editor.ground;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.editor.swing.GroundSurface;
import com.b3dgs.lionheart.core.Marks;

/**
 * Test the floors that the cells keep by their marks.
 */
final class KeptFloorsTest
{
    /**
     * Get the surface of a cell that keeps its floor.
     * 
     * @param marks The other marks.
     * @return The surface.
     */
    private static GroundSurface get(int marks)
    {
        return new KeptFloors().get(null, 0, Marks.FLOOR | marks);
    }

    /**
     * Test the floors: none, flat, and each slope, both ways.
     */
    @Test
    void testFloors()
    {
        assertNull(get(0));
        assertEquals(GroundSurface.FLOOR, get(Marks.FLOOR_HALF));
        assertEquals(new GroundSurface(0.5, 0.0), get(Marks.FLOOR_SLOPE_LOW));
        assertEquals(new GroundSurface(1.0, 0.5), get(Marks.FLOOR_SLOPE_LOW | Marks.FLOOR_HALF));
        assertEquals(new GroundSurface(0.0, 0.5), get(Marks.FLOOR_SLOPE_LOW | Marks.FLOOR_TO_LEFT));
        assertEquals(new GroundSurface(1.0, 0.0), get(Marks.FLOOR_SLOPE_HIGH));
        assertEquals(new GroundSurface(0.0, 1.0), get(Marks.FLOOR_SLOPE_HIGH | Marks.FLOOR_TO_LEFT));
        assertEquals(new GroundSurface(2.0, 0.0), get(Marks.FLOOR_SLOPE_LOW | Marks.FLOOR_SLOPE_HIGH));
    }
}
