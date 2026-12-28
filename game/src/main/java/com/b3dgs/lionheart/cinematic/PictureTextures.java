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
package com.b3dgs.lionheart.cinematic;

import java.util.HashMap;
import java.util.Map;

import com.b3dgs.lionengine.graphics.Image;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.render.TextureStore;

/**
 * The textures of a picture: its colours, the same without colour 0, and the maps of its indexes.
 */
final class PictureTextures implements AutoCloseable
{
    /** Shift of the alpha of a colour. */
    private static final int ALPHA = 24;

    /** The textures. */
    private final TextureStore textures;
    /** The width of a frame. */
    private final int width;
    /** The height of a frame. */
    private final int height;
    /** The width of the image. */
    private final int imageWidth;
    /** The height of the image. */
    private final int imageHeight;
    /** The pixels of the image. */
    private final int[] pixels;
    /** The texture. */
    private final int texture;
    /** The index maps, by colour added: 0, 16. */
    private final Map<Integer, Integer> maps = new HashMap<>();
    /** The texture without colour 0, -1 before it is needed. */
    private int zeroTexture = -1;
    /** The index map of the shape, -1 before it is needed. */
    private int shapeMap = -1;

    /**
     * Create the textures.
     * 
     * @param picture The picture.
     * @param cache The images.
     * @param textures The textures.
     */
    PictureTextures(Picture picture, ImageCache cache, TextureStore textures)
    {
        super();

        this.textures = textures;
        final Image image = cache.load(picture.file());
        try
        {
            width = picture.width();
            height = picture.height();
            imageWidth = image.getWidth();
            imageHeight = image.getHeight();
            pixels = image.copyToBuffer().copyPixels();
        }
        finally
        {
            image.release();
        }
        texture = textures.create(imageWidth, imageHeight, pixels);
    }

    /**
     * Get the width of a frame.
     * 
     * @return The width.
     */
    int getWidth()
    {
        return width;
    }

    /**
     * Get the height of a frame.
     * 
     * @return The height.
     */
    int getHeight()
    {
        return height;
    }

    /**
     * Get the number of frames of a row of the image.
     * 
     * @return The number of frames.
     */
    int getColumns()
    {
        return Math.max(1, imageWidth / width);
    }

    /**
     * Get the texture.
     * 
     * @return The texture.
     */
    int getTexture()
    {
        return texture;
    }

    /**
     * Get the texture without the pixels of colour 0.
     * 
     * @return The texture.
     */
    int getZeroTexture()
    {
        if (zeroTexture < 0)
        {
            final int[] copy = pixels.clone();
            for (int i = 0; i < copy.length; i++)
            {
                if (copy[i] >>> ALPHA != 0 && PictureTable.indexOf(copy[i]) == 0)
                {
                    copy[i] = 0;
                }
            }
            zeroTexture = textures.create(imageWidth, imageHeight, copy);
        }
        return zeroTexture;
    }

    /**
     * Get the map of the indexes.
     * 
     * @param plane The colour added to each index.
     * @return The index map, of {@link Palettes#COLORS} colours.
     */
    int getIndexMap(int plane)
    {
        return maps.computeIfAbsent(Integer.valueOf(plane), key ->
        {
            final byte[] slots = new byte[pixels.length];
            for (int i = 0; i < pixels.length; i++)
            {
                if (pixels[i] >>> ALPHA != 0)
                {
                    slots[i] = (byte) Math.min(Palettes.COLORS, PictureTable.indexOf(pixels[i]) + key + 1);
                }
            }
            return Integer.valueOf(textures.createIndexMap(0, 0, imageWidth, imageHeight, Palettes.COLORS, slots));
        }).intValue();
    }

    /**
     * Get the map of the shape: every pixel shown takes the single colour.
     * 
     * @return The index map, of one colour.
     */
    int getShapeMap()
    {
        if (shapeMap < 0)
        {
            final byte[] slots = new byte[pixels.length];
            for (int i = 0; i < pixels.length; i++)
            {
                if (pixels[i] >>> ALPHA != 0)
                {
                    slots[i] = 1;
                }
            }
            shapeMap = textures.createIndexMap(0, 0, imageWidth, imageHeight, 1, slots);
        }
        return shapeMap;
    }

    @Override
    public void close()
    {
        for (final Integer map : maps.values())
        {
            textures.release(map.intValue());
        }
        maps.clear();
        if (shapeMap >= 0)
        {
            textures.release(shapeMap);
        }
        if (zeroTexture >= 0)
        {
            textures.release(zeroTexture);
        }
        textures.release(texture);
    }
}
