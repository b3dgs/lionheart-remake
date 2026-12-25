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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionengine.resources.ResourceException;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;

/**
 * Test {@link DataFolder}, and the override rule of {@link DataFiles} with it.
 */
final class DataFolderTest
{
    /** The converted file. */
    private static final ResourceKey FILE = new ResourceKey("worlds/a/stage.json");
    /** Its override. */
    private static final ResourceKey OVERRIDE = DataFiles.getOverride(FILE);

    /** The temporary folder. */
    @TempDir
    private Path temporary;
    /** The data folder. */
    private Path folder;
    /** The packaged files. */
    private final MemoryProvider packaged = new MemoryProvider();

    /**
     * Create the folders.
     * 
     * @throws IOException If a file cannot be written.
     */
    @BeforeEach
    void prepare() throws IOException
    {
        folder = Files.createDirectory(temporary.resolve(DataFolder.NAME));
        write(packaged, FILE, "packaged");
    }

    /**
     * Write a file in a provider.
     * 
     * @param provider The provider.
     * @param key The key.
     * @param text The content.
     * @throws IOException If it cannot be written.
     */
    private static void write(MemoryProvider provider, ResourceKey key, String text) throws IOException
    {
        try (OutputStream output = provider.openWrite(key))
        {
            output.write(text.getBytes(StandardCharsets.UTF_8));
        }
    }

    /**
     * Write a file of the data folder.
     * 
     * @param path The path in the folder.
     * @param text The content.
     * @throws IOException If it cannot be written.
     */
    private void put(String path, String text) throws IOException
    {
        final Path file = folder.resolve(path);
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
    }

    /**
     * Create the resources, the data folder before the package.
     * 
     * @return The resources.
     */
    private Resources resources()
    {
        return new Resources(DataFolder.of(folder.toFile()), packaged);
    }

    /**
     * Read what the game reads for the file.
     * 
     * @param resources The resources.
     * @return The content.
     */
    private static String read(Resources resources)
    {
        return new String(resources.readBytes(DataFiles.resolve(resources, FILE), 100), StandardCharsets.UTF_8);
    }

    /**
     * Test a missing folder, no folder and a file in its place: none.
     * 
     * @throws IOException If a file cannot be written.
     */
    @Test
    void testMissing() throws IOException
    {
        assertNull(DataFolder.of(null));
        assertNull(DataFolder.of(temporary.resolve("absent").toFile()));
        assertNull(DataFolder.of(Files.createFile(temporary.resolve("file")).toFile()));
        assertEquals("packaged", read(resources()));
    }

    /**
     * Test a file replaced and a new one.
     * 
     * @throws IOException If a file cannot be written.
     */
    @Test
    void testReplacedAndNew() throws IOException
    {
        put("worlds/a/stage.json", "player");
        put("worlds/b/stage.json", "new");

        final Resources resources = resources();
        assertEquals("player", read(resources));
        assertTrue(resources.exists(new ResourceKey("worlds/b/stage.json")));
        assertFalse(resources.exists(new ResourceKey("worlds/b")));
        assertFalse(resources.exists(new ResourceKey("worlds/A/stage.json")));
    }

    /**
     * Test the override rule: the override of the folder, else its file, else the packaged override.
     * 
     * @throws IOException If a file cannot be written.
     */
    @Test
    void testOverride() throws IOException
    {
        write(packaged, OVERRIDE, "packaged override");
        assertEquals("packaged override", read(resources()));

        put("worlds/a/stage.json", "player");
        assertEquals("player", read(resources()));

        put("worlds/a/stage-override.json", "player override");
        assertEquals("player override", read(resources()));

        Files.delete(folder.resolve("worlds/a/stage.json"));
        assertEquals("player override", read(resources()));
    }

    /**
     * Test that files read first win over the folder, its override too.
     * 
     * @throws IOException If a file cannot be written.
     */
    @Test
    void testBehind() throws IOException
    {
        put("worlds/a/stage.json", "player");
        put("worlds/a/stage-override.json", "player override");
        put("worlds/a/other-override.json", "other");
        final MemoryProvider made = new MemoryProvider();
        write(made, FILE, "made");

        final Resources resources = new Resources(made, DataFolder.of(folder.toFile()).behind(made), packaged);
        assertEquals("made", read(resources));
        assertTrue(resources.exists(new ResourceKey("worlds/a/other-override.json")));
    }

    /**
     * Test that a link does not leave the folder.
     * 
     * @throws IOException If a file cannot be written.
     */
    @Test
    void testLinkOutside() throws IOException
    {
        final Path outside = Files.writeString(temporary.resolve("secret"), "secret");
        Files.createSymbolicLink(folder.resolve("link"), outside);

        final Resources resources = resources();
        final ResourceKey link = new ResourceKey("link");
        assertThrows(ResourceException.class, () -> resources.readBytes(link, 100));
        assertThrows(IllegalArgumentException.class, () -> new ResourceKey("../secret"));
    }

    /**
     * Test that a broken file of the folder is refused by its name, as a packaged one.
     * 
     * @throws IOException If a file cannot be written.
     */
    @Test
    void testBrokenNamed() throws IOException
    {
        put("worlds/a/stage.json", "{");
        final Resources resources = resources();

        final DefinitionException exception = assertThrows(DefinitionException.class,
                                                           () -> DataFiles.read(resources, FILE));
        assertTrue(exception.getMessage().contains(FILE.path()), exception.getMessage());
    }

    /**
     * Test the key of the file an override replaces.
     */
    @Test
    void testReplacedKey()
    {
        assertEquals(FILE, DataFiles.getReplaced(OVERRIDE));
        assertEquals(new ResourceKey("a/name"), DataFiles.getReplaced(new ResourceKey("a/name-override")));
        assertNull(DataFiles.getReplaced(FILE));
        assertNull(DataFiles.getReplaced(new ResourceKey("a/-override.json")));
    }
}
