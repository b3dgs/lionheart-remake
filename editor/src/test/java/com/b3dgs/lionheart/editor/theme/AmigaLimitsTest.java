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

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonReader;

/**
 * Test {@link AmigaLimits}.
 */
final class AmigaLimitsTest
{
    /**
     * Check a theme.
     * 
     * @param text The theme.
     * @return What is in excess.
     */
    private static List<AmigaLimits.Excess> check(String text)
    {
        return AmigaLimits.check(new JsonReader().read(text, "theme.json").asObject());
    }

    /**
     * Test a theme inside the limits: the mean of two colours is not one of them, a list of the background and one of
     * the foreground may change on the same line.
     */
    @Test
    void testInside()
    {
        assertEquals(List.of(), check("""
            {"sky": {"stops": [{"line": 0, "first": "030", "second": "003311", "mean": "003309"}]},
             "gradation": {"background": {"9": [{"line": 4, "color": "123"}], "10": [{"line": 5, "color": "123"}]},
                           "foreground": {"1": [{"line": 4, "color": "456"}]}},
             "layers": {"list": [{"colors": ["fff", "aabbcc"]}]}}
            """));
    }

    /**
     * Test the colours out of the 4,096, with their place, their line and the colour.
     */
    @Test
    void testColors()
    {
        final List<AmigaLimits.Excess> found = check("""
            {"sky": {"stops": [{"line": 7, "first": "112234", "second": "123"}]},
             "gradation": {"background": {"9": [{"line": 4, "color": "123"}, {"line": 12, "color": "123457"}]}},
             "ground": {"colors": ["fff", "aabbcd"]}}
            """);

        assertEquals(3, found.size(), found.toString());
        assertEquals("sky.stops[0].first, line 7, colour 112234: not one of the 4,096 colours of the Amiga",
                     found.get(0).getMessage());
        assertEquals("gradation.background.9[1].color", found.get(1).place());
        assertEquals(12, found.get(1).line());
        assertEquals("123457", found.get(1).color());
        assertEquals("ground.colors[1], colour aabbcd: not one of the 4,096 colours of the Amiga",
                     found.get(2).getMessage());
    }

    /**
     * Test two colours changed on one line of a list.
     */
    @Test
    void testLines()
    {
        final List<AmigaLimits.Excess> found = check("""
            {"gradation": {"foreground": {"1": [{"line": 4, "color": "123"}, {"line": 8, "color": "123"}],
                                          "2": [{"line": 5, "color": "123"}, {"line": 8, "color": "456"}]}}}
            """);

        assertEquals(1, found.size(), found.toString());
        assertEquals("gradation.foreground.2, line 8, colour 456: a second change on its line, after the colour 1",
                     found.get(0).getMessage());
    }

    /**
     * Test the colours that the game computes, the lines of a filled sky and the tints by group: inside the limits with
     * the depth of the Amiga alone.
     */
    @Test
    void testComputed()
    {
        final String filled = "{\"sky\": {\"fill\": true, \"stops\": []}";
        final String tinted = "{\"tints\": {\"groups\": {\"enemies\": {\"color\": \"138\"}}}";
        final String depth = ", \"colorDepth\": 4}";

        assertEquals(1, check(filled + "}").size());
        assertEquals(1, check(tinted + "}").size());
        assertEquals(1, check(tinted + ", \"colorDepth\": 8}").size());
        assertEquals(List.of(), check(filled + depth));
        assertEquals(List.of(), check(tinted + depth));
        assertEquals(List.of(), check("{\"sky\": {\"fill\": false, \"stops\": []}}"));
    }
}
