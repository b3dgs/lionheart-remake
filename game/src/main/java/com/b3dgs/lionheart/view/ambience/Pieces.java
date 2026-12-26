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
package com.b3dgs.lionheart.view.ambience;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntSupplier;

import com.b3dgs.lionengine.render.TextureStore;

/**
 * What an effect gives to the renderer, piece by piece: textures, index maps and line palettes. One piece a step, so
 * that a stage prepared during a play does not hold a step (docs/remake/passage.md).
 */
final class Pieces
{
    /** The store of the textures. */
    private final TextureStore textures;
    /** What makes each piece. */
    private final List<IntSupplier> makers;
    /** The handles of the pieces made. */
    private final int[] handles;
    /** The number of pieces made. */
    private int made;
    /** The number of pieces released, the first ones. */
    private int released;

    /**
     * Create the pieces, none made.
     * 
     * @param textures The store of the textures.
     * @param makers What makes each piece and gives its handle, in their order.
     */
    Pieces(TextureStore textures, List<IntSupplier> makers)
    {
        super();

        this.textures = textures;
        this.makers = List.copyOf(makers);
        handles = new int[makers.size()];
    }

    /**
     * Make the next piece.
     * 
     * @return {@code true} if one was made, {@code false} once all are.
     */
    boolean makeNext()
    {
        if (made == handles.length)
        {
            return false;
        }
        handles[made] = makers.get(made).getAsInt();
        made++;
        return true;
    }

    /**
     * Get the handle of a piece.
     * 
     * @param index The index of the piece, made.
     * @return The handle.
     */
    int get(int index)
    {
        return handles[index];
    }

    /**
     * Get the releases of the pieces, one each, those not made yet too: a release run before its piece is made does
     * nothing, and a piece is released once.
     * 
     * @return The releases.
     */
    List<Runnable> getReleases()
    {
        final List<Runnable> releases = new ArrayList<>();
        for (int i = 0; i < handles.length; i++)
        {
            releases.add(this::releaseNext);
        }
        return releases;
    }

    /**
     * Release the next piece, if there is one left.
     */
    private void releaseNext()
    {
        if (released < made)
        {
            textures.release(handles[released]);
            released++;
        }
    }
}
