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
import java.util.function.Supplier;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionheart.theme.ThemeColor;

/**
 * The pictures of an effect, given to the renderer one piece a step ({@link Pieces}), and drawn through the line
 * palette of the tiles of the view: a pixel has the colour that a pixel of a tile of its register has on the same line
 * of the screen, whatever changes the tiles (docs/remake/themes.md, "Colours of the ambience"). Every effect draws
 * with this and none has a colour of its own.
 */
final class TilePictures
{
    /** Number of colours of the line palette of the tiles: the registers from 1. */
    private static final int COLORS = ThemeColor.REGISTER_COUNT - 1;
    /** Pieces of a picture: its texture, then its index map. */
    private static final int PIECES = 2;

    /** The handles. */
    private final Pieces handles;
    /** The pictures, {@code null} once given. */
    private final TilePicture[] pictures;

    /**
     * Create the pictures, none made nor given.
     * 
     * @param textures The store of the textures.
     * @param makers What makes each picture, in the step that gives it.
     */
    TilePictures(TextureStore textures, List<Supplier<TilePicture>> makers)
    {
        super();

        pictures = new TilePicture[makers.size()];
        final List<IntSupplier> given = new ArrayList<>(PIECES * pictures.length);
        for (int i = 0; i < pictures.length; i++)
        {
            final int index = i;
            given.add(() -> createTexture(textures, index, makers.get(index).get()));
            given.add(() -> createIndexMap(textures, index));
        }
        handles = new Pieces(textures, given);
    }

    /**
     * Create the texture of a picture.
     * 
     * @param textures The store of the textures.
     * @param index The index of the picture.
     * @param picture The picture.
     * @return The texture.
     */
    private int createTexture(TextureStore textures, int index, TilePicture picture)
    {
        pictures[index] = picture;
        return textures.create(picture.getWidth(), picture.getHeight(), picture.createPixels());
    }

    /**
     * Create the index map of a picture, kept no more.
     * 
     * @param textures The store of the textures.
     * @param index The index of the picture.
     * @return The index map.
     */
    private int createIndexMap(TextureStore textures, int index)
    {
        final TilePicture picture = pictures[index];
        pictures[index] = null;
        return textures.createIndexMap(0, 0, picture.getWidth(), picture.getHeight(), COLORS, picture.getRegisters());
    }

    /**
     * Give the renderer the next piece.
     * 
     * @return {@code true} if one was given, {@code false} once all are.
     */
    boolean makeNext()
    {
        return handles.makeNext();
    }

    /**
     * Add a part of a picture to the frame, in the colours of the tiles on its lines. The place, the scale, the opacity
     * and the layer are set by the caller on what is returned; never a tint, which would be a colour of its own.
     * 
     * @param commands The buffer.
     * @param air The air, at the part of the step drawn.
     * @param picture The index of the picture.
     * @param x The left of the part.
     * @param y The top of the part.
     * @param width The width of the part.
     * @param height The height of the part.
     * @return The buffer.
     */
    CommandBuffer add(CommandBuffer commands, Air air, int picture, int x, int y, int width, int height)
    {
        return commands.add(handles.get(picture * PIECES), x, y, width, height)
                       .raster(handles.get(picture * PIECES + 1), air.getPalette());
    }

    /**
     * Get the releases of what the renderer was given and of what it will be, one handle each.
     * 
     * @return The releases.
     */
    List<Runnable> getReleases()
    {
        return handles.getReleases();
    }
}
