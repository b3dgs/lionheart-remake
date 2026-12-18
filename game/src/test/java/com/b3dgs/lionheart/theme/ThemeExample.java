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

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

import com.b3dgs.lionengine.JsonReader;

/**
 * The theme of the tests of the view, {@code view/theme.json}: every part, not a stage of the game.
 */
public final class ThemeExample
{
    /** Path of the example in the test resources. */
    public static final String PATH = "view/theme.json";

    /**
     * Read the example.
     * 
     * @return The parts.
     */
    public static ThemeParts load()
    {
        return change("", "");
    }

    /**
     * Read the example with a change of its text.
     * 
     * @param from The text replaced, found in the example.
     * @param to The new text.
     * @return The parts.
     * @throws com.b3dgs.lionengine.DefinitionException If the changed example is refused.
     */
    public static ThemeParts change(String from, String to)
    {
        final String text = text();
        assertTrue(text.contains(from), from);
        return ThemeParts.of(ThemeFile.read(new JsonReader().read(text.replace(from, to), PATH)));
    }

    /**
     * Read the text of the example.
     * 
     * @return The text.
     */
    private static String text()
    {
        try (InputStream input = ThemeExample.class.getClassLoader().getResourceAsStream(PATH))
        {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
        catch (final IOException exception)
        {
            throw new UncheckedIOException(exception);
        }
    }

    /**
     * No instance.
     */
    private ThemeExample()
    {
        throw new UnsupportedOperationException();
    }
}
