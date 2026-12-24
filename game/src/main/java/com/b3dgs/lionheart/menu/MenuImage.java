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

import com.b3dgs.lionengine.graphics.Image;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.ResourceKey;

/**
 * A picture of a menu screen, drawn at its colours: the fade of the screen is the black drawn over it
 * ({@link com.b3dgs.lionheart.view.ScreenFade}). A transparent pixel stays transparent.
 */
final class MenuImage implements AutoCloseable
{
    /** The texture store. */
    private final TextureStore textures;
    /** The texture. */
    private final int texture;
    /** The width of the picture. */
    private final int width;
    /** The height of the picture. */
    private final int height;

    /**
     * Load a picture.
     * 
     * @param key The key of the picture.
     * @param cache The cache of the images.
     * @param textures The texture store.
     */
    MenuImage(ResourceKey key, ImageCache cache, TextureStore textures)
    {
        super();

        this.textures = textures;
        final Image image = cache.load(key);
        width = image.getWidth();
        height = image.getHeight();
        texture = textures.create(width, height, image.copyToBuffer().copyPixels());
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
     * @param x The left, pixels of the frame.
     * @param y The top, pixels of the frame.
     * @param scale The scale of the picture.
     * @param layer The layer.
     */
    void render(CommandBuffer frame, float x, float y, float scale, int layer)
    {
        draw(frame, new MenuImage.Part(0, 0, width, height), x, y, scale, layer);
    }

    /**
     * Draw a part of the picture.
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
             .layer(layer);
    }

    @Override
    public void close()
    {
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
