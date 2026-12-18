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
package com.b3dgs.lionheart.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.function.Function;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.resources.ClassPathProvider;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;

/**
 * The examples of the data files, {@code game/src/test/resources/data/}, and the checks of a reader on them.
 */
public final class DataExamples
{
    /** Folder of the examples in the test resources. */
    public static final String FOLDER = "data/";

    /**
     * Get the resources of the tests, the examples among them.
     * 
     * @return The resources.
     */
    public static Resources resources()
    {
        return new Resources(new ClassPathProvider(DataExamples.class.getClassLoader(), ""));
    }

    /**
     * Get the key of an example.
     * 
     * @param name The name of the example, without its folder and extension.
     * @return The key.
     */
    public static ResourceKey key(String name)
    {
        return new ResourceKey(FOLDER + name + ".json");
    }

    /**
     * Read an example with a change of its text.
     * 
     * @param name The name of the example.
     * @param from The text to change, which must be in the example.
     * @param to The text that replaces it.
     * @return The root of the changed document, its source the key of the example.
     */
    public static JsonValue change(String name, String from, String to)
    {
        final String text = text(name);
        assertTrue(text.contains(from), from);
        return new JsonReader().read(text.replace(from, to), key(name).path());
    }

    /**
     * Check that a reader refuses a change of an example, with a message naming the file and the field.
     * 
     * @param reader The reader of the format.
     * @param name The name of the example.
     * @param from The text to change.
     * @param to The text that replaces it.
     * @param field The field named by the refusal.
     * @return The refusal.
     */
    public static DefinitionException assertRefused(Function<JsonValue, ?> reader,
                                                    String name,
                                                    String from,
                                                    String to,
                                                    String field)
    {
        final JsonValue root = change(name, from, to);
        final DefinitionException exception = assertThrows(DefinitionException.class, () -> reader.apply(root));
        assertEquals(key(name).path(), exception.getSource(), exception.getMessage());
        assertEquals(field, exception.getParameter(), exception.getMessage());
        assertTrue(exception.getMessage().contains(key(name).path()), exception.getMessage());
        assertTrue(exception.getMessage().contains(field), exception.getMessage());
        return exception;
    }

    /**
     * Check the refusals every reader makes: another format, a newer version, a missing field, an unknown field.
     * 
     * @param reader The reader of the format.
     * @param name The name of the example.
     * @param format The name of the format.
     * @param required A required field of the format, in the example.
     */
    public static void assertCommonRefusals(Function<JsonValue, ?> reader, String name, String format, String required)
    {
        assertRefused(reader, name, "\"" + format + "\"", "\"lionheart.other\"", "format");
        assertRefused(reader, name, "\"version\": 1", "\"version\": 2", "version");
        assertRefused(reader, name, "\"version\": 1,", "", "version");
        assertRefused(reader, name, "\"" + required + "\":", "\"" + required + "-other\":", required);
        assertRefused(reader, name, "\"version\": 1,", "\"version\": 1, \"unknown\": 0,", "unknown");
    }

    /**
     * Read the text of an example.
     * 
     * @param name The name of the example.
     * @return The text.
     */
    private static String text(String name)
    {
        try (InputStream input = DataExamples.class.getClassLoader().getResourceAsStream(key(name).path()))
        {
            assertNotNull(input, name);
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
        catch (final IOException exception)
        {
            throw new UncheckedIOException(exception);
        }
    }

    /**
     * Private constructor.
     */
    private DataExamples()
    {
        throw new UnsupportedOperationException();
    }
}
