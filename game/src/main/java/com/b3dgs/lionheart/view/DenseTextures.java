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
package com.b3dgs.lionheart.view;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.render.TextureStore;

/**
 * The texture store of a play whose frame may have several pixels for one of its picture (docs/remake/views.md,
 * "Zoom"): the colours of its line palettes are by line of the picture, and the renderer reads them by line of the
 * frame, so it is given each of their lines as many times as the frame shows it. All else goes to the store of the
 * renderer as it is. Runtime thread only.
 */
public final class DenseTextures implements TextureStore
{
    /** The most pixels of the frame for one of the picture, on each axis. */
    public static final int DENSEST = 3;

    /** The store of the renderer. */
    private final TextureStore store;
    /** The line palettes alive. */
    private final List<Palette> palettes = new ArrayList<>();
    /** The lines of the frame for one of the picture. */
    private int density = 1;

    /**
     * Create the store, one pixel of the frame for one of the picture.
     * 
     * @param store The store of the renderer.
     */
    public DenseTextures(TextureStore store)
    {
        super();

        this.store = store;
    }

    /**
     * Set the lines of the frame for one of the picture, before a frame is drawn.
     * 
     * @param lines The lines, 1 to {@value #DENSEST}.
     */
    public void setDensity(int lines)
    {
        if (density != lines)
        {
            density = lines;
            for (int i = 0; i < palettes.size(); i++)
            {
                write(palettes.get(i));
            }
        }
    }

    /**
     * Write the lines of a palette as many times as the frame shows them, and give them to the renderer.
     * 
     * @param palette The palette.
     */
    private void write(Palette palette)
    {
        final int colors = palette.colors;
        for (int line = 0; line < palette.lines; line++)
        {
            for (int copy = 0; copy < density; copy++)
            {
                System.arraycopy(palette.table, line * colors, palette.dense, (line * density + copy) * colors, colors);
            }
        }
        store.update(palette.handle);
    }

    @Override
    public int create(int width, int height, int[] argb)
    {
        return store.create(width, height, argb);
    }

    @Override
    public int createIndexMap(int x, int y, int width, int height, int colors, byte[] slots)
    {
        return store.createIndexMap(x, y, width, height, colors, slots);
    }

    @Override
    public int createLinePalette(int colors, int lines, int[] rgb)
    {
        final int[] dense = new int[colors * lines * DENSEST];
        final int handle = store.createLinePalette(colors, lines * DENSEST, dense);
        final Palette palette = new Palette(handle, colors, lines, rgb, dense);
        palettes.add(palette);
        write(palette);
        return handle;
    }

    @Override
    public void update(int linePalette)
    {
        for (int i = 0; i < palettes.size(); i++)
        {
            if (palettes.get(i).handle == linePalette)
            {
                write(palettes.get(i));
                return;
            }
        }
        store.update(linePalette);
    }

    @Override
    public void prepare(int texture)
    {
        store.prepare(texture);
    }

    @Override
    public void release(int texture)
    {
        palettes.removeIf(palette -> palette.handle == texture);
        store.release(texture);
    }

    /**
     * A line palette alive.
     */
    private static final class Palette
    {
        /** The handle of the renderer. */
        private final int handle;
        /** The colours of a line. */
        private final int colors;
        /** The lines of the picture. */
        private final int lines;
        /** The colours by line of the picture, written by the game. */
        private final int[] table;
        /** The colours by line of the frame, read by the renderer. */
        private final int[] dense;

        /**
         * Create the palette.
         * 
         * @param handle The handle of the renderer.
         * @param colors The colours of a line.
         * @param lines The lines of the picture.
         * @param table The colours by line of the picture.
         * @param dense The colours by line of the frame.
         */
        private Palette(int handle, int colors, int lines, int[] table, int[] dense)
        {
            super();

            this.handle = handle;
            this.colors = colors;
            this.lines = lines;
            this.table = table;
            this.dense = dense;
        }
    }
}
