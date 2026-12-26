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
package com.b3dgs.lionheart.view.ambience;

import java.util.Arrays;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionheart.core.Scale;

/**
 * The places of a level where a drop of water can hang, read once from its tiles when it is loaded
 * (docs/remake/themes.md, "Drops"). A place is under a solid tile, over a free way down to a ground or to the bottom of
 * the level. The stones are often drawn lower than their solid edge: a place is then at the lowest light pixels
 * drawn under it, the tips of the stones. Where nothing solid is over a ground, the tips are those of what hangs from
 * the top of the level.
 */
public final class Ceilings
{
    /** No place at all: an ambience without drops. */
    public static final Ceilings NONE = new Ceilings(new int[1], new int[0], new boolean[0], 0);
    /** Most lines from a solid edge to the tip of its stones. */
    static final int DEPTH = 24;
    /** Dark lines under a tip. */
    static final int DARK = 12;
    /** Columns on each side in which only the lowest pixel is a tip. */
    private static final int TIP = 2;
    /** Columns on each side of a tip in which a drop does not hang from the solid edge. */
    private static final int ASIDE = 16;
    /** Tries to find a place at a height. */
    private static final int TRIES = 6;

    /** The index of the first place of each column, and the number of places. */
    private final int[] first;
    /** The height of each place, pixels from the bottom of the level: the first pixel of the drop is under it. */
    private final int[] heights;
    /** The column of each place. */
    private final int[] columns;

    /**
     * Create the places.
     * 
     * @param starts The index of the first place found in each column, and the number of places found.
     * @param lines The line of each place found, from the top of the level.
     * @param tips {@code true} for a tip, {@code false} for a solid edge.
     * @param bottom The height of the level, pixels.
     */
    private Ceilings(int[] starts, int[] lines, boolean[] tips, int bottom)
    {
        super();

        first = new int[starts.length];
        final int[] keptHeights = new int[lines.length];
        final int[] keptColumns = new int[lines.length];
        int count = 0;
        for (int x = 0; x < starts.length - 1; x++)
        {
            first[x] = count;
            for (int i = starts[x]; i < starts[x + 1]; i++)
            {
                if (tips[i] ? isLowest(starts, lines, tips, x, i) : !isAside(starts, lines, tips, x, i))
                {
                    keptHeights[count] = bottom - lines[i];
                    keptColumns[count] = x;
                    count++;
                }
            }
        }
        first[starts.length - 1] = count;
        heights = Arrays.copyOf(keptHeights, count);
        columns = Arrays.copyOf(keptColumns, count);
    }

    /**
     * Tell if a tip is the lowest one around it.
     * 
     * @param starts The index of the first place of each column.
     * @param lines The lines.
     * @param tips The tips.
     * @param x The column of the tip.
     * @param index The index of the tip.
     * @return {@code true} if it is.
     */
    private static boolean isLowest(int[] starts, int[] lines, boolean[] tips, int x, int index)
    {
        boolean lowest = true;
        for (int i = starts[Math.max(0, x - TIP)]; i < starts[Math.min(starts.length - 1, x + TIP + 1)]; i++)
        {
            final int under = lines[i] - lines[index];
            final boolean lower = under == 0 ? i < index : under > 0 && under < DARK;
            lowest = lowest && !(tips[i] && lower);
        }
        return lowest;
    }

    /**
     * Tell if a solid edge has a tip beside it.
     * 
     * @param starts The index of the first place of each column.
     * @param lines The lines.
     * @param tips The tips.
     * @param x The column of the edge.
     * @param index The index of the edge.
     * @return {@code true} if it has.
     */
    private static boolean isAside(int[] starts, int[] lines, boolean[] tips, int x, int index)
    {
        boolean aside = false;
        for (int i = starts[Math.max(0, x - ASIDE)]; i < starts[Math.min(starts.length - 1, x + ASIDE + 1)]; i++)
        {
            aside = aside || tips[i] && Math.abs(lines[i] - lines[index]) <= DEPTH + TIP;
        }
        return aside;
    }

    /**
     * Find the places of a level.
     * 
     * @param map Its tiles.
     * @return The places.
     */
    public static Ceilings of(TileMap map)
    {
        final CeilingFinder finder = new CeilingFinder(map);
        final int width = map.getWidth() * Scale.TILE_PIXELS;
        final int[] starts = new int[width + 1];
        for (int x = 0; x < width; x++)
        {
            starts[x] = finder.getCount();
            finder.find(x);
        }
        starts[width] = finder.getCount();
        return new Ceilings(starts,
                            finder.getLines(),
                            finder.getTips(),
                            map.getHeight() * Scale.TILE_PIXELS);
    }

    /**
     * Choose a place in a part of the level, any of them as often.
     * 
     * @param random The source of the choice.
     * @param left The first column.
     * @param right The column after the last one.
     * @param low The least height, pixels from the bottom of the level.
     * @param high The largest height.
     * @return The index of the place, -1 if none was found.
     */
    int choose(RandomSource random, int left, int right, int low, int high)
    {
        final int last = first.length - 1;
        final int from = first[Math.clamp(left, 0, last)];
        final int count = first[Math.clamp(right, 0, last)] - from;
        for (int i = 0; i < TRIES && count > 0; i++)
        {
            final int index = from + random.nextInt(count);
            if (heights[index] >= low && heights[index] <= high)
            {
                return index;
            }
        }
        return -1;
    }

    /**
     * Tell if a drop can hang at a place.
     * 
     * @param column The column in the level.
     * @param height The height, pixels from the bottom of the level.
     * @return {@code true} if it can.
     */
    boolean isPlace(int column, int height)
    {
        final int last = first.length - 1;
        boolean place = false;
        for (int i = first[Math.clamp(column, 0, last)]; i < first[Math.clamp(column + 1L, 0, last)]; i++)
        {
            place = place || heights[i] == height;
        }
        return place;
    }

    /**
     * Get the number of places.
     * 
     * @return The number.
     */
    int getCount()
    {
        return heights.length;
    }

    /**
     * Get the column of a place.
     * 
     * @param index The index of the place.
     * @return The column in the level.
     */
    int getColumn(int index)
    {
        return columns[index];
    }

    /**
     * Get the height of a place.
     * 
     * @param index The index of the place.
     * @return The height, pixels from the bottom of the level.
     */
    int getHeight(int index)
    {
        return heights[index];
    }
}
