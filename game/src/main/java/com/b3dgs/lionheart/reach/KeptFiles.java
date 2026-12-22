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
package com.b3dgs.lionheart.reach;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.b3dgs.lionengine.resources.ResourceException;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.ResourceProvider;
import com.b3dgs.lionengine.resources.Resources;

/**
 * The files of a stage kept in memory once read: a search creates thousands of plays of the same files. Read only, by
 * several threads at once.
 */
final class KeptFiles implements ResourceProvider
{
    /** Most bytes of a file of a stage: a picture is the longest. */
    private static final int LIMIT = 1 << 26;

    /**
     * Get resources whose files are kept in memory once read.
     * 
     * @param resources The resources.
     * @return The same files, read once.
     */
    static Resources keep(Resources resources)
    {
        return new Resources(new KeptFiles(resources));
    }

    /** The resources read. */
    private final Resources resources;
    /** The files read. */
    private final Map<ResourceKey, byte[]> files = new ConcurrentHashMap<>();
    /** The files looked for, {@code true} if they exist. */
    private final Map<ResourceKey, Boolean> known = new ConcurrentHashMap<>();

    /**
     * Keep the files of resources.
     * 
     * @param resources The resources.
     */
    private KeptFiles(Resources resources)
    {
        super();

        this.resources = resources;
    }

    @Override
    public boolean has(ResourceKey key)
    {
        return known.computeIfAbsent(key, file -> Boolean.valueOf(resources.exists(file))).booleanValue();
    }

    @Override
    public InputStream open(ResourceKey key)
    {
        return new ByteArrayInputStream(files.computeIfAbsent(key, file -> resources.readBytes(file, LIMIT)));
    }

    @Override
    public boolean isWritable()
    {
        return false;
    }

    @Override
    public OutputStream openWrite(ResourceKey key)
    {
        throw new ResourceException(key, ResourceException.Reason.INACCESSIBLE, null);
    }

    @Override
    public List<ResourceKey> list(String folder)
    {
        return resources.list(folder);
    }
}
