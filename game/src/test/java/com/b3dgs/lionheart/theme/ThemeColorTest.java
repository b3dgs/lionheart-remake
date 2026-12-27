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
package com.b3dgs.lionheart.theme;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/**
 * Test {@link ThemeColor}: the colours of the Amiga (docs/reference/formats/copper.md).
 */
final class ThemeColorTest
{
    /**
     * Test the reading of a colour of 3 and of 6 digits, and the refusals.
     */
    @Test
    void testParse()
    {
        assertEquals(0x1155AA, ThemeColor.parse("15a"));
        assertEquals(0x250013, ThemeColor.parse("250013"));
        assertThrows(IllegalArgumentException.class, () -> ThemeColor.parse("12"));
        assertThrows(IllegalArgumentException.class, () -> ThemeColor.parse("12g"));
    }

    /**
     * Test the half brightness of the Extra Half-Brite: each digit shifted by one bit, the 32 registers after the 32
     * colours.
     */
    @Test
    void testHalfBright()
    {
        assertEquals(0x775500, ThemeColor.halfBright(0xFFAA11));
        final int[] registers = ThemeColor.registers(new int[]
        {
            0x000000, 0xEEEEEE
        });

        assertEquals(ThemeColor.REGISTER_COUNT, registers.length);
        assertEquals(0xEEEEEE, registers[1]);
        assertEquals(0x777777, registers[ThemeColor.COLORS + 1]);
        assertEquals(0, registers[2]);
    }

    /**
     * Test the fades of the water of copper.md, "Water": {@code $7501} subtracts 5, 0 and 1, {@code $3A66} adds 10 to
     * red and subtracts 6 from green and blue, each digit kept between 0 and 15.
     */
    @Test
    void testFade()
    {
        assertEquals(0xAAFFEE, ThemeColor.fade(0xFFFFFF, 0x7501));
        assertEquals(0x000000, ThemeColor.fade(0x220000, 0x7501));
        assertEquals(0xFF2222, ThemeColor.fade(0x888888, 0x3A66));
        assertEquals(0xAA0000, ThemeColor.fade(0x000000, 0x3A66));
    }

    /**
     * Test the nearest colour of a depth: each component a multiple of 17 with 4 bits, the colour itself with 8.
     */
    @Test
    void testRound()
    {
        assertEquals(0x001122, ThemeColor.round(0x081123, ThemeColor.AMIGA_DEPTH));
        assertEquals(0x00FFEE, ThemeColor.round(0x07FAF0, ThemeColor.AMIGA_DEPTH));
        assertEquals(0x081123, ThemeColor.round(0x081123, ThemeColor.FULL_DEPTH));
    }
}
