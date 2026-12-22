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
package com.b3dgs.lionheart.menu;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.graphics.Image;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.ResourceKey;

/**
 * A picture of a menu screen drawn with the colours of the fade: each colour of the picture is a slot of a palette
 * that is written again at each frame with the colour shown by the {@link MenuFade} (engine raster, area 160). A
 * transparent pixel stays transparent.
 */
final class MenuImage implements AutoCloseable
{
    /** Bits of the alpha of a pixel. */
    private static final int ALPHA = 24;
    /** Mask of the colour of a pixel. */
    private static final int RGB = 0x00FFFFFF;

    /** The texture store. */
    private final TextureStore textures;
    /** The colours of the picture, by slot minus one. */
    private final int[] colors;
    /** The colours shown, by line of the frame then by slot. */
    private final int[] table;
    /** The texture. */
    private final int texture;
    /** The slots of the pixels. */
    private final int indexMap;
    /** The palette. */
    private final int palette;
    /** The width of the picture. */
    private final int width;
    /** The height of the picture. */
    private final int height;
    /** The lines of the frame. */
    private final int lines;

    /**
     * Load a picture.
     * 
     * @param key The key of the picture.
     * @param cache The cache of the images.
     * @param textures The texture store.
     * @param lines The height of the frame, pixels.
     */
    MenuImage(ResourceKey key, ImageCache cache, TextureStore textures, int lines)
    {
        super();

        this.textures = textures;
        this.lines = lines;
        final Image image = cache.load(key);
        width = image.getWidth();
        height = image.getHeight();
        final int[] pixels = image.copyToBuffer().copyPixels();
        final List<Integer> found = new ArrayList<>();
        final byte[] slots = new byte[pixels.length];
        for (int i = 0; i < pixels.length; i++)
        {
            if (pixels[i] >>> ALPHA != 0)
            {
                final Integer rgb = Integer.valueOf(pixels[i] & RGB);
                int index = found.indexOf(rgb);
                if (index < 0)
                {
                    index = found.size();
                    found.add(rgb);
                }
                slots[i] = (byte) (index + 1);
            }
        }
        colors = found.stream().mapToInt(Integer::intValue).toArray();
        table = new int[lines * Math.max(1, colors.length)];
        texture = textures.create(width, height, pixels);
        indexMap = textures.createIndexMap(0, 0, width, height, Math.max(1, colors.length), slots);
        palette = textures.createLinePalette(Math.max(1, colors.length), lines, table);
    }

    /**
     * Get the width.
     * 
     * @return The width of the picture, pixels.
     */
    int getWidth()
    {
        return width;
    }

    /**
     * Get the colours.
     * 
     * @return A copy of the colours of the picture, {@code 0xRRGGBB}, in the order of their slots.
     */
    int[] getColors()
    {
        return colors.clone();
    }

    /**
     * Get the height.
     * 
     * @return The height of the picture, pixels.
     */
    int getHeight()
    {
        return height;
    }

    /**
     * Draw the picture.
     * 
     * @param frame The frame to draw in.
     * @param fade The fade that gives the colours shown.
     * @param x The left, pixels of the frame.
     * @param y The top, pixels of the frame.
     * @param scale The scale of the picture.
     * @param layer The layer.
     */
    void render(CommandBuffer frame, MenuFade fade, float x, float y, float scale, int layer)
    {
        update(fade);
        draw(frame, new MenuImage.Part(0, 0, width, height), x, y, scale, layer);
    }

    /**
     * Give the picture the colours shown by a fade, before its parts are drawn ({@link #draw}).
     * 
     * @param fade The fade that gives the colours shown.
     */
    void update(MenuFade fade)
    {
        final int count = Math.max(1, colors.length);
        for (int c = 0; c < colors.length; c++)
        {
            final int rgb = fade.getColor(colors[c]);
            for (int line = 0; line < lines; line++)
            {
                table[line * count + c] = rgb;
            }
        }
        textures.update(palette);
    }

    /**
     * Draw a part of the picture with the colours of the last {@link #update(MenuFade)}.
     * 
     * @param frame The frame to draw in.
     * @param part The part of the picture.
     * @param x The left, pixels of the frame.
     * @param y The top, pixels of the frame.
     * @param scale The scale of the picture.
     * @param layer The layer.
     */
    void draw(CommandBuffer frame, Part part, float x, float y, float scale, int layer)
    {
        frame.add(texture, part.x(), part.y(), part.width(), part.height())
             .pivot(0, 0)
             .position(x, y)
             .scale(scale, scale)
             .layer(layer)
             .raster(indexMap, palette);
    }

    @Override
    public void close()
    {
        textures.release(palette);
        textures.release(indexMap);
        textures.release(texture);
    }

    /**
     * A part of a picture.
     * 
     * @param x The left of the part in the picture, pixels.
     * @param y The top of the part in the picture, pixels.
     * @param width The width of the part, pixels.
     * @param height The height of the part, pixels.
     */
    record Part(int x, int y, int width, int height)
    {
        // Record
    }
}
