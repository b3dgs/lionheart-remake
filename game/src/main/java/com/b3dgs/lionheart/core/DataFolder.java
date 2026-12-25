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

import java.io.File;
import java.io.InputStream;

import com.b3dgs.lionengine.resources.FileProvider;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.ResourceProvider;

/**
 * The files the player puts beside the application (requirement G7), in a folder named {@value #NAME}: placed before
 * the resources of the package, a file there replaces the packaged file of the same path and a new file adds to them.
 * Read only. The engine {@link FileProvider} reads them: names compared with their case, as in the package, and no key
 * leaves the folder, through a link neither.
 * 
 * <p>
 * The folder also answers for its files under the key of {@link #own(ResourceKey)}, which no other provider has: a
 * reader that prefers an override tells so a file of the player from a packaged one ({@link DataFiles#resolve}).
 */
public final class DataFolder implements ResourceProvider
{
    /** Name of the folder. */
    public static final String NAME = "data";
    /** Folder of the keys that only the data folder has. */
    private static final String OWN = "@data/";

    /**
     * Open a data folder.
     * 
     * @param folder The folder, {@code null} for none.
     * @return Its files, {@code null} if there is no folder there.
     */
    public static DataFolder of(File folder)
    {
        if (folder == null || !folder.isDirectory())
        {
            return null;
        }
        return new DataFolder(new FileProvider(folder), null);
    }

    /**
     * Get the key that the data folder alone has for a file.
     * 
     * @param key The key of the file.
     * @return The key, found only if the data folder has the file.
     */
    public static ResourceKey own(ResourceKey key)
    {
        return new ResourceKey(OWN + key.path());
    }

    /** The files of the folder. */
    private final FileProvider files;
    /** The files read before the folder, {@code null} for none. */
    private final ResourceProvider first;

    /**
     * Create the provider.
     * 
     * @param files The files of the folder.
     * @param first The files read before the folder, {@code null} for none.
     */
    private DataFolder(FileProvider files, ResourceProvider first)
    {
        super();

        this.files = files;
        this.first = first;
    }

    /**
     * Get the folder.
     * 
     * @return The folder, in its canonical form.
     */
    public File getFolder()
    {
        return files.getRoot();
    }

    /**
     * Get the folder placed after files that must win over it, such as those of a level made before its play: the
     * override of a file they have is not read from the folder, else it would be read instead of theirs.
     * 
     * @param before The files read first. They must have their own files only, not those of the game.
     * @return The files of the folder.
     */
    public DataFolder behind(ResourceProvider before)
    {
        return new DataFolder(files, before);
    }

    @Override
    public boolean has(ResourceKey key)
    {
        final ResourceKey file = toFile(key);
        if (first != null)
        {
            final ResourceKey replaced = DataFiles.getReplaced(file);
            if (replaced != null && first.has(replaced))
            {
                return false;
            }
        }
        return files.has(file);
    }

    @Override
    public InputStream open(ResourceKey key)
    {
        return files.open(toFile(key));
    }

    /**
     * Get the key of a file in the folder.
     * 
     * @param key A key, of the game or of {@link #own(ResourceKey)}.
     * @return The key of the file.
     */
    private static ResourceKey toFile(ResourceKey key)
    {
        final String path = key.path();
        return path.startsWith(OWN) ? new ResourceKey(path.substring(OWN.length())) : key;
    }
}
