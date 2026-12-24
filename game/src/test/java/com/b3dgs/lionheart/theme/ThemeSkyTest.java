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

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonReader;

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
}
