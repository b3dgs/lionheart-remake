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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.JsonReader;

/**
 * Test the ambience of a theme (docs/remake/themes.md, "Ambience").
 */
final class ThemeAmbienceTest
{
    /** Name of the document read. */
    private static final String NAME = "ambience.json";

    /**
     * Read an ambience.
     * 
     * @param members Its members.
     * @return The ambience.
     */
    private static ThemeAmbience read(String members)
    {
        return ThemeAmbience.read(new JsonReader().read("{" + members + "}", NAME));
    }

    /**
     * Test each kind read by its name, and the wind that is 0 when it is not given.
     * 
     * @param kind The kind.
     */
    @ParameterizedTest
    @EnumSource(ThemeAmbience.Kind.class)
    void testKinds(ThemeAmbience.Kind kind)
    {
        final String members = "\"kind\": \"" + kind.getName() + "\", \"density\": 0.3, \"color\": \"fa4\"";

        assertEquals(new ThemeAmbience(kind, 0.3, 0xFFAA44, 0.0), read(members));
        assertEquals(new ThemeAmbience(kind, 0.3, 0xFFAA44, -1.5), read(members + ", \"wind\": -1.5"));
    }

    /**
     * Test the ambience as a part of a theme, none by default.
     */
    @Test
    void testPart()
    {
        final ThemeParts parts = ThemeExample.change("\"tints\": {",
                                                     "\"ambience\": {\"kind\": \"snow\", \"density\": 1,"
                                                                     + " \"color\": \"fff\"}, \"tints\": {");

        assertEquals(new ThemeAmbience(ThemeAmbience.Kind.SNOW, 1.0, 0xFFFFFF, 0.0), parts.ambience());
        assertNull(ThemeExample.load().ambience());
    }

    /**
     * Test the refusals: a kind unknown, a number out of its bounds or of another kind, a member missing or unknown.
     * 
     * @param members The members.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "\"kind\": \"rain\", \"density\": 0.3, \"color\": \"fff\"", "\"kind\": 1, \"density\": 0.3, \"color\": \"fff\"",
        "\"density\": 0.3, \"color\": \"fff\"", "\"kind\": \"snow\", \"color\": \"fff\"",
        "\"kind\": \"snow\", \"density\": 0, \"color\": \"fff\"",
        "\"kind\": \"snow\", \"density\": 1.1, \"color\": \"fff\"",
        "\"kind\": \"snow\", \"density\": \"0.3\", \"color\": \"fff\"", "\"kind\": \"snow\", \"density\": 0.3",
        "\"kind\": \"snow\", \"density\": 0.3, \"color\": \"white\"",
        "\"kind\": \"snow\", \"density\": 0.3, \"color\": \"fff\", \"wind\": 10.5",
        "\"kind\": \"snow\", \"density\": 0.3, \"color\": \"fff\", \"winds\": 1"
    })
    void testRefusals(String members)
    {
        final String message = assertThrows(DefinitionException.class, () -> read(members)).getMessage();
        assertTrue(message.contains(NAME), message);
    }
}
