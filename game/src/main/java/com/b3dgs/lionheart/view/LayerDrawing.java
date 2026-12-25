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

import java.util.List;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionheart.theme.ThemeBand;
import com.b3dgs.lionheart.theme.ThemeLayer;
import com.b3dgs.lionheart.theme.ThemeLayers;
import com.b3dgs.lionheart.theme.ThemePlace;

/**
 * The drawing of the layers of a theme in the view of a player: those of the two playfields, the bands of clouds, the
 * foreground and the mount of the ride (docs/reference/specs/camera-display.md, "Layers, from front to back").
 */
final class LayerDrawing
{
    /**
     * Height of the lower part of the mount at the offset 0, lines: {@code s} = 42 - offset, 41 to 46 (copper.md,
     * "Parallax of the ride"). The table of the lines is not in the specs: inferred from its range and the offsets of
     * the mount (hero.md, "Ride, world 5"), TO BE DEFINED by a frame of the original.
     */
    static final int MOUNT_LOWER = 42;
    /**
     * Columns from {@code heroX} of the original to the middle of the hero (collisions.md, "Constants and tables":
     * {@code heroX + 16}).
     */
    private static final int HERO_MIDDLE = 16;

    /** The layers of the theme, {@code null} if none. */
    private final ThemeLayers layers;
    /** The view. */
    private final PlayerView view;
    /** The lines of the picture. */
    private final Copper copper;
    /** The counters of the layers. */
    private final LayerCounters counters;
    /** Picture of each layer, a pixel for a plain colour. */
    private final IndexedPicture[] pictures;
    /** Line palette of the second playfield. */
    private final int palette;
    /** The opacity of the layers drawn. */
    private float opacity = 1.0F;

    /**
     * Create the drawing of the layers.
     * 
     * @param layers The layers of the theme, {@code null} if none.
     * @param view The view of the player.
     * @param copper The lines of the picture.
     * @param counters The counters of the layers.
     * @param pictures The picture of each layer.
     * @param palette The line palette of the second playfield.
     */
    LayerDrawing(ThemeLayers layers,
                 PlayerView view,
                 Copper copper,
                 LayerCounters counters,
                 IndexedPicture[] pictures,
                 int palette)
    {
        super();

        this.layers = layers;
        this.view = view;
        this.copper = copper;
        this.counters = counters;
        this.pictures = pictures;
        this.palette = palette;
    }

    /**
     * Draw the layers, from the farthest.
     * 
     * @param commands The buffer.
     * @param backgroundEnd The line of the view where the second playfield stops.
     * @param shown The opacity of each layer, 1 for the layers of the only theme shown.
     */
    void render(CommandBuffer commands, int backgroundEnd, float shown)
    {
        opacity = shown;
        if (layers == null)
        {
            return;
        }
        final List<ThemeLayer> list = layers.list();
        final int shiftY = copper.getShiftY();
        for (int i = 0; i < list.size(); i++)
        {
            final ThemeLayer layer = list.get(i);
            if (layer.playfield() != 0)
            {
                renderLayerOf(commands, layer, i, backgroundEnd, shiftY);
            }
        }
    }

    /**
     * Draw one layer of a playfield.
     * 
     * @param commands The buffer.
     * @param layer The layer.
     * @param i The index of the layer.
     * @param backgroundEnd The line of the view where the second playfield stops.
     * @param shiftY The vertical shift of the copper.
     */
    private void renderLayerOf(CommandBuffer commands, ThemeLayer layer, int i, int backgroundEnd, int shiftY)
    {
        final int depth = getDepth(layer);
        final int end = depth == StagePicture.LAYER_BACKGROUND ? backgroundEnd : view.getHeight();
        final int first = Math.max(0, copper.getFirst(i) + shiftY);
        final int last = Math.min(end, copper.getEnd(i) + shiftY);
        if (layer.image() == null)
        {
            if (last > first)
            {
                final int lines = last - first;
                commands.add(pictures[i].texture(), 0, 0, 1, 1)
                        .position(0, (float) first)
                        .scale((float) view.getDrawnWidth(), (float) lines)
                        .alpha(opacity)
                        .layer(depth);
            }
        }
        else
        {
            if (layer.bands().isEmpty())
            {
                renderLayer(commands, i, first, last, depth);
            }
            else
            {
                renderBands(commands, i, end, depth);
            }
        }
    }

