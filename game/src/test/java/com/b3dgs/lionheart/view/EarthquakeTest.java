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
package com.b3dgs.lionheart.view;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Test {@link Earthquake} by docs/reference/specs/camera-display.md, "Earthquake".
 */
final class EarthquakeTest
{
    /** Horizontal offsets of the steps after a start. */
    private static final int[] X =
    {
        2, -2, -2, 1, 1, -1, -1, 2, 2, -2, -2, 0, 0, 0, 0, 0, 0, 0
    };
    /** Vertical offsets of the steps after a start, Y down. */
    private static final int[] Y =
    {
        3, -3, -3, 2, 2, -2, -2, 1, 1, -1, -1, 0, 0, 0, 0, 0, 0, 0
    };

    /**
     * Test the offsets: read before the count down, moving for 11 steps and counting 16.
     */
    @Test
    void testTable()
    {
        final Earthquake earthquake = new Earthquake();
        earthquake.step();
        assertEquals(0, earthquake.getOffsetX());
        assertEquals(0, earthquake.getCounter());

        earthquake.start();
        assertEquals(Earthquake.START_COUNTER, earthquake.getCounter());
        final int[] x = new int[X.length];
        final int[] y = new int[Y.length];
        for (int i = 0; i < x.length; i++)
        {
            earthquake.step();
            x[i] = earthquake.getOffsetX();
            y[i] = earthquake.getOffsetY();
        }
        assertArrayEquals(X, x);
        assertArrayEquals(Y, y);
        assertEquals(0, earthquake.getCounter());
    }

    /**
     * Test that a new start during an earthquake sets the counter back to 16.
     */
    @Test
    void testRestart()
    {
        final Earthquake earthquake = new Earthquake();
        earthquake.start();
        for (int i = 0; i < 5; i++)
        {
            earthquake.step();
        }
        assertEquals(Earthquake.START_COUNTER - 5, earthquake.getCounter());

        earthquake.start();
        earthquake.step();
        assertEquals(X[0], earthquake.getOffsetX());
        assertEquals(Earthquake.START_COUNTER - 1, earthquake.getCounter());
    }
}
