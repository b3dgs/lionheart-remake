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
package com.b3dgs.lionheart.cinematic;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

/**
 * Test the colours of the programs and their fades (specs/cinematics.md 1.1).
 */
final class PalettesTest
{
    /**
     * Count the steps of the fade from a palette to another.
     * 
     * @param from The first palette.
     * @param to The target.
     * @return The steps until the colours of both are those of the target.
     */
    private static int countSteps(int[] from, int[] to)
    {
        final int count = Math.min(from.length, to.length);
        final int[] colors = Arrays.copyOf(from, count);
        final int[] target = Arrays.copyOf(to, count);
        int steps = 0;
        while (!Arrays.equals(colors, target))
        {
            Palettes.step(colors, target, 0, count);
            steps++;
        }
        return steps;
    }

    /**
     * Test that each component moves by 1 toward its target, and stays when equal.
     */
    @Test
    void testStep()
    {
        assertEquals(0x111, Palettes.step(0x000, 0xFFF));
        assertEquals(0xE11, Palettes.step(0xF00, 0x0F1));
        assertEquals(0x5A5, Palettes.step(0x5A5, 0x5A5));
        final int[] colors =
        {
            0x000, 0xFFF, 0x888
        };
        Palettes.step(colors, new int[]
        {
            0xFFF, 0x000
        }, 1, 2);
        assertArrayEquals(new int[]
        {
            0x000, 0xFFF, 0x777
        }, colors);
    }

    /**
     * Test the steps of the fades of the table of specs/cinematics.md 1.1, computed from the palettes of the pictures.
     */
    @Test
    void testStepsOfTheFades()
    {
        final int[] black = new int[Palettes.COLORS];
        assertEquals(14, countSteps(black, Intro.palette("landscape")));
        assertEquals(15, countSteps(black, Intro.palette("corridor-0")));
        assertEquals(12, countSteps(black, Intro.palette("dressing")));
        assertEquals(11, countSteps(black, Intro.palette("roar")));
        assertEquals(13, countSteps(black, Intro.palette("castle")));
        assertEquals(13, countSteps(black, Intro.palette("story")));
        assertEquals(14, countSteps(Intro.palette("roar"), Intro.FILE.getPalette("lightning")));
    }

    /**
     * Test the reading of a palette and the colours of the screen.
     */
    @Test
    void testParse()
    {
        assertArrayEquals(new int[]
        {
            0x000, 0x9AB
        }, Palettes.parse(" 000  9ab "));
        assertThrows(IllegalArgumentException.class, () -> Palettes.parse("0000"));
        final String tooMany = "000 ".repeat(Palettes.COLORS + 1);
        assertThrows(IllegalArgumentException.class, () -> Palettes.parse(tooMany));
        assertEquals(0xFFFFFF, Palettes.toRgb(0xFFF));
        assertEquals(0x99AABB, Palettes.toRgb(0x9AB));
    }

    /**
     * Test the index of a pixel of a converted picture.
     */
    @Test
    void testIndexOf()
    {
        assertEquals(0, PictureTable.indexOf(0xFFF0F0FF));
        assertEquals(31, PictureTable.indexOf(0xFF9F01AA));
        assertEquals(5, PictureTable.indexOf(0xFF050000));
    }
}
