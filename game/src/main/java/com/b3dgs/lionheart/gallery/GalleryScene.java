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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LogLevel;
import com.b3dgs.lionengine.graphics.Image;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.ImageDecodingException;
import com.b3dgs.lionengine.graphics.Sprite;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.ResourceException;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The gallery of the converted material, in a development build: the files of the lists of every converter
 * ({@link Contents}), one at a time, driven by the actions of the player. Right or down shows the next file, left or
 * up the previous one, back leaves the gallery.
 * 
 * <p>
 * Today it shows the pictures ({@code png}) at their size in the middle of the frame, and the place of the file in the
 * list as a bar at the bottom; the key of each file shown goes to the log. Batch G05 makes it show every sprite with
 * its animations, every level, theme, music and sound.
 */
public final class GalleryScene implements Scene
{
    /** Extension of the pictures it shows. */
    public static final String PICTURE = "png";
    /** Height of the bar of the place in the list, in pixels. */
    private static final int BAR_HEIGHT = 4;
    /** Colour of the bar. */
    private static final int BAR_COLOR = 0xFF404040;
    /** Colour of the place of the file shown. */
    private static final int MARK_COLOR = 0xFFFFFFFF;

    /** The frame. */
    private final CommandBuffer frame;
    /** The size of the frame. */
    private final ViewSize size;
    /** The inputs of the player, advanced by the scene. */
    private final InputState input;
    /** The resources of the game. */
    private final Resources resources;
    /** The textures of the renderer. */
    private final TextureStore textures;
    /** The log. */
    private final Log log;
    /** Leaves the gallery. */
    private final Runnable leave;
    /** The files of every list, in the order of the converters. */
    private final List<ResourceKey> files = new ArrayList<>();
    /** The cache of the pictures, created on enter. */
    private ImageCache cache;
    /** A white pixel, the texture of the bar. */
    private int white = -1;
    /** The index of the file shown. */
    private int index;
    /** The picture shown, {@code null} if the file is not a picture. */
    private Image image;
    /** The sprite of the picture shown, {@code null} if none. */
    private Sprite sprite;

    /**
     * Create the gallery.
     * 
     * @param frame The frame to draw in.
     * @param size The logical size of the frame.
     * @param input The inputs of the player who drives it.
     * @param resources The resources of the game, with the lists of the converters.
     * @param textures The textures of the renderer.
     * @param log The log.
     * @param leave Called when the player leaves the gallery.
     */
    public GalleryScene(CommandBuffer frame,
                        ViewSize size,
                        InputState input,
                        Resources resources,
                        TextureStore textures,
                        Log log,
                        Runnable leave)
    {
        super();

        this.frame = frame;
        this.size = size;
        this.input = input;
        this.resources = resources;
        this.textures = textures;
        this.log = log;
        this.leave = leave;
    }

    /**
     * Get the files of the gallery.
     * 
     * @return The files, in the order of the converters.
     */
    public List<ResourceKey> getFiles()
    {
        return Collections.unmodifiableList(files);
    }

    /**
     * Get the index of the file shown.
     * 
     * @return The index, 0 when there is no file.
     */
    public int getIndex()
    {
        return index;
    }

    /**
     * Get the picture shown.
     * 
     * @return The picture, {@code null} if the file shown is not a picture.
     */
    public Image getImage()
    {
        return image;
    }

    /**
     * Read the list of a converter; a missing or refused list leaves the gallery without its files.
     * 
     * @param converter The name of the converter.
     */
    private void read(String converter)
    {
        try
        {
            files.addAll(Contents.load(resources, converter).files());
        }
        catch (final ResourceException | DefinitionException exception)
        {
            log.log(LogLevel.WARNING, "Gallery: no list of the converter " + converter, exception);
        }
    }

    /**
     * Show a file.
     * 
     * @param next The index of the file, wrapped into the list.
     */
    private void show(int next)
    {
        release();
        if (files.isEmpty())
        {
            return;
        }
        index = Math.floorMod(next, files.size());
        final ResourceKey file = files.get(index);
        log.log(LogLevel.INFO, "Gallery: " + file.path());
        if (PICTURE.equals(file.getExtension()))
        {
            try
            {
                image = cache.load(file);
                sprite = new Sprite(image);
                sprite.setPosition(size.width() / 2.0, size.height() / 2.0);
            }
            catch (final ResourceException | ImageDecodingException exception)
            {
                log.log(LogLevel.WARNING, "Gallery: picture not shown", exception);
            }
        }
    }

    /**
     * Release the picture shown.
     */
    private void release()
    {
        if (image != null)
        {
            image.release();
            image = null;
            sprite = null;
        }
    }

    @Override
    public void enter()
    {
        cache = new ImageCache(resources, textures);
        white = textures.create(1, 1, new int[]
        {
            MARK_COLOR
        });
        for (final String converter : Contents.CONVERTERS)
        {
            read(converter);
        }
        show(0);
    }

    @Override
    public void update(double stepSeconds)
    {
        input.advance();
        if (input.wasPressed(Actions.RIGHT) || input.wasPressed(Actions.DOWN))
        {
            show(index + 1);
        }
        else if (input.wasPressed(Actions.LEFT) || input.wasPressed(Actions.UP))
        {
            show(index - 1);
        }
        if (input.wasPressed(Actions.BACK))
        {
            leave.run();
        }
    }

    @Override
    public void render(double alpha, double unscaledDeltaSeconds)
    {
        if (sprite != null)
        {
            sprite.render(frame);
        }
        final int top = size.height() - BAR_HEIGHT;
        frame.add(white, 0, 0, 1, 1).pivot(0, 0).position(0, top).scale(size.width(), BAR_HEIGHT).tint(BAR_COLOR);
        if (!files.isEmpty())
        {
            final int width = Math.max(1, size.width() / files.size());
            final int left = (int) ((long) index * size.width() / files.size());
            frame.add(white, 0, 0, 1, 1).pivot(0, 0).position(left, top).scale(width, BAR_HEIGHT).tint(MARK_COLOR);
        }
    }

    @Override
    public void exit()
    {
        release();
        if (white >= 0)
        {
            textures.release(white);
            white = -1;
        }
    }

    @Override
    public void dispose()
    {
        // The pictures and the texture are released on exit.
    }
}