    /**
     * Draw the mount of the ride, the sprites of the layers of the playfield 0 (copper.md, "Parallax of the ride"),
     * on the layer of the hero: the part of each picture of the mount, placed from the hero by its {@code follow},
     * from the line of its layer minus the height {@code s} of the lower part ({@link #MOUNT_LOWER} minus the offset
     * of the mount), {@code s} lines at most. Call it from the hook before the hero.
     * 
     * @param commands The buffer of the frame, with the viewport of the view.
     * @param heroColumn The column of the view of the middle of the hero.
     * @param mount The picture of the mount, 0 to 13.
     * @param offset The vertical offset of the mount, pixels, y downwards.
     */
    void renderMount(CommandBuffer commands, int heroColumn, int mount, int offset)
    {
        if (layers == null)
        {
            return;
        }
        final int lower = MOUNT_LOWER - offset;
        final List<ThemeLayer> list = layers.list();
        for (int i = 0; i < list.size(); i++)
        {
            final ThemeLayer layer = list.get(i);
            final IndexedPicture image = pictures[i];
            if (layer.playfield() == 0 && layer.frames() > 0 && layer.image() != null)
            {
                final int width = image.width() / layer.frames();
                final int rows = Math.min(image.height(), lower);
                final int line = copper.getFirst(i) + copper.getShiftY() - lower;
                final int left = heroColumn + view.getGuardLeft() - HERO_MIDDLE + layer.follow();
                commands.add(image.texture(), Math.floorMod(mount, layer.frames()) * width, 0, width, rows)
                        .position((float) left, (float) line)
                        .layer(StagePicture.LAYER_HERO);
            }
        }
    }

    /**
     * Tell whether the stage has a mount to draw: a layer of sprites with pictures (the ride).
     * 
     * @return {@code true} if a mount is drawn by {@link #renderMount(CommandBuffer, int, int, int)}.
     */
    boolean hasMount()
    {
        boolean found = false;
        if (layers != null)
        {
            for (final ThemeLayer layer : layers.list())
            {
                found |= layer.playfield() == 0 && layer.frames() > 0;
            }
        }
        return found;
    }

    /**
     * Get the layer of the frame where a layer of the theme is drawn.
     * 
     * @param layer The layer of the theme.
     * @return The layer of the frame.
     */
    private static int getDepth(ThemeLayer layer)
    {
        if (ThemePlace.RIDE_FOREGROUND.equals(layer.place().anchor()))
        {
            return StagePicture.LAYER_FOREGROUND;
        }
        return layer.playfield() == ThemeLayer.BACKGROUND ? StagePicture.LAYER_BACKGROUND : StagePicture.LAYER_TILES;
    }

    /**
     * Draw a layer moved by its scroll.
     * 
     * @param commands The buffer.
     * @param index The index of the layer.
     * @param first The first line of the view.
     * @param last The line of the view after the last one.
     * @param depth The layer of the frame.
     */
    private void renderLayer(CommandBuffer commands, int index, int first, int last, int depth)
    {
        final ThemeLayer layer = layers.list().get(index);
        final IndexedPicture image = pictures[index];
        final int shiftY = copper.getShiftY();
        final int x = layer.scroll().position(copper.getLayersX()) + layer.scroll().origin();
        final int rowFirst;
        if (layer.place().bottom())
        {
            rowFirst = getBottomRow(image.height(), copper.getEnd(index) + shiftY - first);
        }
        else
        {
            rowFirst = first - (copper.getFirst(index) + shiftY);
        }
        final int start = Math.max(first, first - rowFirst);
        final int stop = Math.min(last, first - rowFirst + image.height());
        if (stop > start)
        {
            renderRows(commands,
                       image,
                       x,
                       getLayerRepeat(image.width(), layer.scroll().wrap()),
                       rowFirst + start - first,
                       start,
                       stop - start,
                       depth);
        }
    }

    /**
     * Get the columns after which the picture of a layer repeats across the view: the largest multiple of the wrap of
     * its scroll that the picture holds, or its width without wrap. The original only reads the columns from the
     * scroll ({@code 0} to {@code wrap - 1}, plus the origin) to the 280th after it: a picture wider than that but not
     * a multiple of its wrap (the mountains of 4-1: 576 for a wrap of 256) is repeated by whole periods, so that a
     * wider view shows no seam.
     * 
     * @param width The width of the picture.
     * @param wrap The wrap of the scroll of the layer, 0 for none.
     * @return The columns of the repetition, from 1 to the width.
     */
    static int getLayerRepeat(int width, int wrap)
    {
        return wrap > 0 && wrap <= width ? width - width % wrap : width;
    }

