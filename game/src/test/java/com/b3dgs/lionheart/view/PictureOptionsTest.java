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
 * Test the options of the picture: the 25 pictures of 6_1 and 6_e in the original game (requirement V5).
 */
final class PictureOptionsTest
{
    /** Tolerance. */
    private static final double EPSILON = 1.0E-9;

    /**
     * Test the part of a step drawn: by default the part of the loop, so the flight is drawn at the rate of the screen;
     * with the option, in the flight only, the state after the second step of each picture: before the first step of
     * a picture (an odd count), after the second (an even count).
     */
    @Test
    void testHalfRate()
    {
        assertEquals(0.3, PictureOptions.DEFAULT.getAlpha(true, 7L, 0.3), EPSILON, "the rate of the screen");
        assertEquals(0.3, PictureOptions.ORIGINAL.getAlpha(false, 7L, 0.3), EPSILON, "outside the flight");
        assertEquals(0.0, PictureOptions.ORIGINAL.getAlpha(true, 7L, 0.3), EPSILON, "after the first step");
        assertEquals(1.0, PictureOptions.ORIGINAL.getAlpha(true, 8L, 0.3), EPSILON, "after the second step");
    }
}
