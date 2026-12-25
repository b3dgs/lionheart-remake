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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.theme.ThemeBubbles;
import com.b3dgs.lionheart.theme.ThemeWater;

/**
 * Test the rule of the bubbles of a surface ({@link SurfaceBubbles}, docs/remake/desert.md, "Quicksand"): the places,
 * the start of each bubble, its pictures, its end, the column drawn again at each period, the same bubbles from the
 * same seed.
 */
final class SurfaceBubblesTest
{
    /** The bubbles of the quicksand. */
    private static final ThemeBubbles BUBBLES = new ThemeBubbles("theme/bubbles.png", 37, 200, 7, -3);
    /** Pictures of a bubble. */
    private static final int PICTURES = 8;
    /** Width of the map of d-1, pixels. */
    private static final int WIDTH = 112 * 16;

    /**
     * Create the bubbles of d-1.
     * 
     * @return The bubbles.
     */
    private static SurfaceBubbles create()
    {
        return new SurfaceBubbles(BUBBLES, PICTURES, WIDTH, new RandomSource(SurfaceBubbles.SEED));
    }

    /**
     * Test the places: as many as fit in the map, each bubble inside its place.
     */
    @Test
    void testPlaces()
    {
        final SurfaceBubbles bubbles = create();
        assertEquals(WIDTH / 37, bubbles.getCount());
        assertEquals(0, new SurfaceBubbles(BUBBLES, PICTURES, 36, new RandomSource(1L)).getCount());
        for (int i = 0; i < bubbles.getCount(); i++)
        {
            final double left = Scale.toPixels(bubbles.getLeft(i));
            assertTrue(left >= i * 37.0 && left < (i + 1) * 37.0, i + ": " + left);
        }
        final RandomSource random = new RandomSource(1L);
        assertThrows(IllegalArgumentException.class, () -> new SurfaceBubbles(BUBBLES, 0, WIDTH, random));
    }

    /**
     * Test a period of each place: it starts with the picture 0, a new picture every 7 steps up to the picture 7, then
     * no bubble until the next period, which draws its column again, inside the place.
     */
    @Test
    void testPeriod()
    {
        final SurfaceBubbles bubbles = create();
        final int place = 3;
        int previous = bubbles.getPicture(place);
        int steps = 0;
        while (!(previous == SurfaceBubbles.NONE && bubbles.getPicture(place) == 0))
        {
            previous = bubbles.getPicture(place);
            bubbles.step();
            steps++;
            assertTrue(steps <= 200, "no start");
        }
        final Set<Double> lefts = new HashSet<>();
        for (int period = 0; period < 20; period++)
        {
            lefts.add(Double.valueOf(bubbles.getLeft(place)));
            final double left = Scale.toPixels(bubbles.getLeft(place));
            assertTrue(left >= place * 37.0 && left < (place + 1) * 37.0, Double.toString(left));
            for (int step = 0; step < 200; step++)
            {
                final int expected = step / 7 < PICTURES ? step / 7 : SurfaceBubbles.NONE;
                assertEquals(expected, bubbles.getPicture(place), "step " + step);
                assertEquals(left, Scale.toPixels(bubbles.getLeft(place)), "step " + step);
                bubbles.step();
            }
        }
        assertTrue(lefts.size() > 1, "the column changes");
    }

    /**
     * Test that the places start at different steps, and that the same seed gives the same bubbles, another seed
     * others.
     */
    @Test
    void testSeed()
    {
        final SurfaceBubbles first = create();
        final SurfaceBubbles second = create();
        final SurfaceBubbles other = new SurfaceBubbles(BUBBLES, PICTURES, WIDTH, new RandomSource(7L));
        final Set<Integer> shown = new HashSet<>();
        boolean differs = false;
        for (int step = 0; step < 400; step++)
        {
            for (int i = 0; i < first.getCount(); i++)
            {
                assertEquals(first.getPicture(i), second.getPicture(i));
                assertEquals(first.getLeft(i), second.getLeft(i));
                differs |= first.getLeft(i) != other.getLeft(i);
                if (step == 0)
                {
                    shown.add(Integer.valueOf(first.getPicture(i)));
                }
            }
            first.step();
            second.step();
            other.step();
        }
        assertTrue(differs);
        assertTrue(shown.size() > 2, shown.toString());
    }

    /**
     * Test the bubbles of a water: none without the member or without its picture.
     */
    @Test
    void testCreate()
    {
        final ThemeWater plain = new ThemeWater(-48, 5, 0, 0, 0x7233, new int[]
        {
            0xFFDDCC, 0xCCBB99, 0x998877
        }, 8, false, true, 64);
        assertNull(SurfaceBubbles.create(plain, new IndexedPicture(1, 2, 128, 16), WIDTH));
        assertNull(SurfaceBubbles.create(null, null, WIDTH));
        final ThemeWater drawn = new ThemeWater(-48, 5, 0, 0, 0x7233, plain.surface(), 8, false, true, 64,
                                                ThemeWater.Tide.NONE, "theme/waves.png", BUBBLES,
                                                ThemeWater.DEFAULT_PERIOD);
        assertNull(SurfaceBubbles.create(drawn, null, WIDTH));
        assertEquals(WIDTH / 37, SurfaceBubbles.create(drawn, new IndexedPicture(1, 2, 128, 16), WIDTH).getCount());
    }
}
