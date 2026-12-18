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

import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LogLevel;
import com.b3dgs.lionengine.audio.AudioDecodingException;
import com.b3dgs.lionengine.graphics.Image;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.ImageDecodingException;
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
 * ({@link Contents}) that have something to show ({@link Kind}), one at a time, driven by the actions of the player.
 * Right or left shows the next or the previous file, down or up the first file of the next or the previous section (a
 * world and a kind of file), jump plays a sound or a music, back leaves the gallery.
 * 
 * <p>
 * It shows every picture at its size, every sprite sheet with each of its animations, every level scrolled over its
 * sky with some sprites of its world, every theme (sky and layers of the background), and the wave of every sound.
 * The place in the list is a bar at the bottom, the name of the file a label over it; the key of each file shown goes
 * to the log. A file that cannot be shown is logged and left blank.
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
    /** Separator of the folders. */
    private static final char SLASH = '/';
    /** Prefix of the messages. */
    private static final String GALLERY = "Gallery: ";
    /** Number of folders that name the world of a file. */
    private static final int WORLD_FOLDERS = 2;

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
    /** Plays the sounds and the music. */
    private final Jukebox jukebox;
    /** The files shown, in the order of the converters. */
    private final List<ResourceKey> files = new ArrayList<>();
    /** The sprite sheets among the files. */
    private final List<ResourceKey> sheets = new ArrayList<>();
    /** What it draws with, created on enter. */
    private Canvas canvas;
    /** The index of the file shown. */
    private int index;
    /** What is shown of the file, {@code null} when nothing could be. */
    private View view;

    /**
     * Create the gallery, without sound.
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
        this(frame, size, input, resources, textures, log, leave, Jukebox.SILENT);
    }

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
     * @param jukebox Plays the sounds and the music.
     */
    public GalleryScene(CommandBuffer frame,
                        ViewSize size,
                        InputState input,
                        Resources resources,
                        TextureStore textures,
                        Log log,
                        Runnable leave,
                        Jukebox jukebox)
    {
        super();

        this.frame = frame;
        this.size = size;
        this.input = input;
        this.resources = resources;
        this.textures = textures;
        this.log = log;
        this.leave = leave;
        this.jukebox = jukebox;
    }

    /**
     * Get the files of the gallery.
     * 
     * @return The files that have something to show, in the order of the converters.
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
        return view instanceof PictureView picture ? picture.getImage() : null;
    }

    /**
     * Get what is shown of the file.
     * 
     * @return The view, {@code null} when nothing could be shown.
     */
    View getView()
    {
        return view;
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
            for (final ResourceKey file : Contents.load(resources, converter).files())
            {
                add(file);
            }
        }
        catch (final ResourceException | DefinitionException exception)
        {
            log.log(LogLevel.WARNING, GALLERY + "no list of the converter " + converter, exception);
        }
    }

    /**
     * Add a file of a list to the gallery, if its kind is shown.
     * 
     * @param file The file.
     */
    private void add(ResourceKey file)
    {
        final Kind kind = Kind.of(file);
        if (kind != null)
        {
            files.add(file);
            if (kind == Kind.SPRITE)
            {
                sheets.add(file);
            }
        }
    }

    /**
     * Get the section of a file: its kind, and its world for the files of a world.
     * 
     * @param file The file.
     * @return The section.
     */
    private static String section(ResourceKey file)
    {
        final String[] parts = file.path().split(String.valueOf(SLASH));
        final StringBuilder section = new StringBuilder(String.valueOf(Kind.of(file)));
        for (int i = 0; i < Math.min(WORLD_FOLDERS, parts.length - 1) && "worlds".equals(parts[0]); i++)
        {
            section.append(SLASH).append(parts[i]);
        }
        return section.toString();
    }

    /**
     * Get the first file of the next or the previous section.
     * 
     * @param step 1 for the next section, -1 for the previous one.
     * @return The index of its first file.
     */
    private int sectionFrom(int step)
    {
        final String current = section(files.get(index));
        int found = index;
        int i = index;
        while (found == index)
        {
            i = Math.floorMod(i + step, files.size());
            if (i == index)
            {
                break;
            }
            if (!current.equals(section(files.get(i))))
            {
                found = i;
            }
        }
        while (step < 0 && found > 0 && section(files.get(found - 1)).equals(section(files.get(found))))
        {
            found--;
        }
        return found;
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
        log.log(LogLevel.INFO, GALLERY + file.path());
        try
        {
            view = create(file, Kind.of(file));
        }
        catch (final ResourceException | DefinitionException | ImageDecodingException | AudioDecodingException
                     | IllegalArgumentException | IllegalStateException | UncheckedIOException exception)
        {
            log.log(LogLevel.WARNING, GALLERY + file.path() + " not shown", exception);
        }
    }

    /**
     * Create what shows a file.
     * 
     * @param file The file.
     * @param kind The kind of the file.
     * @return The view.
     */
    private View create(ResourceKey file, Kind kind)
    {
        return switch (kind)
        {
            case PICTURE -> new PictureView(canvas, file);
            case SPRITE -> new SpriteView(canvas, file);
            case LEVEL -> new LevelView(canvas, file, sheets);
            case THEME -> new ThemeView(canvas, file);
            case SOUND, MUSIC -> new AudioView(canvas, file, kind, jukebox);
        };
    }

    /**
     * Release what is shown and stop what plays.
     */
    private void release()
    {
        jukebox.stop();
        if (view != null)
        {
            view.close();
            view = null;
        }
    }

    @Override
    public void enter()
    {
        final ImageCache cache = new ImageCache(resources, textures);
        canvas = new Canvas(frame, size, textures, cache, resources, log);
        canvas.open();
        for (final String converter : Contents.CONVERTERS)
        {
            read(converter);
        }
        show(0);
    }

    /**
     * Show the file the player asks for.
     */
    private void navigate()
    {
        if (input.wasPressed(Actions.RIGHT))
        {
            show(index + 1);
        }
        else if (input.wasPressed(Actions.LEFT))
        {
            show(index - 1);
        }
        else if (!files.isEmpty())
        {
            if (input.wasPressed(Actions.DOWN))
            {
                show(sectionFrom(1));
            }
            else if (input.wasPressed(Actions.UP))
            {
                show(sectionFrom(-1));
            }
        }
    }

    /**
     * Play the sound or the music shown, or stop it when it plays.
     */
    private void toggle()
    {
        if (!files.isEmpty())
        {
            final ResourceKey file = files.get(index);
            final Kind kind = Kind.of(file);
            if (jukebox.isPlaying(file))
            {
                jukebox.stop();
            }
            else if (kind == Kind.SOUND || kind == Kind.MUSIC)
            {
                jukebox.play(file);
            }
        }
    }

    @Override
    public void update(double stepSeconds)
    {
        input.advance();
        navigate();
        if (input.wasPressed(Actions.JUMP))
        {
            toggle();
        }
        if (view != null)
        {
            view.update(stepSeconds);
        }
        if (input.wasPressed(Actions.BACK))
        {
            leave.run();
        }
    }

    @Override
    public void render(double alpha, double unscaledDeltaSeconds)
    {
        if (view != null)
        {
            view.render(canvas);
        }
        final int top = size.height() - BAR_HEIGHT;
        canvas.fill(0, top, size.width(), BAR_HEIGHT, BAR_COLOR, Canvas.LAYER_TOP);
        if (!files.isEmpty())
        {
            final int width = Math.max(1, size.width() / files.size());
            final int left = (int) ((long) index * size.width() / files.size());
            canvas.fill(left, top, width, BAR_HEIGHT, MARK_COLOR, Canvas.LAYER_TOP);
            renderLabels(top);
        }
    }

    /**
     * Draw the place in the list and the label of what is shown.
     * 
     * @param top The top of the bar, in pixels.
     */
    private void renderLabels(int top)
    {
        if (canvas.hasFont())
        {
            canvas.text((index + 1) + "/" + files.size() + " " + Kind.of(files.get(index)), 2, 2);
            if (view != null)
            {
                canvas.text(view.label(), 2, top - canvas.lineHeight() - 2);
            }
        }
    }

    @Override
    public void exit()
    {
        release();
        if (canvas != null)
        {
            canvas.close();
            canvas = null;
        }
    }

    @Override
    public void dispose()
    {
        // The pictures and the textures are released on exit.
    }
}
