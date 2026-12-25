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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionheart.core.Scale;

/**
 * Test the line of the water of a play, a state of the step (docs/reference/formats/copper.md, "Water";
 * docs/reference/specs/camera-display.md, "Level, each step"; game-loop.md, "Start and restart", point 7).
 */
final class WaterLineTest
{
    /** Height of the map of 7_1: 160 rows. */
    private static final int MAP_HEIGHT = 2560;
    /** Rest line of 7_1 at each start: {@code mapH x 16 - 48}. */
    private static final int REST = MAP_HEIGHT - 48;
    /** Speed of the rise of 7_1 at each start. */
    private static final int CLIMB = 50;
    /** Shift of the wave of 7_1 ({@code waterHeight} 3). */
    private static final int SHIFT = 3;
    /** The table of the original. */
    private static final Path SINUS = Path.of("..", "original", "tables", "sinus.tsv");

    /**
     * Create the water of 7_1.
     *
     * @return The line, started.
     */
    private static WaterLine water()
    {
        final WaterLine water = WaterLine.create();
        water.setWater(MAP_HEIGHT, REST, SHIFT, CLIMB);
        return water;
    }

    /**
     * Test the period of the wave: twice longer, the line of a step is the one of half this step in the original, and
     * the place in the sine table that the pictures of the waves follow does not change.
     */
    @Test
    void testPeriod()
    {
        final WaterLine water = WaterLine.create();
        final WaterLine slow = WaterLine.create();
        water.setWater(MAP_HEIGHT, REST, 1, 0);
        slow.setWater(MAP_HEIGHT, REST, 1, 0);
        slow.setPeriod(2 * WaterLine.WAVE_PERIOD);
        for (int i = 0; i < 2 * WaterLine.WAVE_PERIOD; i++)
        {
            water.step();
            slow.step();
            slow.step();
            assertEquals(water.getRealLine(), slow.getRealLine());
            assertEquals(2 * water.getCounter() % WaterLine.SINE_ENTRIES, slow.getCounter());
        }
        assertEquals(256, WaterLine.WAVE_PERIOD);
    }

    /**
     * Test the sine table against the table of the original: 512 entries, then the first 128 again.
     *
     * @throws IOException If the table cannot be read.
     */
    @Test
    void testSine() throws IOException
    {
        final List<String> lines = Files.readAllLines(SINUS);
        for (int i = 1; i < lines.size(); i++)
        {
            final String[] cells = lines.get(i).split("\t");
            final int index = Integer.parseInt(cells[0]);
            assertEquals(Integer.parseInt(cells[1]), WaterLine.sine(index % WaterLine.SINE_ENTRIES), cells[0]);
        }
    }

    /**
     * Test the start of 7_1: the rest line {@code mapH x 16 - 48}, the line of the wave at it until the first step, in
     * meters 48 pixels over the bottom of the map; a rising water.
     */
    @Test
    void testStart()
    {
        final WaterLine water = water();
        assertTrue(water.isMoving());
        assertTrue(water.isRising());
        assertEquals(REST, water.getRest());
        assertEquals(REST, water.getRealLine());
        assertEquals(CLIMB, water.getClimb());
        assertEquals(Scale.toMeters(48.0), water.getLine(), 1.0E-9);
    }

    /**
     * Test the rise after N steps from a start: {@code waterLine -= 50 x 536} in 16.16 each step (0.409 pixel), the
     * wave {@code (sinus[2N] >> 8) >> 3} added, rounded down.
     */
    @Test
    void testRise()
    {
        final WaterLine water = water();
        final int steps = 500;
        for (int i = 0; i < steps; i++)
        {
            water.step();
        }
        final int rest = (REST << WaterLine.FRACTION) - steps * CLIMB * WaterLine.CLIMB_BY_SPEED;
        assertEquals(rest, water.getRestFixed());
        assertEquals(REST - 205, water.getRest(), "0.409 pixel per step, 204.5 pixels in 500 steps");
        final int counter = steps * WaterLine.WAVE_SPEED % WaterLine.SINE_ENTRIES;
        assertEquals(counter, water.getCounter());
        assertEquals((rest >> WaterLine.FRACTION) + (WaterLine.sine(counter) >> 8 >> SHIFT), water.getRealLine());
        assertEquals(Scale.toMetersY(water.getRealLine(), MAP_HEIGHT), water.getLine(), 1.0E-9);
    }

    /**
     * Test the wave of a water that does not rise: up to {@code 64 >> shift} pixels around the rest line, a period of
     * 256 steps.
     */
    @Test
    void testWave()
    {
        final WaterLine water = WaterLine.create();
        water.setWater(MAP_HEIGHT, MAP_HEIGHT - 128, 1, 0);
        assertFalse(water.isRising());
        int lowest = Integer.MAX_VALUE;
        int highest = Integer.MIN_VALUE;
        for (int i = 0; i < WaterLine.SINE_ENTRIES / WaterLine.WAVE_SPEED; i++)
        {
            water.step();
            lowest = Math.min(lowest, water.getRealLine());
            highest = Math.max(highest, water.getRealLine());
        }
        assertEquals(MAP_HEIGHT - 128 + 32, highest);
        assertEquals(MAP_HEIGHT - 128 - 32, lowest);
        assertEquals(0, water.getCounter());
    }

    /**
     * Test a restart: the rest line and the speed of the start again, the place in the sine table kept (game-loop.md,
     * "Start and restart": {@code waveCounter} never written by a start).
     */
    @Test
    void testRestart()
    {
        final WaterLine water = water();
        for (int i = 0; i < 10; i++)
        {
            water.step();
        }
        water.setClimb(100);
        water.start();
        assertEquals(REST, water.getRest());
        assertEquals(REST, water.getRealLine());
        assertEquals(CLIMB, water.getClimb());
        assertEquals(10 * WaterLine.WAVE_SPEED, water.getCounter());
    }

    /**
     * Test the line and its speed set by the stage (the lava of the last boss, a marker): the fraction cleared, the
     * new speed from the next step.
     */
    @Test
    void testSetLine()
    {
        final WaterLine water = water();
        water.step();
        water.setRest(1000);
        water.setClimb(-4);
        assertEquals(1000 << WaterLine.FRACTION, water.getRestFixed());
        water.step();
        assertEquals((1000 << WaterLine.FRACTION) + 4 * WaterLine.CLIMB_BY_SPEED, water.getRestFixed(), "down");
    }

    /**
     * Test a line that does not move ({@link WaterLine#set(double)}): no wave, no rise, none by default; and the line
     * of a play shared by its actors.
     */
    @Test
    void testFixed()
    {
        final WaterLine water = water();
        water.set(2.0);
        assertFalse(water.isMoving());
        water.step();
        assertEquals(2.0, water.getLine(), 1.0E-9);
        assertTrue(Double.isNaN(WaterLine.create().getLine()));

        final ActorFixture play = new ActorFixture();
        assertSame(WaterLine.get(play.getActors()), WaterLine.get(play.getActors()));
    }
}
