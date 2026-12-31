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

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelWriter;
import com.b3dgs.lionengine.resources.ResourceException;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.ResourceProvider;
import com.b3dgs.lionengine.resources.Resources;

/**
 * Files kept in memory by a worker, so that the steps of a play that open them again read none (docs/remake/passage.md,
 * "Preload"): a file kept is given from its bytes, any other one from the resources of the game. Read only.
 */
public final class MemoryFiles implements ResourceProvider
{
    /** The resources of the game. */
    private final Resources resources;
    /** The files kept. */
    private final Map<ResourceKey, byte[]> files = new ConcurrentHashMap<>();

    /**
     * Keep no file yet.
     * 
     * @param resources The resources of the game.
     */
    public MemoryFiles(Resources resources)
    {
        super();

        this.resources = resources;
    }

    /**
     * Read a file and keep it.
     * 
     * @param key The key of the file.
     * @return Its bytes.
     * @throws ResourceException If it cannot be read.
     */
    public byte[] keep(ResourceKey key)
    {
        final byte[] bytes = resources.readBytes(key, DataFiles.MAX_BYTES);
        keep(key, bytes);
        return bytes;
    }

    /**
     * Tell if a file is kept.
     * 
     * @param key The key of the file.
     * @return {@code true} if it is given from its bytes.
     */
    public boolean isKept(ResourceKey key)
    {
        return files.containsKey(key);
    }

    /**
     * Keep the bytes given in the place of a file.
     * 
     * @param key The key of the file.
     * @param bytes The bytes.
     */
    public void keep(ResourceKey key, byte[] bytes)
    {
        files.put(key, bytes);
    }

    /**
     * Keep a level in the place of its file.
     * 
     * @param key The key of the file.
     * @param level The level.
     */
    public void keep(ResourceKey key, Level level)
    {
        keep(key, new LevelWriter().write(level));
    }

    @Override
    public boolean has(ResourceKey key)
    {
        return files.containsKey(key) || resources.exists(key);
    }

    @Override
    public InputStream open(ResourceKey key)
    {
        final byte[] kept = files.get(key);
        return kept == null ? resources.open(key) : new ByteArrayInputStream(kept);
    }

    @Override
    public List<ResourceKey> list(String folder)
    {
        return resources.list(folder);
    }
}
