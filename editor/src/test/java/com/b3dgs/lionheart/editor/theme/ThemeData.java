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

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.b3dgs.lionengine.resources.FileProvider;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;

/**
 * The themes of the tests: those of the data folder of the game, and a copy to write over.
 */
final class ThemeData
{
    /** The data folder of the game. */
    static final File FOLDER = new File("../game/src/main/resources");
    /** Its files. */
    static final Resources RESOURCES = new Resources(new FileProvider(FOLDER));
    /** The dusk. */
    static final ResourceKey DUSK = key("dusk");

    /** The folders of the themes copied. */
    private static final String[] THEMES =
    {
        "worlds/world-1/theme", "worlds/custom/theme", "worlds/custom/theme/choices"
    };

    /**
     * Get a theme file made by the generator.
     * 
     * @param name The name of the theme.
     * @return The key of its file.
     */
    static ResourceKey key(String name)
    {
        return new ResourceKey("worlds/custom/theme/" + name + ".json");
    }

    /**
     * Copy the themes of the world 1 and the ones made by the generator.
     * 
     * @param folder The data folder of the copy.
     * @throws IOException If a file cannot be copied.
     */
    static void copy(Path folder) throws IOException
    {
        for (final String theme : THEMES)
        {
            final Path target = Files.createDirectories(folder.resolve(theme));
            try (var files = Files.list(FOLDER.toPath().resolve(theme)))
            {
                for (final Path file : files.filter(Files::isRegularFile).toList())
                {
                    Files.copy(file, target.resolve(file.getFileName()));
                }
            }
        }
    }

    /**
     * No instance.
     */
    private ThemeData()
    {
        throw new UnsupportedOperationException();
    }
}
