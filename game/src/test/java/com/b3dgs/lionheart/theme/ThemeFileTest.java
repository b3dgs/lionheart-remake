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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionheart.core.DataExamples;

/**
 * Test {@link ThemeFile} on its example, {@code data/theme.json}.
 */
final class ThemeFileTest
{
    /** Name of the example. */
    private static final String EXAMPLE = "theme";
    /** Water of the example. */
    private static final String WATER = "\"water\": {\"line\": -128, \"shift\": 1, \"climb\": 0, \"color\": \"014\","
                                        + " \"fade\": \"7501\", \"surface\": [\"164\", \"043\", \"021\"]}";

    /**
     * Test the reading of the example: the parts it has kept as written, the others absent.
     */
    @Test
    void testExample()
    {
        final ThemeFile theme = ThemeFile.load(DataExamples.resources(), DataExamples.key(EXAMPLE));

        assertEquals(JsonValue.Kind.OBJECT, theme.sky().getKind());
        assertNotNull(theme.water());
        assertNull(theme.gradation());
        assertNull(theme.tints());
        assertNull(theme.layers());
        assertNull(theme.ground());
        assertNull(theme.light());
        assertNull(theme.ambience());
        assertEquals(17, theme.flash());
    }

    /**
     * Test that every part of requirement T1 is read.
     */
    @Test
    void testParts()
    {
        final ThemeFile theme = ThemeFile.read(DataExamples.change(EXAMPLE,
                                                                   WATER,
                                                                   "\"gradation\": 1, \"tints\": 2, \"layers\": 3,"
                                                                                    + " \"ground\": 4, \"water\": 5,"
                                                                                    + " \"light\": 6, \"ambience\": 7"));

        assertEquals(17, theme.flash());
        assertEquals(1, theme.gradation().asInt());
        assertEquals(2, theme.tints().asInt());
        assertEquals(3, theme.layers().asInt());
        assertEquals(4, theme.ground().asInt());
        assertEquals(5, theme.water().asInt());
        assertEquals(6, theme.light().asInt());
        assertEquals(7, theme.ambience().asInt());
    }

    /**
     * Test the register of the hit flash: 1 when the theme names none, 0 to 63.
     */
    @Test
    void testFlash()
    {
        final String named = ",\n  \"flash\": 17";
        assertEquals(1, ThemeFile.read(DataExamples.change(EXAMPLE, named, "")).flash());
        DataExamples.assertRefused(ThemeFile::read, EXAMPLE, named, ", \"flash\": 64", "flash");
    }

    /**
     * Test the refusals: another format, a newer version, a missing sky, an unknown field.
     */
    @Test
    void testRefusals()
    {
        DataExamples.assertCommonRefusals(ThemeFile::read, EXAMPLE, ThemeFile.FORMAT, "sky");
    }

    /**
     * Test the depth of the colours computed: 8 bits when the theme names none, 4 or 8, no other.
     */
    @Test
    void testColorDepth()
    {
        final String flash = ",\n  \"flash\": 17";
        assertEquals(8, ThemeFile.read(DataExamples.change(EXAMPLE, flash, "")).colorDepth());
        assertEquals(4, ThemeFile.read(DataExamples.change(EXAMPLE, flash, ", \"colorDepth\": 4")).colorDepth());
        final JsonValue six = DataExamples.change(EXAMPLE, flash, ", \"colorDepth\": 6");
        final String message = assertThrows(DefinitionException.class, () -> ThemeFile.read(six)).getMessage();
        assertTrue(message.contains("$.colorDepth"), message);
        DataExamples.assertRefused(ThemeFile::read, EXAMPLE, flash, ", \"colorDepth\": 12", "colorDepth");
    }
}
