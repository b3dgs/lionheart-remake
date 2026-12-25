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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Test {@link ThemeColors}.
 */
final class ThemeColorsTest
{
    /**
     * Test the colours read: three digits of the Amiga, six, with or without {@code #}.
     */
    @Test
    void testParse()
    {
        assertEquals(0x112233, ThemeColors.parse("123"));
        assertEquals(0x102030, ThemeColors.parse("#102030"));
        assertEquals(0xA0B0C0, ThemeColors.parse("a0b0c0"));
    }

    /**
     * Test the colours written, three digits for a colour of the Amiga only.
     */
    @Test
    void testFormat()
    {
        assertEquals("123", ThemeColors.format(0x112233));
        assertEquals("112234", ThemeColors.format(0x112234));
        assertEquals("000", ThemeColors.format(0));
        assertEquals("112233", ThemeColors.formatLong(0x112233));
    }

    /**
     * Test which colours have 4 bits per component.
     */
    @Test
    void testAmiga()
    {
        assertTrue(ThemeColors.isAmiga(0xFF0011));
        assertFalse(ThemeColors.isAmiga(0xFF0012));
        assertFalse(ThemeColors.isAmiga(0xFE0011));
    }
}
