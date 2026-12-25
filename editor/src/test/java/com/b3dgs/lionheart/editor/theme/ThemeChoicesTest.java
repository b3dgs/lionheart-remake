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
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.resources.ResourceKey;

/**
 * Test {@link ThemeChoices} and {@link Hour}.
 */
final class ThemeChoicesTest
{
    /**
     * Read choices.
     * 
     * @param text The text of the file.
     * @return The choices.
     */
    private static ThemeChoices read(String text)
    {
        return ThemeChoices.read(new JsonReader().read(text, "choices.json"));
    }

    /**
     * Test that the choices written are the ones read.
     */
    @Test
    void testRoundTrip()
    {
        final ThemeChoices choices = new ThemeChoices(Hour.DAWN, -0.25, 0.75, false, new ResourceKey("a/b.json"));

        assertEquals(choices, ThemeChoices.read(new JsonReader().read(choices.write(), "choices.json")));
        final ThemeChoices snow = new ThemeChoices(Hour.DAY, -0.8, 0.3, true, choices.base(), "snow");
        assertEquals(snow, ThemeChoices.read(new JsonReader().read(snow.write(), "choices.json")));
        assertEquals("none", choices.ambience());
    }

    /**
     * Test that the limits of the Amiga are on when the file does not name them.
     */
    @Test
    void testDefaultLimits()
    {
        final String text = """
            {"format": "lionheart.theme-choices", "version": 1, "hour": "day", "warmth": 0.0, "contrast": 0.5,
             "source": {"theme": "worlds/world-1/theme/1-1.json"}}
            """;

        assertEquals(ThemeChoices.DEFAULT, read(text));
        final String noon = text.replace("\"day\"", "\"noon\"");
        assertThrows(DefinitionException.class, () -> read(noon));
        final String strong = text.replace("0.5", "1.5");
        assertThrows(DefinitionException.class, () -> read(strong));
        final String rain = text.replace("0.5,", "0.5, \"ambience\": \"rain\",");
        assertThrows(DefinitionException.class, () -> read(rain));
    }

    /**
     * Test that the choices out of their range are refused.
     */
    @Test
    void testRange()
    {
        final ResourceKey base = ThemeChoices.DEFAULT.base();
        assertThrows(IllegalArgumentException.class, () -> new ThemeChoices(Hour.DAY, -1.1, 0.5, true, base));
        assertThrows(IllegalArgumentException.class, () -> new ThemeChoices(Hour.DAY, 0.0, -0.1, true, base));
        assertThrows(IllegalArgumentException.class, () -> new ThemeChoices(Hour.DAY, Double.NaN, 0.5, true, base));
        assertThrows(IllegalArgumentException.class, () -> Hour.of("noon"));
        assertEquals(Hour.DUSK, Hour.of("dusk"));
    }
}
