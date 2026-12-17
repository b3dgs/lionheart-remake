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
package com.b3dgs.lionheart.convert;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.b3dgs.lionengine.resources.ResourceKey;

/**
 * Test {@link Output}.
 */
final class OutputTest
{
    /** A content. */
    private static final byte[] BYTES = "content".getBytes(StandardCharsets.UTF_8);

    /**
     * Test that the files are written whole with their folders, and listed sorted.
     * 
     * @param folder The folder of the output.
     * @throws IOException If a file cannot be written.
     */
    @Test
    void testWrite(@TempDir Path folder) throws IOException
    {
        final Output output = new Output(folder);

        output.write("worlds/swamp/sprites/frog.png", BYTES);
        output.write("hero/hero.json", BYTES);

        assertArrayEquals(BYTES, Files.readAllBytes(folder.resolve("worlds/swamp/sprites/frog.png")));
        assertEquals(List.of(new ResourceKey("hero/hero.json"), new ResourceKey("worlds/swamp/sprites/frog.png")),
                     output.getFiles());
    }

    /**
     * Test the refusals: a path out of the folder, absolute, with capitals, an override, a list of the gallery, a file
     * written twice.
     * 
     * @param folder The folder of the output.
     * @throws IOException If a file cannot be written.
     */
    @Test
    void testRefusals(@TempDir Path folder) throws IOException
    {
        final Output output = new Output(folder);
        output.write("a/b.json", BYTES);

        for (final String path : new String[]
        {
            "../a.json", "/a.json", "a//b.json", "A.json", "a/b-override.json", "gallery/level.json", "a/b.json", ""
        })
        {
            assertThrows(IllegalArgumentException.class, () -> output.write(path, BYTES), path);
        }
    }
}
