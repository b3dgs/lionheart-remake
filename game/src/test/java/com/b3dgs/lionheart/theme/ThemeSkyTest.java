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
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.graphics.Argb;

/**
 * Test the list of colours of a sky.
 */
final class ThemeSkyTest
{
    /** Red of the stop before the black. */
    private static final int RED = 0xFF0000;

    /**
     * Read a sky.
     * 
     * @param stops Its stops.
     * @return The sky.
     */
    private static ThemeSky read(String stops)
    {
        return ThemeSky.read(new JsonReader().read("{\"stops\": [" + stops + "]}", "sky"));
    }

    /**
     * Test that the black of a last stop is replaced by the colour before it, and only there (owner).
     */
    @Test
    void testColorWithoutEnd()
    {
        final ThemeSky ended = read("{\"line\": 0, \"first\": \"000\"}, {\"line\": 10, \"first\": \"f00\"},"
                                    + " {\"line\": 20, \"first\": \"000\"}");
        assertEquals(0, ended.color(25, SkyColor.FIRST), "the list as it is");
        assertEquals(RED, ended.colorWithoutEnd(25, SkyColor.FIRST), "the colour before the black");
        assertEquals(RED, ended.colorWithoutEnd(15, SkyColor.MEAN));
        assertEquals(0, ended.colorWithoutEnd(5, SkyColor.FIRST), "a black that is not the last stop");

        final ThemeSky black = read("{\"line\": 0, \"first\": \"000\"}");
        assertEquals(0, black.colorWithoutEnd(5, SkyColor.FIRST), "a list of one black stop");
    }

    /**
     * Read a sky with members.
     * 
     * @param members Its members before its stops.
     * @param depth The bits per component of its entries filled.
     * @return The sky.
     */
    private static ThemeSky fill(String members, int depth)
    {
        return ThemeSky.read(new JsonReader().read("{" + members + "}", "sky"), depth);
    }

    /**
     * Test a sky filled in full colours: every entry between two stops is mixed from both, the first colour and the
     * last one go on outside.
     */
    @Test
    void testFill()
    {
        final String stops = "\"stops\": [{\"line\": 10, \"first\": \"000000\"}, {\"line\": 20, \"first\": \"0a1464\"}]";
        final ThemeSky sky = fill("\"fill\": true, " + stops, ThemeColor.FULL_DEPTH);

        assertEquals(0x000000, sky.color(0, SkyColor.FIRST));
        assertEquals(0x01020A, sky.color(11, SkyColor.FIRST));
        assertEquals(0x050A32, sky.color(15, SkyColor.FIRST));
        assertEquals(0x050A32, sky.color(15, SkyColor.MEAN));
        assertEquals(0x0A1464, sky.color(20, SkyColor.SECOND));
        assertEquals(0x0A1464, sky.color(200, SkyColor.FIRST));
        assertEquals(0, fill(stops, ThemeColor.FULL_DEPTH).color(15, SkyColor.FIRST), "a stop keeps its colour");
    }

    /**
     * Test a sky filled inside the limits of the Amiga: its two colours are of the 4,096, their mean is the one of what
     * the eye sees, and an entry, one line of the picture, has one change.
     */
    @Test
    void testFillAmiga()
    {
        final ThemeSky sky = fill("\"fill\": true, \"interlace\": true, \"stops\": [{\"line\": 0, \"first\": \"05c\"},"
                                  + " {\"line\": 100, \"first\": \"bef\", \"second\": \"fff\"}]",
                                  ThemeColor.AMIGA_DEPTH);
        for (int entry = 1; entry < 100; entry++)
        {
            final int first = sky.color(entry, SkyColor.FIRST);
            final int second = sky.color(entry, SkyColor.SECOND);
            assertEquals(first, ThemeColor.round(first, ThemeColor.AMIGA_DEPTH));
            assertEquals(second, ThemeColor.round(second, ThemeColor.AMIGA_DEPTH));
            assertEquals(Argb.mix(first, second, 0.5), sky.color(entry, SkyColor.MEAN));
        }
        for (int i = 1; i < sky.lines().length; i++)
        {
            assertTrue(sky.lines()[i] > sky.lines()[i - 1]);
        }
        assertEquals(0xBBEEFF, sky.color(100, SkyColor.FIRST));
        assertTrue(sky.interlace());
    }

    /**
     * Test the refusals: a filling that is no boolean, too many lines.
     */
    @Test
    void testFillRefusals()
    {
        assertThrows(DefinitionException.class,
                     () -> fill("\"fill\": 1, \"stops\": [{\"line\": 0, \"first\": \"000\"}]", ThemeColor.FULL_DEPTH));
        final String far = "\"stops\": [{\"line\": 0, \"first\": \"000\"}, {\"line\": 4097, \"first\": \"fff\"}]";
        assertThrows(DefinitionException.class, () -> fill("\"fill\": true, " + far, ThemeColor.FULL_DEPTH));
        assertEquals(2, fill(far, ThemeColor.FULL_DEPTH).lines().length);
    }
}
