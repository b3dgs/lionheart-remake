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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.scenery.LineScroll;
import com.b3dgs.lionheart.theme.ThemeExample;
import com.b3dgs.lionheart.theme.ThemeWater;

/**
 * Test {@link WaterWobble} by docs/reference/formats/copper.md, "Water", "Wobble": groups of 8 lines under the surface
 * shifted to the right by 0 to 6 pixels, a queue of 24 values moving up by one group per step, the new value
 * {@code 3 + sinus[count] / strength}.
 */
final class WaterWobbleTest
{
    /** Lines of the picture of the original under its first line. */
    private static final int LINES = 192;
    /** Height of the frame. */
    private static final int FRAME = 240;
    /** Steps of the long run: several turns of the sine table and targets of the strength. */
    private static final int STEPS = 5000;
    /** Seed of the tests. */
    private static final long SEED = 42L;
    /** Highest shift (copper.md: 0 to 6 pixels). */
    private static final int HIGHEST = 6;

    /**
     * Create a wobble.
     * 
     * @return The wobble.
     */
    private static WaterWobble create()
    {
        return new WaterWobble(new RandomSource(SEED), LINES, FRAME);
    }

    /**
     * Test the value of a place of the sine table: 3 at rest, 0 to 6 with the strongest divisor 4097, rounded towards
     * 0 as the division of the original.
     */
    @Test
    void testValue()
    {
        assertEquals(3, WaterWobble.getValue(0, WaterWobble.STRENGTH_START));
        assertEquals(HIGHEST, WaterWobble.getValue(128, WaterWobble.STRENGTH_MIN));
        assertEquals(0, WaterWobble.getValue(384, WaterWobble.STRENGTH_MIN));
        assertEquals(5, WaterWobble.getValue(128, 8192));
        assertEquals(1, WaterWobble.getValue(384, 8192));
        assertEquals(8192, WaterWobble.STRENGTH_START);
    }

    /**
     * Test the largest shift, the guard columns of the views: no place of the sine table and no strength shifts a
     * line by more than {@value WaterWobble#MAX_SHIFT} pixels, and the strongest reaches it.
     */
    @Test
    void testMaxShift()
    {
        int most = 0;
        for (int count = 0; count < WaterLevel.SINE_ENTRIES; count++)
        {
            for (int strength = WaterWobble.STRENGTH_MIN; strength <= WaterWobble.STRENGTH_START; strength++)
            {
                most = Math.max(most, WaterWobble.getValue(count, strength));
            }
        }
        assertEquals(WaterWobble.MAX_SHIFT, most);
        assertEquals(HIGHEST, WaterWobble.MAX_SHIFT);
    }

    /**
     * Test the groups: 24 as the original, more for a taller view.
     */
    @Test
    void testGroups()
    {
        assertEquals(WaterWobble.QUEUE, WaterWobble.getGroups(LINES));
        assertEquals(WaterWobble.QUEUE, WaterWobble.getGroups(1));
        assertEquals(30, WaterWobble.getGroups(FRAME));
        assertEquals(WaterWobble.QUEUE, create().getGroups());
    }

    /**
     * Test the queue: every value goes up by one group at each step, the new one enters at the bottom, all from 0 to
     * 6; the speed is 7 or 8, the strength between 4097 and 8192.
     */
    @Test
    void testQueue()
    {
        final WaterWobble wobble = create();
        for (int group = 0; group < wobble.getGroups(); group++)
        {
            assertEquals(WaterWobble.CENTER, wobble.getShift(group));
        }
        final int[] before = new int[wobble.getGroups()];
        for (int step = 0; step < STEPS; step++)
        {
            for (int group = 0; group < before.length; group++)
            {
                before[group] = wobble.getShift(group);
            }
            final int strength = wobble.getStrength();
            wobble.step();
            for (int group = 0; group + 1 < before.length; group++)
            {
                assertEquals(before[group + 1], wobble.getShift(group));
            }
            final int last = wobble.getShift(before.length - 1);
            assertEquals(WaterWobble.getValue(wobble.getCount(), strength), last);
            assertTrue(last >= 0 && last <= HIGHEST, () -> "Value " + last);
            assertTrue(wobble.getCount() >= 0 && wobble.getCount() < WaterLevel.SINE_ENTRIES);
            assertTrue(wobble.getSpeed() == 7 || wobble.getSpeed() == 8);
            assertTrue(wobble.getStrength() >= WaterWobble.STRENGTH_MIN
                       && wobble.getStrength() <= WaterWobble.STRENGTH_START);
            assertTrue(Math.abs(wobble.getStrength() - strength) <= WaterWobble.STRENGTH_STEP);
        }
        assertEquals(wobble.getShift(0), wobble.getShift(-1));
        assertEquals(wobble.getShift(before.length - 1), wobble.getShift(before.length));
    }

