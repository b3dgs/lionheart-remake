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
package com.b3dgs.lionheart.web;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import com.b3dgs.lionengine.resources.ResourceException;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.ResourceProvider;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.scene.GameFiles;

/**
 * The files of the game beside the page: those of the archive {@value #ARCHIVE}, read whole at the start, one request
 * instead of more than a thousand, and the others, the songs, asked for when they are opened.
 */
final class PagePackage implements ResourceProvider, GameFiles
{
    /** Name of the archive. */
    static final String ARCHIVE = "game.zip";

    /**
     * Read the archive, which the calling thread waits for.
     * 
     * @param page The files beside the page.
     * @return The files of the game.
     * @throws IOException If the archive is damaged.
     * @throws ResourceException If the server does not give the archive.
     */
    static PagePackage open(ResourceProvider page) throws IOException
    {
        final Map<ResourceKey, byte[]> files = new HashMap<>();
        try (ZipInputStream archive = new ZipInputStream(page.open(new ResourceKey(ARCHIVE))))
        {
            for (ZipEntry entry = archive.getNextEntry(); entry != null; entry = archive.getNextEntry())
            {
                if (!entry.isDirectory())
                {
                    files.put(new ResourceKey(entry.getName()), archive.readAllBytes());
                }
            }
        }
        return new PagePackage(page, files);
    }

    /** The files beside the page. */
    private final ResourceProvider page;
    /** The files of the archive. */
    private final Map<ResourceKey, byte[]> files;

    /**
     * Create the package.
     * 
     * @param page The files beside the page.
     * @param files The files of the archive.
     */
    private PagePackage(ResourceProvider page, Map<ResourceKey, byte[]> files)
    {
        super();

        this.page = page;
        this.files = files;
    }

    @Override
    public Resources createResources()
    {
        return new Resources(this);
    }

    @Override
    public Resources createResources(ResourceProvider first)
    {
        return new Resources(first, this);
    }

    @Override
    public boolean has(ResourceKey key)
    {
        return files.containsKey(key) || page.has(key);
    }

    @Override
    public InputStream open(ResourceKey key)
    {
        final byte[] file = files.get(key);
        return file == null ? page.open(key) : new ByteArrayInputStream(file);
    }
}
