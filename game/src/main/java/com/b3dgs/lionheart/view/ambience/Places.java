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

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionheart.theme.ThemeAmbience;

/**
 * The places of a level where something of an ambience comes from, found once in its tiles when it is loaded: the
 * ceilings of the drops ({@link Ceilings}), the trees of the leaves ({@link Foliage}), the grounds under the fireflies
 * ({@link Floors}). They are sorted by column.
 */
public final class Places
{
    /** No place at all: an ambience that comes from none. */
    public static final Places NONE = new Places(new int[1], new int[0], new int[0]);
    /** Tries to find a place at a height. */
    private static final int TRIES = 6;

    /** The index of the first place of each column, and the number of places. */
    private final int[] first;
    /** The height of each place, pixels from the bottom of the level. */
    private final int[] heights;
    /** The column of each place. */
    private final int[] columns;

    /**
     * Create the places.
     * 
     * @param first The index of the first place of each column, and the number of places. The array is kept.
     * @param heights The height of each place, pixels from the bottom of the level. The array is kept.
     * @param columns The column of each place. The array is kept.
     */
    Places(int[] first, int[] heights, int[] columns)
    {
        super();

        this.first = first;
        this.heights = heights;
        this.columns = columns;
    }

    /**
     * Find the places of an ambience in a level.
     * 
     * @param ambience The ambience.
     * @param map The tiles of the level.
     * @return The places, {@link #NONE} for a kind that comes from none.
     */
    public static Places of(ThemeAmbience ambience, TileMap map)
    {
        return switch (ambience.kind())
        {
            case DROPS -> Ceilings.of(map);
            case LEAVES -> Foliage.of(map);
            case FIREFLIES -> Floors.of(map);
            default -> NONE;
        };
    }

    /**
     * Get the first place of a column or of those after it.
     * 
     * @param column The column, in the level or not.
     * @return The index of the place.
     */
    private int getFirst(int column)
    {
        return first[Math.clamp(column, 0, first.length - 1)];
    }

    /**
     * Choose a place in a part of the level, any of them as often.
     * 
     * @param random The source of the choice.
     * @param left The first column.
     * @param right The column after the last one.
     * @param low The least height, pixels from the bottom of the level.
     * @param high The largest height.
     * @return The index of the place, -1 if none was found in some tries.
     */
    int choose(RandomSource random, int left, int right, int low, int high)
    {
        final int from = getFirst(left);
        final int count = getFirst(right) - from;
        for (int i = 0; i < TRIES && count > 0; i++)
        {
            final int index = from + random.nextInt(count);
            if (isBetween(index, low, high))
            {
                return index;
            }
        }
        return -1;
    }

    /**
     * Count the places of a part of the level.
     * 
     * @param left The first column.
     * @param right The column after the last one.
     * @param low The least height, pixels from the bottom of the level.
     * @param high The largest height.
     * @return Their number.
     */
    int count(int left, int right, int low, int high)
    {
        int count = 0;
        for (int i = getFirst(left); i < getFirst(right); i++)
        {
            count += isBetween(i, low, high) ? 1 : 0;
        }
        return count;
    }

    /**
     * Find a place of a part of the level by its rank there.
     * 
     * @param rank The number of places of this part before it, less than their number.
     * @param left The first column.
     * @param low The least height, pixels from the bottom of the level.
     * @param high The largest height.
     * @return The index of the place.
     */
    int find(int rank, int left, int low, int high)
    {
        int index = getFirst(left);
        int before = isBetween(index, low, high) ? 1 : 0;
        while (before <= rank)
        {
            index++;
            before += isBetween(index, low, high) ? 1 : 0;
        }
        return index;
    }

    /**
     * Tell if a place is between two heights.
     * 
     * @param index The index of the place.
     * @param low The least height.
     * @param high The largest height.
     * @return {@code true} if it is.
     */
    private boolean isBetween(int index, int low, int high)
    {
        return heights[index] >= low && heights[index] <= high;
    }

    /**
     * Tell if there is a place at a column and a height.
     * 
     * @param column The column in the level.
     * @param height The height, pixels from the bottom of the level.
     * @return {@code true} if there is.
     */
    boolean isPlace(int column, int height)
    {
        return count(column, column + 1, height, height) > 0;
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
