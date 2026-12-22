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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.JsonReader;

/**
 * Test the tide of a water of a theme (docs/remake/underworld.md, "Tide").
 */
final class ThemeWaterTest
{
    /** The other members of a water. */
    private static final String REST = ", \"line\": 72, \"color\": \"000\", \"fade\": \"5612\","
                                       + " \"surface\": [\"486\", \"063\", \"053\"], \"wobble\": true,"
                                       + " \"cover\": false}";

    /**
     * Read a water.
     * 
     * @param members Its first members.
     * @return The water.
     */
    private static ThemeWater read(String members)
    {
        return ThemeWater.read(new JsonReader().read("{" + members + REST, "water"));
    }

    /**
     * Test a tide with a raise, one without, and a water without tide.
     */
    @Test
    void testTide()
    {
        final ThemeWater raised = read("\"tide\": {\"depth\": 24, \"speed\": 0.006, \"raise\": 128,"
                                       + " \"raiseSpeed\": 0.48}");
        assertEquals(new ThemeWater.Tide(24, 0.006, 128, 0.48), raised.tide());
        assertTrue(raised.tide().isMoving());
        assertEquals(0, raised.shift());
        assertEquals(ThemeWater.DEFAULT_MARGIN, raised.margin());

        final ThemeWater plain = read("\"tide\": {\"depth\": 160, \"speed\": 0.004}");
        assertEquals(new ThemeWater.Tide(160, 0.004, 0, 0.0), plain.tide());
        assertNotEquals(raised, plain);

        final ThemeWater wave = read("\"shift\": 3");
        assertEquals(ThemeWater.Tide.NONE, wave.tide());
        assertFalse(wave.tide().isMoving());
        assertEquals(new ThemeWater(72, 3, 0, 0, 0x5612, new int[]
        {
            0x448866, 0x006633, 0x005533
        }, 4, true, false, 64), wave);
    }

    /**
     * Test the refusals: no wave and no tide, both, a depth, a speed or a raise that has no meaning.
     * 
     * @param members The members.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "\"steps\": 4", "\"shift\": 3, \"tide\": {\"depth\": 160, \"speed\": 0.004}",
        "\"tide\": {\"depth\": 0, \"speed\": 0.004}", "\"tide\": {\"depth\": 160, \"speed\": 0}",
        "\"tide\": {\"depth\": 160}", "\"tide\": {\"depth\": 160, \"speed\": 0.004, \"raise\": -1, \"raiseSpeed\": 1}",
        "\"tide\": {\"depth\": 160, \"speed\": 0.004, \"raise\": 10}",
        "\"tide\": {\"depth\": 160, \"speed\": 0.004, \"raise\": 10, \"raiseSpeed\": -1}"
    })
    void testRefusals(String members)
    {
        assertThrows(DefinitionException.class, () -> read(members));
    }
}