    /**
     * Test that the same seed gives the same wobble.
     */
    @Test
    void testSeed()
    {
        final WaterWobble a = create();
        final WaterWobble b = create();
        for (int step = 0; step < STEPS; step++)
        {
            a.step();
            b.step();
            assertEquals(a.getShift(a.getGroups() - 1), b.getShift(b.getGroups() - 1));
        }
    }

    /**
     * Test the offsets of the lines of the frame: 0 above the surface and out of the view, the value of the group of
     * 8 lines under it, counted from the first line under the surface.
     */
    @Test
    void testLines()
    {
        final WaterWobble wobble = create();
        for (int step = 0; step < STEPS / 10; step++)
        {
            wobble.step();
        }
        final int frameLine = 10;
        final int first = 50;
        final int height = 200;
        assertTrue(wobble.fill(frameLine, first, height, 1));
        final LineScroll scroll = wobble.getScroll();
        assertEquals(FRAME * DenseTextures.DENSEST, scroll.getLineCount());
        for (int line = 0; line < frameLine + first; line++)
        {
            assertEquals(0, scroll.getOffset(line), "Line " + line);
        }
        for (int line = frameLine + first; line < frameLine + height; line++)
        {
            final int group = (line - frameLine - first) / WaterWobble.GROUP_LINES;
            assertEquals(wobble.getShift(group), scroll.getOffset(line), "Line " + line);
            assertEquals(wobble.getShift(group), wobble.getShift(line - frameLine, first));
        }
        for (int line = frameLine + height; line < FRAME; line++)
        {
            assertEquals(0, scroll.getOffset(line), "Line " + line);
        }
        assertEquals(0, wobble.getShift(first - 1, first));

        for (int density = 2; density <= DenseTextures.DENSEST; density++)
        {
            assertTrue(wobble.fill(frameLine, first, height, density));
            for (int line = 0; line < FRAME * density; line++)
            {
                final int own = line / density - frameLine;
                final int shift = own < height ? wobble.getShift(own, first) * density : 0;
                assertEquals(shift, scroll.getOffset(line), density + ", line " + line);
            }
        }

        assertFalse(wobble.fill(frameLine, height, height, 1));
        for (int line = 0; line < FRAME; line++)
        {
            assertEquals(0, scroll.getOffset(line), "Line " + line);
        }
    }

    /**
     * Test that the water of a view has a wobble when its theme asks for one and steps it with the level.
     */
    @Test
    void testLevel()
    {
        final ThemeWater theme = ThemeExample.load().water();
        final WaterLevel level = new WaterLevel(theme, LINES, LINES, FRAME);
        assertEquals(theme.wobble(), level.getWobble() != null);
        assertNull(new WaterLevel(theme, LINES).getWobble());
        final ThemeWater calm = new ThemeWater(theme.line(),
                                               theme.shift(),
                                               theme.climb(),
                                               theme.color(),
                                               theme.fade(),
                                               theme.surface(),
                                               theme.steps(),
                                               false,
                                               theme.cover(),
                                               theme.margin());
        assertNull(new WaterLevel(calm, LINES, LINES, FRAME).getWobble());
        final ThemeWater wobbling = new ThemeWater(theme.line(),
                                                   theme.shift(),
                                                   theme.climb(),
                                                   theme.color(),
                                                   theme.fade(),
                                                   theme.surface(),
                                                   theme.steps(),
                                                   true,
                                                   theme.cover(),
                                                   theme.margin());
        final WaterLevel moved = new WaterLevel(wobbling, LINES, LINES, FRAME);
        assertNotNull(moved.getWobble());
        moved.step();
        assertEquals(WaterWobble.SPEED_START, moved.getWobble().getCount());
    }
}
