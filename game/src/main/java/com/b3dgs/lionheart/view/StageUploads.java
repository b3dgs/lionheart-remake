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
package com.b3dgs.lionheart.view;

import java.util.LinkedHashSet;
import java.util.Set;

import com.b3dgs.lionengine.render.TextureStore;

/**
 * The texture store of a stage while it loads: it remembers the textures made, to send them all to the graphics card
 * at the end of the load ({@link #prepareAll()}). None is then sent in the frame that shows it first, which would come
 * late. All goes to the store of the renderer as it is. Runtime thread only.
 */
public final class StageUploads implements TextureStore
{
    /** The store of the renderer. */
    private final TextureStore store;
    /** The textures made by the load, not sent yet. */
    private final Set<Integer> waiting = new LinkedHashSet<>();
    /** Why the graphics card refused a texture, {@code null} if it holds them all. */
    private IllegalArgumentException refused;
    /** The stage loads. */
    private boolean loading = true;

    /**
     * Create the store, at the start of the load.
     * 
     * @param store The store of the renderer.
     */
    public StageUploads(TextureStore store)
    {
        super();

        this.store = store;
    }

    /**
     * Send the textures made to the graphics card, at the end of the load; those made later are sent when they are
     * drawn first, or by who makes them.
     */
    public void prepareAll()
    {
        for (final Integer handle : waiting)
        {
            prepareOne(handle.intValue());
        }
        waiting.clear();
        loading = false;
    }

    /**
     * Get why the graphics card refused a texture.
     * 
     * @return The last refusal, {@code null} if it holds all the textures sent.
     */
    public IllegalArgumentException getRefused()
    {
        return refused;
    }

    /**
     * Send a texture to the graphics card. One larger than what it holds is drawn as it can be, as without this.
     * 
     * @param handle Its handle.
     */
    private void prepareOne(int handle)
    {
        try
        {
            store.prepare(handle);
        }
        catch (final IllegalArgumentException exception)
        {
            refused = exception;
        }
    }

    /**
     * Remember a texture made.
     * 
     * @param handle Its handle.
     * @return The handle.
     */
    private int add(int handle)
    {
        if (loading)
        {
            waiting.add(Integer.valueOf(handle));
        }
        return handle;
    }

    @Override
    public int create(int width, int height, int[] argb)
    {
        return add(store.create(width, height, argb));
    }

    @Override
    public int createIndexMap(int x, int y, int width, int height, int colors, byte[] slots)
    {
        return add(store.createIndexMap(x, y, width, height, colors, slots));
    }

    @Override
    public int createLinePalette(int colors, int lines, int[] rgb)
    {
        return add(store.createLinePalette(colors, lines, rgb));
    }

    @Override
    public void update(int linePalette)
    {
        store.update(linePalette);
    }

    @Override
    public void prepare(int texture)
    {
        store.prepare(texture);
    }

    @Override
    public void release(int texture)
    {
        waiting.remove(Integer.valueOf(texture));
        store.release(texture);
    }
}
