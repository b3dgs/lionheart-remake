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

import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionheart.core.Scale;

/**
 * What finds the places of a level where a drop of water can hang, once in its tiles when it is loaded
 * (docs/remake/themes.md, "Drops"). A place is under a solid tile, over a free way down to a ground or to the bottom of
 * the level. The stones are often drawn lower than their solid edge: a place is then at the lowest light pixels
 * drawn under it, the tips of the stones. Where nothing solid is over a ground, the tips are those of what hangs from
 * the top of the level. The first pixel of a drop is under the height of its place.
 */
final class Ceilings
{
    /** Most lines from a solid edge to the tip of its stones. */
    static final int DEPTH = 24;
    /** Dark lines under a tip. */
    static final int DARK = 12;
    /** Columns on each side in which only the lowest pixel is a tip. */
    private static final int TIP = 2;
    /** Columns on each side of a tip in which a drop does not hang from the solid edge. */
    private static final int ASIDE = 16;

    /**
     * Keep the places found where a drop hangs.
     * 
     * @param starts The index of the first place found in each column, and the number of places found.
     * @param lines The line of each place found, from the top of the level.
     * @param tips {@code true} for a tip, {@code false} for a solid edge.
     * @param bottom The height of the level, pixels.
     * @return The places.
     */
    private static Places keep(int[] starts, int[] lines, boolean[] tips, int bottom)
    {
        final int[] first = new int[starts.length];
        final int[] heights = new int[lines.length];
        final int[] columns = new int[lines.length];
        int count = 0;
        for (int x = 0; x < starts.length - 1; x++)
        {
            first[x] = count;
            for (int i = starts[x]; i < starts[x + 1]; i++)
            {
                if (tips[i] ? isLowest(starts, lines, tips, x, i) : !isAside(starts, lines, tips, x, i))
                {
                    heights[count] = bottom - lines[i];
                    columns[count] = x;
                    count++;
                }
            }
        }
        first[starts.length - 1] = count;
        return new Places(first, Arrays.copyOf(heights, count), Arrays.copyOf(columns, count));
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
    static Places of(TileMap map)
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
        return keep(starts, finder.getLines(), finder.getTips(), map.getHeight() * Scale.TILE_PIXELS);
    }

    /**
     * No instance.
     */
    private Ceilings()
    {
        throw new UnsupportedOperationException();
    }
}
