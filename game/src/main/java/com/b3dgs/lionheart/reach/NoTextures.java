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

import com.b3dgs.lionengine.render.TextureStore;

/**
 * Textures of a play that is never drawn: nothing is kept.
 */
final class NoTextures implements TextureStore
{
    /** The only texture. */
    private static final int TEXTURE = 1;

    /**
     * Create the store.
     */
    NoTextures()
    {
        super();
    }

    @Override
    public int create(int width, int height, int[] argb)
    {
        return TEXTURE;
    }

    @Override
    public int createIndexMap(int x, int y, int width, int height, int colors, byte[] slots)
    {
        return TEXTURE;
    }

    @Override
    public int createLinePalette(int colors, int lines, int[] rgb)
    {
        return TEXTURE;
    }

    @Override
    public void prepare(int texture)
    {
        // Never drawn.
    }

    @Override
    public void release(int texture)
    {
        // Nothing kept.
    }
}
