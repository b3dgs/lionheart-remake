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
package com.b3dgs.lionheart.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;

import org.junit.jupiter.api.Test;

/**
 * Test the marks of the cells.
 */
final class MarksTest
{
    /**
     * Test the constructor.
     * 
     * @throws ReflectiveOperationException If the constructor is not found.
     */
    @Test
    void testConstructorPrivate() throws ReflectiveOperationException
    {
        final Constructor<Marks> constructor = Marks.class.getDeclaredConstructor();
        constructor.setAccessible(true);

        final InvocationTargetException exception = assertThrows(InvocationTargetException.class,
                                                                 constructor::newInstance);
        assertInstanceOf(UnsupportedOperationException.class, exception.getCause());
    }

    /**
     * Test the masks: the flag {@code n} of the level converter is the bit {@code 1 << n}, one bit each.
     */
    @Test
    void testMasks()
    {
        assertEquals(Marks.ROPE, 1 << 0);
        assertEquals(Marks.CLIMBING, 1 << 1);
        assertEquals(Marks.DAMAGING, 1 << 2);
        assertEquals(Marks.DEADLY, 1 << 3);
        assertEquals(Marks.DESTRUCTIBLE, 1 << 4);
        assertEquals(0xFFF, Marks.ALL);
    }

    /**
     * Test the marks of a kept wall: after those of a kept floor, the left then the right.
     */
    @Test
    void testWallMasks()
    {
        assertEquals(Marks.WALL_LEFT, 1 << 10);
        assertEquals(Marks.WALL_RIGHT, 1 << 11);
        assertEquals(Marks.WALLS, Marks.WALL_LEFT | Marks.WALL_RIGHT);
        assertEquals(0, Marks.WALLS & Marks.FLOOR_ALL);
    }

    /**
     * Test the marks of a kept floor: the bits 0, 1, 3 and 5 of the ground byte of the original, after the flags.
     */
    @Test
    void testFloorMasks()
    {
        assertEquals(Marks.FLOOR, 1 << 5);
        assertEquals(Marks.FLOOR_SLOPE_LOW, 1 << 6);
        assertEquals(Marks.FLOOR_SLOPE_HIGH, 1 << 7);
        assertEquals(Marks.FLOOR_TO_LEFT, 1 << 8);
        assertEquals(Marks.FLOOR_HALF, 1 << 9);
        assertEquals(0x3E0, Marks.FLOOR_ALL);
    }
}
