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
package com.b3dgs.lionheart.gallery;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LogLevel;
import com.b3dgs.lionengine.graphics.BitmapFont;
import com.b3dgs.lionengine.graphics.FontLoader;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.graphics.TextStyle;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.ResourceException;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * What the views draw with: the frame, a white pixel for the plain rectangles and the font of the panel for the
 * labels. A game without the font still shows the files, without labels.
 */
final class Canvas
{
    /** Layer of the sky. */
    static final int LAYER_SKY = 0;
    /** Layer of the background pictures. */
    static final int LAYER_BACK = 1;
    /** Layer of the tiles. */
    static final int LAYER_TILES = 2;
    /** Layer of the sprites. */
    static final int LAYER_SPRITES = 3;
    /** Layer of the bars and the labels, over everything. */
    static final int LAYER_TOP = 10;
    /** Colour of the strip behind a text. */
    private static final int STRIP = 0xC0000000;
    /** Key of the font of the labels. */
    private static final ResourceKey FONT_KEY = new ResourceKey("panel/fonts/font-panel.fnt");

    /** The frame. */
    private final CommandBuffer frame;
    /** The size of the frame. */
    private final ViewSize size;
    /** The textures of the renderer. */
    private final TextureStore textures;
    /** The cache of the pictures. */
    private final ImageCache cache;
    /** The resources of the game. */
    private final Resources resources;
    /** The log. */
    private final Log log;
    /** A white pixel. */
    private int white = -1;
    /** The sheets of the font. */
    private SheetGroup fontGroup;
    /** The font of the labels, {@code null} if it cannot be read. */
    private BitmapFont font;
    /** The style of the texts. */
    private final TextStyle textStyle = new TextStyle().layer(LAYER_TOP);

    /**
     * Create the canvas.
     * 
     * @param frame The frame to draw in.
     * @param size The logical size of the frame.
     * @param textures The textures of the renderer.
     * @param cache The cache of the pictures.
     * @param resources The resources of the game.
     * @param log The log.
     */
    Canvas(CommandBuffer frame,
           ViewSize size,
           TextureStore textures,
           ImageCache cache,
           Resources resources,
           Log log)
    {
        super();

        this.frame = frame;
        this.size = size;
        this.textures = textures;
        this.cache = cache;
        this.resources = resources;
        this.log = log;
    }

    /**
     * Create the white pixel and read the font.
     */
    void open()
    {
        white = textures.create(1, 1, new int[]
        {
            0xFFFFFFFF
        });
        try
        {
            fontGroup = new SheetGroup(cache);
            font = new FontLoader(resources).load(fontGroup, FONT_KEY);
        }
        catch (final ResourceException | DefinitionException exception)
        {
            log.log(LogLevel.INFO, "Gallery: no font for the labels: " + exception.getMessage());
            font = null;
        }
    }

    /**
     * Get the frame.
     * 
     * @return The frame.
     */
    CommandBuffer frame()
    {
        return frame;
    }

    /**
     * Get the size of the frame.
     * 
     * @return The size.
     */
    ViewSize size()
    {
        return size;
    }

    /**
     * Get the log.
     * 
     * @return The log.
     */
    Log log()
    {
        return log;
    }

    /**
     * Get the cache of the pictures.
     * 
     * @return The cache.
     */
    ImageCache cache()
    {
        return cache;
    }

    /**
     * Get the resources of the game.
     * 
     * @return The resources.
     */
    Resources resources()
    {
        return resources;
    }

    /**
     * Check the font of the labels.
     * 
     * @return {@code true} if labels are drawn.
     */
    boolean hasFont()
    {
        return font != null;
    }

    /**
     * Fill a rectangle.
     * 
     * @param x The left edge, in pixels.
     * @param y The top edge, in pixels, y down.
     * @param width The width, in pixels.
     * @param height The height, in pixels.
     * @param argb The colour.
     * @param layer The layer.
     */
    void fill(double x, double y, double width, double height, int argb, int layer)
    {
        frame.add(white, 0, 0, 1, 1)
             .pivot(0, 0)
             .position((float) x, (float) y)
             .scale((float) width, (float) height)
             .tint(argb)
             .layer(layer);
    }

    /**
     * Draw a line of text, on a dark strip, ignored without the font.
     * 
     * @param text The text.
     * @param x The left edge, in pixels.
     * @param y The top edge, in pixels, y down.
     */
    void text(CharSequence text, int x, int y)
    {
        if (font != null)
        {
            final double left = (double) x - 1;
            final double top = (double) y - 1;
            final double width = (double) font.getWidth(text, 1) + 2;
            final double height = (double) font.getLineHeight() + 2;
            fill(left, top, width, height, STRIP, LAYER_TOP - 1);
            font.draw(frame, text, x, y, textStyle);
        }
    }

    /**
     * Get the height of a line of text.
     * 
     * @return The height, 0 without the font.
     */
    int lineHeight()
    {
        return font == null ? 0 : font.getLineHeight();
    }

    /**
     * Release the white pixel and the font.
     */
    void close()
    {
        if (white >= 0)
        {
            textures.release(white);
            white = -1;
        }
        if (fontGroup != null)
        {
            fontGroup.release();
            fontGroup = null;
        }
        font = null;
    }
}
