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
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.resources.memory.MemoryProvider;

/**
 * Test {@link DataFiles}.
 */
final class DataFilesTest
{
    /** A document of a format. */
    private static final String DOCUMENT = "{\"format\": \"lionheart.test\", \"version\": 1}";

    /**
     * Write a file in a memory provider.
     * 
     * @param provider The provider.
     * @param path The path of the file.
     * @param text The content.
     * @throws Exception If it cannot be written.
     */
    private static void write(MemoryProvider provider, String path, String text) throws Exception
    {
        try (var output = provider.openWrite(new ResourceKey(path)))
        {
            output.write(text.getBytes(StandardCharsets.UTF_8));
        }
    }

    /**
     * Test the constructor.
     * 
     * @throws ReflectiveOperationException If the constructor cannot be called.
     */
    @Test
    void testConstructorPrivate() throws ReflectiveOperationException
    {
        final Constructor<DataFiles> constructor = DataFiles.class.getDeclaredConstructor();
        constructor.setAccessible(true);

        final InvocationTargetException exception = assertThrows(InvocationTargetException.class,
                                                                 constructor::newInstance);
        assertInstanceOf(UnsupportedOperationException.class, exception.getCause());
    }

    /**
     * Test the key of an override: the mark before the extension.
     */
    @Test
    void testOverrideKey()
    {
        assertEquals(new ResourceKey("worlds/a/stage-override.json"),
                     DataFiles.getOverride(new ResourceKey("worlds/a/stage.json")));
        assertEquals(new ResourceKey("a.b/name-override"), DataFiles.getOverride(new ResourceKey("a.b/name")));
        assertEquals(new ResourceKey(".hidden-override"), DataFiles.getOverride(new ResourceKey(".hidden")));
    }

    /**
     * Test that the override is read instead of the converted file, and the file itself without override.
     * 
     * @throws Exception If a file cannot be written.
     */
    @Test
    void testReadOverride() throws Exception
    {
        final MemoryProvider provider = new MemoryProvider();
        write(provider, "a/file.json", "{\"value\": 1}");
        write(provider, "a/other.json", "{\"value\": 3}");
        write(provider, "a/file-override.json", "{\"value\": 2}");
        final Resources resources = new Resources(provider);

        assertEquals(2, DataFiles.read(resources, new ResourceKey("a/file.json")).asObject().get("value").asInt());
        assertEquals("a/file-override.json", DataFiles.read(resources, new ResourceKey("a/file.json")).getSource());
        assertEquals(3, DataFiles.read(resources, new ResourceKey("a/other.json")).asObject().get("value").asInt());
    }

    /**
     * Test the opening of a document: its format and version, an older version than the reader's accepted.
     */
    @Test
    void testOpen()
    {
        DataFiles.open(new JsonReader().read(DOCUMENT, "a.json"), "lionheart.test", 1);
        DataFiles.open(new JsonReader().read(DOCUMENT, "a.json"), "lionheart.test", 2);

        final JsonValue document = new JsonReader().read(DOCUMENT, "a.json");
        final JsonValue array = new JsonReader().read("[]", "a.json");
        assertThrows(DefinitionException.class, () -> DataFiles.open(document, "lionheart.other", 1));
        assertThrows(DefinitionException.class, () -> DataFiles.open(array, "lionheart.test", 1));
    }
}
