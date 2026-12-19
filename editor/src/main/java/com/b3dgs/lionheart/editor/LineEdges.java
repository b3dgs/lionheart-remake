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
package com.b3dgs.lionheart.editor;

import java.io.IOException;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.tilemap.TileAdjacency;
import com.b3dgs.lionengine.tilemap.TileClasses;
import com.b3dgs.lionengine.tilemap.TileOrientation;

/**
 * The pixels of the touching edges of two tiles (batch F9, idea 7 of docs/editor.md): the distance of a pair of values
 * side by side (the right column of pixels of the left one against the left column of the right one) or one over the
 * other (the top row of the lower one against the bottom row of the upper one) is the mean of the distances of the
 * touching pixel pairs: the RGB distance over its largest value for two opaque pixels, {@code 0} for two transparent
 * ones, {@code 1} for a transparent one against an opaque one. A pair is accepted by its edges when its distance is at
 * most the threshold of its direction, learnt from the pairs seen in the maps: the least distance that accepts the
 * {@link #QUANTILE} share of the distinct pairs seen.
 */
public final class LineEdges
{
    /** Share of the distinct seen pairs accepted by the threshold (batch F9, measured: docs/editor.md). */
    public static final double QUANTILE = 0.96;
    /** An alpha under this one is transparent. */
    private static final int ALPHA = 0x80;
    /** Bits of a component. */
    private static final int BYTE = 0xFF;
    /** Shift of the red component. */
    private static final int RED = 16;
    /** Shift of the green component. */
    private static final int GREEN = 8;
    /** Shift of the alpha component. */
    private static final int ALPHA_SHIFT = 24;
    /** Largest RGB distance. */
    private static final double MAX_RGB = Math.sqrt(3.0 * BYTE * BYTE);
    /** Index of the left column of pixels. */
    private static final int LEFT = 0;
    /** Index of the right column of pixels. */
    private static final int RIGHT = 1;
    /** Index of the bottom row of pixels. */
    private static final int BOTTOM = 2;
    /** Index of the top row of pixels. */
    private static final int TOP = 3;
    /** Count of edges. */
    private static final int EDGES = 4;
    /** Mask of an int as a long. */
    private static final long INT_MASK = 0xFFFF_FFFFL;

    /**
     * Read the edges of the tiles of a tileset and learn the thresholds from its pairs seen.
     * 
     * @param resources The resources.
     * @param tileset The tileset.
     * @param adjacency The pairs seen in the maps of that tileset.
     * @param quantile The share of the distinct seen pairs accepted, in {@code [0, 1]}.
     * @return The edges.
     * @throws IOException If the tileset cannot be read.
     */
    public static LineEdges read(Resources resources, ResourceKey tileset, TileAdjacency adjacency, double quantile)
            throws IOException
    {
        final BrushPictures.Sheet sheet = BrushPictures.sheet(resources, tileset);
        return learn(sheet.tiles(), sheet.cell(), sheet.columns(), adjacency, quantile);
    }

    /**
     * Learn the thresholds of a picture of tiles from the pairs seen.
     * 
     * @param tiles The picture of the tiles.
     * @param cell The size of a cell in pixels.
     * @param columns The cells in a row of the picture.
     * @param adjacency The pairs seen.
     * @param quantile The share of the distinct seen pairs accepted, in {@code [0, 1]}.
     * @return The edges.
     */
    public static LineEdges learn(PixelBuffer tiles, int cell, int columns, TileAdjacency adjacency, double quantile)
    {
        final LineEdges edges = new LineEdges(tiles, cell, columns, 0.0, 0.0);
        final double[] thresholds = new double[2];
        for (final int direction : new int[]
        {
            TileAdjacency.HORIZONTAL, TileAdjacency.VERTICAL
        })
        {
            final int count = adjacency.getPairs(direction);
            final double[] distances = new double[count];
            final int[] counts = new int[count];
            for (int i = 0; i < count; i++)
            {
                distances[i] = edges.distance(direction,
                                              adjacency.getPairFirst(direction, i),
                                              adjacency.getPairSecond(direction, i));
                counts[i] = adjacency.getPairCount(direction, i);
            }
            thresholds[direction == TileAdjacency.HORIZONTAL ? 0 : 1] = threshold(distances, counts, quantile);
        }
        return new LineEdges(tiles, cell, columns, thresholds[0], thresholds[1]);
    }

