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
 * What finds the grounds of a level over which the fireflies wander, once in its tiles when it is loaded
 * (docs/remake/themes.md, "Fireflies"): the top of each solid part of each column, and the ground of the ride where a
 * column has nothing solid lower, as in the whole forest of world 5, whose tiles have no collision.
 */
final class Floors
{
    /** Height of the ground of the ride over the bottom of the level, pixels ({@code Heroes.RIDE_GROUND}). */
    static final int RIDE = 80;

    /**
     * Find the grounds of a level.
     * 
     * @param map Its tiles.
     * @return The places, their heights being those of the grounds.
     */
    static Places of(TileMap map)
    {
        final int width = map.getWidth() * Scale.TILE_PIXELS;
        final int[] first = new int[width + 1];
        final int most = width * (map.getHeight() + 1);
        final int[] heights = new int[most];
        final int[] columns = new int[most];
        int count = 0;
        for (int x = 0; x < width; x++)
        {
            first[x] = count;
            final int tx = x / Scale.TILE_PIXELS;
            if (!hasLowGround(map, tx))
            {
                heights[count] = RIDE;
                columns[count] = x;
                count++;
            }
            for (int ty = 0; ty < map.getHeight(); ty++)
            {
                if (AirGround.isGround(map, tx, ty) && !AirGround.isGround(map, tx, ty + 1))
                {
                    heights[count] = (ty + 1) * Scale.TILE_PIXELS;
                    columns[count] = x;
                    count++;
                }
            }
        }
        first[width] = count;
        return new Places(first, Arrays.copyOf(heights, count), Arrays.copyOf(columns, count));
    }

    /**
     * Tell if a column has a ground of its own at the height of the one of the ride or under it.
     * 
     * @param map The tiles.
     * @param tx The column of the tile.
     * @return {@code true} if it has.
     */
    private static boolean hasLowGround(TileMap map, int tx)
    {
        boolean ground = false;
        for (int ty = 0; ty <= RIDE / Scale.TILE_PIXELS; ty++)
        {
            ground = ground || AirGround.isGround(map, tx, ty);
        }
        return ground;
    }

    /**
     * No instance.
     */
    private Floors()
    {
        throw new UnsupportedOperationException();
    }
}
