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

import org.junit.jupiter.api.Test;

/**
 * Test the steps of the slide between two themes (docs/remake/themes.md, "Slide between two themes").
 */
final class SlideStepsTest
{
    /** Precision of a part. */
    private static final double EPSILON = 1.0E-9;

    /**
     * Test a whole slide from the other theme: 100 steps of the same part, then nothing.
     */
    @Test
    void testWhole()
    {
        final SlideSteps steps = new SlideSteps(true);
        assertEquals(100, SlideSteps.STEPS);
        for (int i = 0; i <= SlideSteps.STEPS; i++)
        {
            assertEquals(1.0 - i / 100.0, steps.getPart(), EPSILON);
            steps.step(false);
        }
        assertEquals(0.0, steps.getPart());
    }

    /**
     * Test a slide that turns back in its middle: it goes back from where it is, without a jump.
     */
    @Test
    void testBack()
    {
        final SlideSteps steps = new SlideSteps(false);
        for (int i = 0; i < 40; i++)
        {
            steps.step(true);
        }
        assertEquals(0.4, steps.getPart(), EPSILON);
        for (int i = 0; i < 15; i++)
        {
            steps.step(false);
        }
        assertEquals(0.25, steps.getPart(), EPSILON);
        for (int i = 0; i < 200; i++)
        {
            steps.step(true);
        }
        assertEquals(1.0, steps.getPart());
    }

    /**
     * Test the end at once.
     */
    @Test
    void testSettle()
    {
        final SlideSteps steps = new SlideSteps(true);
        steps.step(false);
        steps.settle(false);
        assertEquals(0.0, steps.getPart());
        steps.settle(true);
        assertEquals(1.0, steps.getPart());
    }
}
