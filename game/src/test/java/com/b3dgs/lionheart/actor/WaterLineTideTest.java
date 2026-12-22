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
package com.b3dgs.lionheart.actor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.b3dgs.lionheart.core.Scale;

/**
 * Test the tide of the line of the water (docs/remake/underworld.md, "Tide").
 */
final class WaterLineTideTest
{
    /** Height of the map, pixels. */
    private static final int HEIGHT = 640;

    /**
     * Create a water with a tide.
     * 
     * @param rest The rest line, pixels over the bottom of the map.
     * @param depth The way of the line around it.
     * @param speed The advance by step, radians.
     * @param raise The raise.
     * @return The line, started.
     */
    private static WaterLine create(int rest, int depth, double speed, int raise)
    {
        final WaterLine water = WaterLine.create();
        water.setWater(HEIGHT, HEIGHT - rest, 0, 0);
        water.setTide(depth, speed, raise, 0.48);
        return water;
    }

    /**
     * Get the level.
     * 
     * @param water The line.
     * @return The level, pixels over the bottom of the map.
     */
    private static double getLevel(WaterLine water)
    {
        return Scale.toPixels(water.getLine());
    }

    /**
     * Run steps.
     * 
     * @param water The line.
     * @param count The steps.
     */
    private static void step(WaterLine water, int count)
    {
        for (int i = 0; i < count; i++)
        {
            water.step();
        }
    }

    /**
     * Test the level at given steps: the highest at the start, the middle at a quarter of the period, the lowest at
     * its half.
     * 
     * @param rest The middle.
     * @param depth The depth.
     * @param speed The speed.
     * @param raise The raise.
     * @param steps The steps.
     * @param level The level.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "224, 160, 0.004, 0, 0, 384", "224, 160, 0.004, 0, 393, 224", "224, 160, 0.004, 0, 785, 64",
        "224, 160, 0.004, 0, 1571, 384", "80, 48, 0.013, 0, 0, 128", "80, 48, 0.013, 0, 242, 32",
        "80, 48, 0.013, 0, 483, 128", "-72, 24, 0.006, 128, 0, -48", "-72, 24, 0.006, 128, 100, -4",
        "-72, 24, 0.006, 128, 267, 55", "-72, 24, 0.006, 128, 524, 32", "-72, 24, 0.006, 128, 1047, 80"
    })
    // CHECKSTYLE OFF: ParameterNumber
    void testLevel(int rest, int depth, double speed, int raise, int steps, int level)
    // CHECKSTYLE ON: ParameterNumber
    {
        final WaterLine water = create(rest, depth, speed, raise);
        assertTrue(water.isMoving());
        step(water, steps);
        assertEquals(level, getLevel(water), 1.0);
    }

    /**
     * Test the limits over a long time: the place in the cosine goes round without a jump, a step moves the line by
     * less than a pixel.
     */
    @Test
    void testLimits()
    {
        final WaterLine water = create(224, 160, 0.004, 0);
        double before = getLevel(water);
        double lowest = before;
        double highest = before;
        for (int i = 0; i < 100_000; i++)
        {
            water.step();
            final double level = getLevel(water);
            assertTrue(Math.abs(level - before) <= 1.0, "step " + i);
            lowest = Math.min(lowest, level);
            highest = Math.max(highest, level);
            before = level;
        }
        assertEquals(64.0, lowest);
        assertEquals(384.0, highest);
    }

    /**
     * Test a restart: the raise starts again, not the place in the cosine.
     */
    @Test
    void testRestart()
    {
        final WaterLine water = create(-72, 24, 0.006, 128);
        step(water, 524);
        assertEquals(32.0, getLevel(water), 1.0);
        water.start();
        assertEquals(32.0 - 128.0, getLevel(water), 1.0);
        step(water, 267);
        assertEquals(-72.0 + 128.0 + 24.0 * Math.cos(791 * 0.006), getLevel(water), 1.0);
    }

    /**
     * Test the stop: the line does not move until the next start, the counter of the waves goes on.
     */
    @Test
    void testStop()
    {
        final WaterLine water = create(-72, 24, 0.006, 128);
        step(water, 150);
        final double level = getLevel(water);
        final int counter = water.getCounter();
        water.stopTide();
        step(water, 100);
        assertEquals(level, getLevel(water));
        assertEquals((counter + 100 * WaterLine.WAVE_SPEED) % WaterLine.SINE_ENTRIES, water.getCounter());
        water.start();
        final double again = getLevel(water);
        step(water, 100);
        assertTrue(getLevel(water) > again + 20.0);
    }

    /**
     * Test that a water given a tide of depth 0 has the wave of the original.
     */
    @Test
    void testNone()
    {
        final WaterLine water = WaterLine.create();
        water.setWater(HEIGHT, HEIGHT - 48, 3, 0);
        final WaterLine other = WaterLine.create();
        other.setWater(HEIGHT, HEIGHT - 48, 3, 0);
        other.setTide(0, 0.0, 0, 0.0);
        for (int i = 0; i < 512; i++)
        {
            water.step();
            other.step();
            assertEquals(water.getLine(), other.getLine());
        }
    }
}