    /**
     * Get the least distance that accepts a share of the pairs seen, each pair counted as many times as it was seen.
     * 
     * @param distances The distances of the pairs, in any order (not changed).
     * @param counts The times each pair was seen, at least 1, as many as the distances.
     * @param quantile The share accepted, in {@code [0, 1]}.
     * @return The threshold, {@code 0} for no pair.
     * @throws IllegalArgumentException If the share is outside {@code [0, 1]}, or the counts do not match.
     */
    public static double threshold(double[] distances, int[] counts, double quantile)
    {
        if (!(quantile >= 0.0 && quantile <= 1.0))
        {
            throw new IllegalArgumentException("Share outside [0, 1]: " + quantile);
        }
        if (counts.length != distances.length)
        {
            throw new IllegalArgumentException("Counts do not match the distances");
        }
        final Integer[] order = new Integer[distances.length];
        long total = 0L;
        for (int i = 0; i < order.length; i++)
        {
            if (counts[i] < 1)
            {
                throw new IllegalArgumentException("Count under 1: " + counts[i]);
            }
            order[i] = Integer.valueOf(i);
            total += counts[i];
        }
        Arrays.sort(order, Comparator.comparingDouble(i -> distances[i.intValue()]));
        final long accepted = Math.max(1L, (long) Math.ceil(quantile * total));
        long sum = 0L;
        for (final Integer index : order)
        {
            sum += counts[index.intValue()];
            if (sum >= accepted)
            {
                return distances[index.intValue()];
            }
        }
        return 0.0;
    }

    /** The picture of the tiles. */
    private final PixelBuffer tiles;
    /** The size of a cell in pixels. */
    private final int cell;
    /** The cells in a row of the picture. */
    private final int columns;
    /** The threshold of the pairs side by side. */
    private final double horizontal;
    /** The threshold of the pairs one over the other. */
    private final double vertical;
    /** The edges of the values read, by value. */
    private final Map<Integer, int[][]> read = new HashMap<>();
    /** The pairs judged, by direction and pair. */
    private final Map<Long, Boolean> judged = new HashMap<>();

    /**
     * Create the edges of a picture of tiles with given thresholds.
     * 
     * @param tiles The picture of the tiles.
     * @param cell The size of a cell in pixels.
     * @param columns The cells in a row of the picture.
     * @param horizontal The threshold of the pairs side by side.
     * @param vertical The threshold of the pairs one over the other.
     * @throws IllegalArgumentException If the cell or the columns are not positive.
     */
    public LineEdges(PixelBuffer tiles, int cell, int columns, double horizontal, double vertical)
    {
        if (cell < 1 || columns < 1)
        {
            throw new IllegalArgumentException("Cell and columns must be positive");
        }
        this.tiles = tiles;
        this.cell = cell;
        this.columns = columns;
        this.horizontal = horizontal;
        this.vertical = vertical;
    }

    /**
     * Get the threshold of a direction.
     * 
     * @param direction {@link TileAdjacency#HORIZONTAL} or {@link TileAdjacency#VERTICAL}.
     * @return The threshold.
     */
    public double getThreshold(int direction)
    {
        return direction == TileAdjacency.HORIZONTAL ? horizontal : vertical;
    }

