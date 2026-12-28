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
package com.b3dgs.lionheart.desktop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.b3dgs.lionengine.Log;

/**
 * Test the data folder found by {@link DesktopFolders} from the location of the code.
 */
final class DesktopDataFolderTest
{
    /**
     * Create a file and its folders.
     * 
     * @param path The file.
     * @return The location of the file.
     * @throws IOException If it cannot be created.
     */
    private static URL create(Path path) throws IOException
    {
        Files.createDirectories(path.getParent());
        return Files.createFile(path).toUri().toURL();
    }

    /**
     * Test the folder of a started JAR, with a space in its path.
     * 
     * @param temporary The temporary folder.
     * @throws IOException If a file cannot be created.
     */
    @Test
    void testJar(@TempDir Path temporary) throws IOException
    {
        final URL jar = create(temporary.resolve("my games/game.jar"));

        assertEquals(new File(temporary.toFile(), "my games/data"), DesktopFolders.getData(jar, new Log()));
    }

    /**
     * Test the folder of a JAR in a folder app which is not one of a packaged application.
     * 
     * @param temporary The temporary folder.
     * @throws IOException If a file cannot be created.
     */
    @Test
    void testFolderNamedApp(@TempDir Path temporary) throws IOException
    {
        final URL jar = create(temporary.resolve("app/game.jar"));

        assertEquals(temporary.resolve("app/data").toFile(), DesktopFolders.getData(jar, new Log()));
    }

    /**
     * Test the packaged application of Windows: beside the launcher, at its root.
     * 
     * @param temporary The temporary folder.
     * @throws IOException If a file cannot be created.
     */
    @Test
    void testPackagedWindows(@TempDir Path temporary) throws IOException
    {
        create(temporary.resolve("Game/app/Game.cfg"));
        final URL jar = create(temporary.resolve("Game/app/game.jar"));

        assertEquals(temporary.resolve("Game/data").toFile(), DesktopFolders.getData(jar, new Log()));
    }

    /**
     * Test the packaged application of Linux: at its root, beside bin and lib.
     * 
     * @param temporary The temporary folder.
     * @throws IOException If a file cannot be created.
     */
    @Test
    void testPackagedLinux(@TempDir Path temporary) throws IOException
    {
        create(temporary.resolve("Game/bin/Game"));
        create(temporary.resolve("Game/lib/app/Game.cfg"));
        final URL jar = create(temporary.resolve("Game/lib/app/game.jar"));

        assertEquals(temporary.resolve("Game/data").toFile(), DesktopFolders.getData(jar, new Log()));
    }

    /**
     * Test that a class folder, an unknown location and another kind of location give no folder.
     * 
     * @param temporary The temporary folder.
     * @throws IOException If a location cannot be made.
     */
    @Test
    void testNone(@TempDir Path temporary) throws IOException
    {
        assertNull(DesktopFolders.getData(null, new Log()));
        assertNull(DesktopFolders.getData(temporary.toUri().toURL(), new Log()));
        assertNull(DesktopFolders.getData(URI.create("http://localhost/game.jar").toURL(), new Log()));
        assertNull(DesktopFolders.getData(Desktop.class.getProtectionDomain().getCodeSource().getLocation(), new Log()));
    }
}
