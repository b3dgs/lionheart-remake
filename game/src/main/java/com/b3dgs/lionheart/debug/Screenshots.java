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
package com.b3dgs.lionheart.debug;

import java.io.IOException;
import java.io.OutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.function.Supplier;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LogLevel;
import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.graphics.PngEncoder;
import com.b3dgs.lionengine.render.FrameSource;
import com.b3dgs.lionengine.render.RenderBackend;
import com.b3dgs.lionengine.resources.ResourceException;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.ResourceProvider;

/**
 * The screenshots of the key {@code F12} (owner, 2026-12-21): the logical frame as the game drew it, before any scaling
 * or filter of the display ({@link FrameSource#LOGICAL}), written as a PNG file to the folder the launcher gives (the
 * pictures folder of the user on the desktop). The name holds the date and the time, then what is shown: the stage and
 * the place of the hero in the map, in pixels from its top left, or the scene. A request is taken after the next
 * frame is presented, on the runtime thread; nothing is captured without a request.
 */
public final class Screenshots
{
    /** Start of the name of the files. */
    public static final String PREFIX = "lionheart-remake_";
    /** Extension of the files. */
    public static final String EXTENSION = ".png";
    /** Format of the date and the time in the name, to the millisecond. */
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss-SSS", Locale.ROOT);

    /** The renderer that presents the frames. */
    private final RenderBackend renderer;
    /** The folder of the files, {@code null} for none. */
    private final ResourceProvider folder;
    /** The log. */
    private final Log log;
    /** The pixels of the frame, of its last size. */
    private int[] pixels = new int[0];
    /** The frame as an image, of its last size, {@code null} before the first. */
    private PixelBuffer buffer;
    /** The encoder. */
    private final PngEncoder encoder = new PngEncoder();
    /** What the frame asked shows, {@code null} without a request. */
    private String requested;
    /** {@code true} while the key is held, so a press asks one screenshot. */
    private boolean held;

    /**
     * Create the screenshots of a frame.
     * 
     * @param renderer The renderer that presents the frames.
     * @param folder The writable folder of the files, {@code null} for none: a request is only logged.
     * @param log The log.
     */
    public Screenshots(RenderBackend renderer, ResourceProvider folder, Log log)
    {
        super();

        this.renderer = renderer;
        this.folder = folder;
        this.log = log;
    }

    /**
     * Get the name of a file.
     * 
     * @param time The date and the time of the request.
     * @param label What the frame shows, such as {@code 1-1_x1234_y567}, letters, digits and hyphens.
     * @return The name, with its extension.
     */
    public static String name(LocalDateTime time, String label)
    {
        return PREFIX + TIME.format(time) + '_' + label + EXTENSION;
    }

    /**
     * Get the label of a frame of a play.
     * 
     * @param stage The id of the stage.
     * @param x The horizontal place of the hero in the map, in pixels from the left.
     * @param y The vertical place of the feet of the hero in the map, in pixels from the top.
     * @return The label, such as {@code 1-1_x1234_y567}.
     */
    public static String label(String stage, double x, double y)
    {
        return stage + "_x" + Math.round(x) + "_y" + Math.round(y);
    }

    /**
     * Follow the key of the screenshots at a frame: a new press asks for a screenshot of the frame.
     * 
     * @param down {@code true} while the key is held.
     * @param label Gives what the frame shows, read on a press only.
     */
    public void follow(boolean down, Supplier<String> label)
    {
        if (down && !held)
        {
            request(label.get());
        }
        held = down;
    }

    /**
     * Ask for a screenshot of the next frame presented.
     * 
     * @param label What the frame shows.
     */
    public void request(String label)
    {
        requested = label;
    }

    /**
     * Tell if a screenshot is asked.
     * 
     * @return {@code true} until the next frame is presented.
     */
    public boolean isRequested()
    {
        return requested != null;
    }

    /**
     * Take the screenshot asked, if any: call it after the frame is presented.
     * 
     * @param time The date and the time of the name.
     * @param width The width of the logical frame presented (the menu has its own).
     * @param height The height of the logical frame presented.
     * @return The key of the file written, {@code null} for none.
     */
    public ResourceKey take(LocalDateTime time, int width, int height)
    {
        ResourceKey written = null;
        if (requested != null)
        {
            final ResourceKey key = new ResourceKey(name(time, requested));
            requested = null;
            if (folder == null)
            {
                log.log(LogLevel.INFO, "No folder for the screenshot " + key.path());
            }
            else if (write(key, width, height))
            {
                written = key;
            }
        }
        return written;
    }

    /**
     * Capture the logical frame presented last and write it.
     * 
     * @param key The key of the file.
     * @param width The width of the logical frame.
     * @param height The height of the logical frame.
     * @return {@code true} if written, {@code false} if the renderer or the folder refused it (logged).
     */
    private boolean write(ResourceKey key, int width, int height)
    {
        if (buffer == null || buffer.getWidth() != width || buffer.getHeight() != height)
        {
            pixels = new int[width * height];
            buffer = new PixelBuffer(width, height);
        }
        try
        {
            renderer.capture(FrameSource.LOGICAL, pixels);
            buffer.setPixels(pixels);
            try (OutputStream output = folder.openWrite(key))
            {
                encoder.encode(buffer, output);
            }
            log.log(LogLevel.INFO, "Screenshot " + key.path());
            return true;
        }
        catch (final IOException | ResourceException | IllegalArgumentException | IllegalStateException
               | UnsupportedOperationException exception)
        {
            log.log(LogLevel.WARNING, "No screenshot " + key.path() + ": " + exception.getMessage());
            return false;
        }
    }
}
