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
 * Test {@link Scale} on numbers of the specs.
 */
final class ScaleTest
{
    /** Precision of a conversion. */
    private static final double PRECISION = 1.0E-12;

    /**
     * Test the constructor.
     * 
     * @throws ReflectiveOperationException If the constructor is not found.
     */
    @Test
    void testConstructorPrivate() throws ReflectiveOperationException
    {
        final Constructor<Scale> constructor = Scale.class.getDeclaredConstructor();
        constructor.setAccessible(true);

        final InvocationTargetException exception = assertThrows(InvocationTargetException.class,
                                                                 constructor::newInstance);
        assertInstanceOf(UnsupportedOperationException.class, exception.getCause());
    }

    /**
     * Test the units: 50 steps per second, one tile of 16 pixels is one meter.
     */
    @Test
    void testUnits()
    {
        assertEquals(50, Scale.RATE);
        assertEquals(0.02, Scale.STEP_SECONDS, PRECISION);
        assertEquals(16, Scale.TILE_PIXELS);
        assertEquals(16.0, Scale.PIXELS_PER_METER, PRECISION);
        assertEquals(Scale.TILE_METERS, Scale.toMeters(Scale.TILE_PIXELS), PRECISION);
    }

    /**
     * Test the lengths: the right limit of the camera, {@code mapW x 16 - 304} (camera-display.md, "Constants and
     * tables"), for a map of 100 tiles.
     */
    @Test
    void testLengths()
    {
        final int mapTiles = 100;
        final double rightLimit = mapTiles * Scale.TILE_PIXELS - 304.0;

        assertEquals(81.0, Scale.toMeters(rightLimit), PRECISION);
        assertEquals(rightLimit, Scale.toPixels(Scale.toMeters(rightLimit)), PRECISION);
    }

    /**
     * Test the vertical positions: y downwards from the top in the specs, upwards from the bottom in the engine. The
     * ground of the first boss is at y = 1104 (bosses.md, "Objects of boss 1"), in a map of 75 tiles (1200 pixels).
     */
    @Test
    void testVertical()
    {
        final double height = 1200.0;

        assertEquals(6.0, Scale.toMetersY(1104.0, height), PRECISION);
        assertEquals(1104.0, Scale.toPixelsY(6.0, height), PRECISION);
        assertEquals(height / Scale.PIXELS_PER_METER, Scale.toMetersY(0.0, height), PRECISION);
        assertEquals(0.0, Scale.toMetersY(height, height), PRECISION);
    }

    /**
     * Test the durations: the egg of the first boss explodes 52 frames after it lands (bosses.md, "Objects of boss
     * 1").
     */
    @Test
    void testDurations()
    {
        assertEquals(1.04, Scale.toSeconds(52L), PRECISION);
        assertEquals(52L, Scale.toSteps(1.04));
        assertEquals(1L, Scale.toSteps(0.011));
        assertEquals(0L, Scale.toSteps(0.009));
    }

    /**
     * Test the speeds and accelerations: the egg of the first boss starts upwards at 1.75 pixels per frame and gains
     * 0.25 downwards each frame (bosses.md, "Objects of boss 1"); the ride scrolls at 3 pixels per step
     * (camera-display.md, "Constants and tables").
     */
    @Test
    void testSpeeds()
    {
        assertEquals(9.375, Scale.toSpeed(3.0), PRECISION);
        assertEquals(5.46875, Scale.toSpeedY(-1.75), PRECISION);
        assertEquals(-39.0625, Scale.toAccelerationY(0.25), PRECISION);
        assertEquals(39.0625, Scale.toAcceleration(0.25), PRECISION);
    }

    /**
     * Test the interpolation of the drawing between two steps.
     */
    @Test
    void testInterpolate()
    {
        assertEquals(2.0, Scale.interpolate(2.0, 4.0, 0.0), PRECISION);
        assertEquals(3.0, Scale.interpolate(2.0, 4.0, 0.5), PRECISION);
        assertEquals(4.0, Scale.interpolate(2.0, 4.0, 1.0), PRECISION);
    }
}