    /**
     * Tell if a pair is accepted by its edges.
     * 
     * @param direction {@link TileAdjacency#HORIZONTAL} (left then right) or {@link TileAdjacency#VERTICAL} (lower
     *            then upper).
     * @param first The first value.
     * @param second The second value.
     * @return {@code true} if its distance is at most the threshold of the direction.
     */
    public boolean accepts(int direction, int first, int second)
    {
        final long key = ((long) first << Integer.SIZE ^ second & INT_MASK) * 2 + direction;
        return judged.computeIfAbsent(Long.valueOf(key),
                                      k -> Boolean.valueOf(distance(direction, first, second)
                                                           <= getThreshold(direction)))
                     .booleanValue();
    }

    /**
     * Get the distance of the touching edges of a pair.
     * 
     * @param direction {@link TileAdjacency#HORIZONTAL} (left then right) or {@link TileAdjacency#VERTICAL} (lower
     *            then upper).
     * @param first The first value, {@link TileClasses#EMPTY_VALUE} transparent.
     * @param second The second value, {@link TileClasses#EMPTY_VALUE} transparent.
     * @return The mean distance of the touching pixels, in {@code [0, 1]}.
     */
    public double distance(int direction, int first, int second)
    {
        final int[] a;
        final int[] b;
        if (direction == TileAdjacency.HORIZONTAL)
        {
            a = edges(first)[RIGHT];
            b = edges(second)[LEFT];
        }
        else
        {
            a = edges(first)[TOP];
            b = edges(second)[BOTTOM];
        }
        double sum = 0.0;
        for (int i = 0; i < cell; i++)
        {
            sum += distance(a[i], b[i]);
        }
        return sum / cell;
    }

    /**
     * Get the distance of two pixels.
     * 
     * @param a The first pixel, ARGB.
     * @param b The second pixel, ARGB.
     * @return {@code 0} for two transparent pixels, {@code 1} for one, else the RGB distance over its largest value.
     */
    static double distance(int a, int b)
    {
        final boolean clearA = (a >>> ALPHA_SHIFT) < ALPHA;
        final boolean clearB = (b >>> ALPHA_SHIFT) < ALPHA;
        if (clearA || clearB)
        {
            return clearA == clearB ? 0.0 : 1.0;
        }
        final int red = (a >> RED & BYTE) - (b >> RED & BYTE);
        final int green = (a >> GREEN & BYTE) - (b >> GREEN & BYTE);
        final int blue = (a & BYTE) - (b & BYTE);
        return Math.sqrt((double) red * red + green * green + blue * blue) / MAX_RGB;
    }

    /**
     * Get the four edges of a value: left and right columns from the top, bottom and top rows from the left.
     * 
     * @param value The value.
     * @return The edges.
     */
    private int[][] edges(int value)
    {
        return read.computeIfAbsent(Integer.valueOf(value), key ->
        {
            final int[][] edges = new int[EDGES][cell];
            if (value != TileClasses.EMPTY_VALUE)
            {
                for (int i = 0; i < cell; i++)
                {
                    edges[LEFT][i] = pixel(value, 0, i);
                    edges[RIGHT][i] = pixel(value, cell - 1, i);
                    edges[BOTTOM][i] = pixel(value, i, cell - 1);
                    edges[TOP][i] = pixel(value, i, 0);
                }
            }
            return edges;
        });
    }

    /**
     * Get a pixel of a value as it is drawn, its orientation applied (the diagonal flip first, in the rows of the
     * picture).
     * 
     * @param value The value.
     * @param x The column in the cell, from the left.
     * @param y The row in the cell, from the top.
     * @return The pixel, ARGB.
     */
    private int pixel(int value, int x, int y)
    {
        final int tile = TileClasses.tileOf(value);
        final int orientation = TileClasses.orientationOf(value);
        int sx = (orientation & TileOrientation.FLIP_HORIZONTAL) != 0 ? cell - 1 - x : x;
        int sy = (orientation & TileOrientation.FLIP_VERTICAL) != 0 ? cell - 1 - y : y;
        if ((orientation & TileOrientation.FLIP_DIAGONAL) != 0)
        {
            final int swap = sx;
            sx = sy;
            sy = swap;
        }
        return tiles.getPixel(tile % columns * cell + sx, tile / columns * cell + sy);
    }
}
