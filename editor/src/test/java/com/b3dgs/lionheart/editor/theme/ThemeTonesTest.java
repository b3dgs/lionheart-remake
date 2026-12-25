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
package com.b3dgs.lionheart.editor.theme;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

/**
 * Test {@link ThemeTones}.
 */
final class ThemeTonesTest
{
    /** A source colour. */
    private static final int SOURCE = 0x123456;

    /**
     * Create the colours of a black light, a white shade, a black top and a white horizon.
     * 
     * @param warmth The warmth.
     * @param limits {@code true} for the limits of the Amiga.
     * @return The colours.
     */
    private static ThemeTones create(double warmth, boolean limits)
    {
        return new ThemeTones(Map.of(Integer.valueOf(SOURCE), new int[]
        {
            0x000000, 0xFFFFFF
        }), 0x000000, 0xFFFFFF, new ThemeChoices(Hour.DAY, warmth, 0.5, limits, ThemeChoices.DEFAULT.base()));
    }

    /**
     * Test a colour between the light and the shade, of 4 bits per component inside the limits only.
     */
    @Test
    void testColor()
    {
        assertEquals(0x000000, create(0.0, true).color(SOURCE, 0.0));
        assertEquals(0xFFFFFF, create(0.0, true).color(SOURCE, 1.0));
        assertEquals(0x444444, create(0.0, true).color(SOURCE, 0.25));
        assertEquals(0x404040, create(0.0, false).color(SOURCE, 0.25));
    }

    /**
     * Test that the warmth moves the colours to the warm or to the cold colour, by a share of it.
     */
    @Test
    void testWarmth()
    {
        final int black = 0;
        for (int i = 0; i < ThemeColors.COMPONENTS; i++)
        {
            assertEquals(ThemeColors.getComponent(ThemeTones.WARM, i) * ThemeTones.MOST_TINT,
                         ThemeColors.getComponent(create(1.0, false).color(SOURCE, black), i),
                         1.0);
            assertEquals(ThemeColors.getComponent(ThemeTones.COLD, i) * ThemeTones.MOST_TINT / 2.0,
                         ThemeColors.getComponent(create(-0.5, false).color(SOURCE, black), i),
                         1.0);
        }
    }

    /**
     * Test the sky: inside the limits, the two nearest colours of the Amiga give the half steps.
     */
    @Test
    void testSky()
    {
        assertArrayEquals(new int[]
        {
            0x111111, 0x222222
        }, create(0.0, true).sky(0.1));
        assertArrayEquals(new int[]
        {
            0x222222, 0x222222
        }, create(0.0, true).sky(0.135));
        assertArrayEquals(new int[]
        {
            0x1A1A1A, 0x1A1A1A
        }, create(0.0, false).sky(0.1));
    }

    /**
     * Test the nearest colour that is not taken: its blue one step down, up under the least one.
     */
    @Test
    void testFree()
    {
        final Set<Integer> taken = new HashSet<>();
        assertEquals(0x334411, create(0.0, true).free(0x334411, taken));
        taken.add(Integer.valueOf(0x334411));
        assertEquals(0x334400, create(0.0, true).free(0x334411, taken));
        taken.add(Integer.valueOf(0x334400));
        assertEquals(0x334422, create(0.0, true).free(0x334411, taken));
        assertEquals(0x334410, create(0.0, false).free(0x334411, taken));
    }
}
