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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionheart.actor.ground.WaterLine;
import com.b3dgs.lionheart.theme.ThemeExample;
import com.b3dgs.lionheart.theme.ThemeWater;

/**
 * Test {@link WaterLevel} by docs/reference/specs/camera-display.md, "Water": a line of its own for a picture without
 * play, the line of the play read at each step.
 */
final class WaterLevelTest
{
    /** Height of the map, in pixels. */
    private static final int MAP_HEIGHT = 640;
    /** The table of the original. */
    private static final Path SINUS = Path.of("..", "original", "tables", "sinus.tsv");

    /**
     * Create a water of the example with another shift and climb.
     * 
     * @param shift The shift of the wave.
     * @param climb The speed of the rise.
     * @return The water.
     */
    private static WaterLevel water(int shift, int climb)
    {
        final ThemeWater theme = ThemeExample.load().water();
        return new WaterLevel(new ThemeWater(theme.line(),
                                             shift,
                                             climb,
                                             theme.color(),
                                             theme.fade(),
                                             theme.surface(),
                                             theme.steps(),
                                             theme.wobble(),
                                             theme.cover(),
                                             theme.margin()),
                              MAP_HEIGHT);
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
        assertEquals(WaterLevel.SINE_ENTRIES + WaterLevel.SINE_ENTRIES / 4, lines.size() - 1);
        for (int i = 1; i < lines.size(); i++)
        {
            final String[] cells = lines.get(i).split("\t");
            final int index = Integer.parseInt(cells[0]);
            assertEquals(Integer.parseInt(cells[1]), WaterLevel.sine(index % WaterLevel.SINE_ENTRIES), cells[0]);
        }
    }

    /**
     * Test the wave: no surface before the first step, then the rest line plus the high byte of the sine shifted, up
     * to {@code 64 >> shift} pixels, the counter moving by 2.
     */
    @Test
    void testWave()
    {
        for (final int shift : new int[]
        {
            1, 3, 5
        })
        {
            final WaterLevel water = water(shift, 0);
            assertEquals(WaterLevel.NONE, water.getLine());
            int lowest = Integer.MAX_VALUE;
            int highest = Integer.MIN_VALUE;
            for (int i = 0; i < WaterLevel.SINE_ENTRIES; i++)
            {
                water.step();
                lowest = Math.min(lowest, water.getLine());
                highest = Math.max(highest, water.getLine());
            }
            final int rest = MAP_HEIGHT - 48;
            assertEquals(rest + (64 >> shift), highest, "shift " + shift);
            assertEquals(rest - (64 >> shift), lowest, "shift " + shift);
            assertEquals(0, water.getCounter());
        }
        final WaterLevel water = water(3, 0);
        water.step();
        assertEquals(WaterLevel.WAVE_SPEED, water.getCounter());
        assertEquals(water.getLine() + WaterLevel.DRAWN, water.getFirstDrawnLine());
        assertEquals(water.getLine() - 500, water.getSurface(500));
        assertEquals(0, water.getSurface(MAP_HEIGHT));
    }

    /**
     * Test the parity of the waves: drawn one step out of two.
     */
    @Test
    void testParity()
    {
        final WaterLevel water = water(3, 0);
        water.step();
        assertFalse(water.isWaveStep());
        water.step();
        assertTrue(water.isWaveStep());
    }

    /**
     * Test the climb: {@code climb x 536} in 16.16 each step, back to the rest line at a start.
     */
    @Test
    void testClimb()
    {
        final WaterLevel water = water(3, 50);
        final int rest = MAP_HEIGHT - 48 << 16;
        for (int i = 0; i < 10; i++)
        {
            water.step();
        }
        assertEquals(rest - 10 * 50 * WaterLevel.CLIMB_BY_SPEED, water.getRestLine());

        water.start();
        assertEquals(rest, water.getRestLine());
        assertEquals(WaterLevel.NONE, water.getLine());
        water.setClimb(0);
        water.setRestLine(100);
        water.step();
        assertEquals(100 << 16, water.getRestLine());
    }

    /**
     * Test the water of a play: the line of the play read at each step of the drawing, never stepped by it, the parity
     * of the waves its own.
     */
    @Test
    void testPlayLine()
    {
        final ThemeWater theme = ThemeExample.load().water();
        final WaterLine line = WaterLine.create();
        line.setWater(MAP_HEIGHT, MAP_HEIGHT - 48, 3, 50);
        final WaterLevel water = new WaterLevel(theme, line, MAP_HEIGHT, MAP_HEIGHT);
        assertEquals(WaterLevel.NONE, water.getLine(), "no wave before the first step");
        line.step();
        line.step();
        water.step();
        assertEquals(line.getRealLine(), water.getLine());
        assertEquals(line.getCounter(), water.getCounter());
        assertEquals(2 * WaterLevel.WAVE_SPEED, line.getCounter(), "stepped by the play only");
        assertEquals((MAP_HEIGHT - 48 << 16) - 2 * 50 * WaterLevel.CLIMB_BY_SPEED, water.getRestLine());
        assertFalse(water.isWaveStep());
        water.start();
        assertEquals(MAP_HEIGHT - 48 - 1, line.getRest(), "the line of the play is started by the play");
    }
}