    /**
     * Get the row of a picture aligned on the bottom of its lines shown on their first line: the bottom of the
     * picture always on the last line (owner: a sky is anchored on its bottom, so that the view is the one of the
     * original at the bottom of the map, where the play mostly is). When the lines are more than the rows of the
     * picture (the stars of 4-1 with the horizon at its highest in a taller view), the row is negative: the lines above
     * the picture show the colour of the sky behind it.
     * 
     * @param height The rows of the picture.
     * @param lines The lines from the first line of the layer to the line after its last one.
     * @return The row of the picture on the first line, negative above its top.
     */
    static int getBottomRow(int height, int lines)
    {
        return height - lines;
    }

    /**
     * Draw the bands of clouds, stacked upward from the first line of the layer.
     * 
     * @param commands The buffer.
     * @param index The index of the layer.
     * @param end The line of the view where the layer stops.
     * @param depth The layer of the frame.
     */
    private void renderBands(CommandBuffer commands, int index, int end, int depth)
    {
        final ThemeLayer layer = layers.list().get(index);
        final IndexedPicture image = pictures[index];
        int bottom = copper.getEnd(index) + copper.getShiftY();
        for (int j = 0; j < layer.bands().size(); j++)
        {
            final ThemeBand band = layer.bands().get(j);
            final int bandTop = bottom - band.lines();
            final int start = Math.max(0, bandTop);
            final int stop = Math.min(end, bottom);
            if (stop > start)
            {
                final int x = counters.getBand(index, j) + band.origin();
                renderWrapped(commands,
                              image,
                              Math.floorMod(x - getDrawnShiftX(), band.wrap()),
                              band.wrap(),
                              band.row() + start - bandTop,
                              start,
                              stop - start,
                              depth);
            }
            bottom = bandTop;
        }
    }

    /**
     * Draw rows of a picture across the view, repeated by whole periods of its scroll.
     * 
     * @param commands The buffer.
     * @param image The picture.
     * @param x The column of the picture at the column 0 of the picture of the original.
     * @param repeat The columns after which the picture repeats ({@link #getLayerRepeat(int, int)}).
     * @param row The first row of the picture.
     * @param line The first line of the view.
     * @param rows The number of rows.
     * @param depth The layer of the frame.
     */
    private void renderRows(CommandBuffer commands,
                            IndexedPicture image,
                            int x,
                            int repeat,
                            int row,
                            int line,
                            int rows,
                            int depth)
    {
        renderWrapped(commands,
                      image,
                      Math.floorMod(x - getDrawnShiftX(), repeat),
                      repeat,
                      row,
                      line,
                      rows,
                      depth);
    }

    /**
     * Draw rows of the first columns of a picture across the view, repeated by a width.
     * 
     * @param commands The buffer.
     * @param image The picture.
     * @param start The column of the picture at the column 0 of the drawing, from 0 to the wrap excluded.
     * @param wrap The columns repeated.
     * @param row The first row of the picture.
     * @param line The first line of the view.
     * @param rows The number of rows.
     * @param depth The layer of the frame.
     */
    private void renderWrapped(CommandBuffer commands,
                               IndexedPicture image,
                               int start,
                               int wrap,
                               int row,
                               int line,
                               int rows,
                               int depth)
    {
        final int width = view.getDrawnWidth();
        int column = 0;
        int source = start;
        while (column < width)
        {
            final int length = Math.min(wrap - source, width - column);
            commands.add(image.texture(), source, row, length, rows)
                    .position((float) column, (float) line)
                    .alpha(opacity)
                    .layer(depth);
            if (image.indexMap() != 0)
            {
                commands.raster(image.indexMap(), palette);
            }
            column += length;
            source = 0;
        }
    }

    /**
     * Get the columns of the drawing left of the picture of the original: those of the view
     * ({@link Copper#getShiftX()}) and its guard columns.
     * 
     * @return The columns.
     */
    private int getDrawnShiftX()
    {
        return copper.getShiftX() + view.getGuardLeft();
    }
}
