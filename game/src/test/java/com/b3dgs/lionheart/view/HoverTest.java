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
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Test the hover of the airship and of the metal dragon (hero.md, "1. Hover").
 */
final class HoverTest
{
    /** Steps watched. */
    private static final int STEPS = 5000;

    /**
     * Test the height: from rest, 0 to 7 lines, a line by step at most, every line reached.
     */
    @Test
    void testHeight()
    {
        final Hover hover = new Hover(1);
        hover.setHovering(true);
        assertEquals(0, hover.getLines());
        int seen = 0;
        int before = 0;
        for (int step = 1; step <= STEPS; step++)
        {
            hover.step(step);
            final int lines = hover.getLines();
            assertTrue(lines >= 0 && lines <= Hover.LINES_MAX);
            assertTrue(Math.abs(lines - before) <= 1);
            seen |= 1 << lines;
            before = lines;
        }
        assertEquals(0xFF, seen, "every line");
    }

    /**
     * Test a hero: on the map he takes its height, on his mount he goes back to his place, a line by step.
     */
    @Test
    void testHero()
    {
        final Hover hover = new Hover(2);
        hover.setHovering(true);
        int step = 0;
        while (hover.getLines() < 3)
        {
            step++;
            hover.step(step);
            hover.stepHero(0, 0);
        }
        assertEquals(0, hover.getHeroLines(0));
        for (int line = 1; line <= 3; line++)
        {
            hover.stepHero(0, hover.getLines());
            assertEquals(line, hover.getHeroLines(0));
        }
        hover.stepHero(0, hover.getLines());
        assertEquals(3, hover.getHeroLines(0));
        assertEquals(0, hover.getHeroLines(1));
        hover.stepHero(0, 0);
        assertEquals(2, hover.getHeroLines(0));
    }

    /**
     * Test the steps: the same steps give the same height whenever it is read, and a map that does not hover goes back
     * to its place.
     */
    @Test
    void testSteps()
    {
        final Hover each = new Hover(1);
        each.setHovering(true);
        for (int step = 1; step <= STEPS; step++)
        {
            each.step(step);
        }
        final Hover late = new Hover(1);
        late.step(STEPS + STEPS);
        assertEquals(0, late.getLines(), "at its place");
        late.setHovering(true);
        for (int i = 0; i < Hover.LINES_MAX; i++)
        {
            late.step(STEPS);
        }
        assertEquals(each.getLines(), late.getLines(), "the steps started again");
        late.setHovering(false);
        for (int i = 0; i < Hover.LINES_MAX; i++)
        {
            late.step(STEPS);
        }
        assertEquals(0, late.getLines());
    }
}
