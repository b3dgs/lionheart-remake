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
package com.b3dgs.lionheart.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.DataFolder;
import com.b3dgs.lionheart.strings.Strings;

/**
 * Test the data folder of the resources of {@link Game}.
 */
final class GameDataFolderTest
{
    /** The lines of the log. */
    private final List<String> lines = new ArrayList<>();
    /** The log. */
    private final Log log = new Log((level, message, error) -> lines.add(message.toString()));

    /**
     * Forget the folder.
     */
    @AfterEach
    void forget()
    {
        Game.useDataFolder(null, log);
    }

    /**
     * Read a file of the resources.
     * 
     * @param resources The resources.
     * @param key The key.
     * @return The content.
     */
    private static String read(Resources resources, ResourceKey key)
    {
        return new String(resources.readBytes(key, 1 << 20), StandardCharsets.UTF_8);
    }

    /**
     * Test that the files of the folder replace those of the package in all resources, and add to them.
     * 
     * @param temporary The temporary folder.
     * @throws IOException If a file cannot be written.
     */
    @Test
    void testFolderUsed(@TempDir Path temporary) throws IOException
    {
        final ResourceKey strings = Strings.key(Strings.REFERENCE);
        final String packaged = read(Game.createResources(), strings);
        final Path folder = temporary.resolve(DataFolder.NAME);
        final Path replaced = folder.resolve(strings.path());
        Files.createDirectories(replaced.getParent());
        Files.writeString(replaced, "replaced");
        Files.writeString(folder.resolve("new.txt"), "new");

        Game.useDataFolder(folder.toFile(), log);

        assertEquals("replaced", read(Game.createResources(), strings));
        assertEquals("new", read(Game.createResources(), new ResourceKey("new.txt")));
        assertEquals("replaced", read(Game.createResources(new MemoryProvider()), strings));
        assertEquals(1, lines.size());
        assertTrue(lines.get(0).contains(DataFolder.NAME), lines.get(0));

        Game.useDataFolder(temporary.resolve("absent").toFile(), log);

        assertEquals(packaged, read(Game.createResources(), strings));
        assertEquals(1, lines.size());
    }
}
