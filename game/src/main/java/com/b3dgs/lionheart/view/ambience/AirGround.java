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
import com.b3dgs.lionengine.Values;
import com.b3dgs.lionengine.physics.TileSides;
import com.b3dgs.lionengine.tilemap.TileCollision;
import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionengine.tilemap.Tileset;
import com.b3dgs.lionheart.core.Scale;

/**
 * The ground of the level under what falls in the {@link Air}.
 */
final class AirGround
{
    /** The tile without any pixel, that the levels of the original have where the sky is seen. */
    private static final int CLEAR = 0;

    /**
     * Get the ground in the tile of a place.
     * 
     * @param air The air.
     * @param x The column in the air.
     * @param y The line in the air, y downwards.
     * @return The line of the ground in the air, {@link Double#POSITIVE_INFINITY} without ground in the tile.
     */
    static double getGround(Air air, double x, double y)
    {
        final TileMap map = air.getMap();
        final double column = Scale.toMeters(air.getLevelX(x));
        final int tx = (int) Math.floor(column);
        final int ty = (int) Math.floor(Scale.toMeters(air.getLevelY(y)));
        if (!isGround(map, tx, ty))
        {
            return Double.POSITIVE_INFINITY;
        }
        final Tileset tileset = map.getTileset();
        final int tile = map.get(tx, ty);
        double height = 1.0;
        if (tileset.getCollision(tile) == TileCollision.SLOPE)
        {
            height = Values.lerp(tileset.getSlopeLeft(tile), tileset.getSlopeRight(tile), column - tx);
        }
        return y + air.getLevelY(y) - Scale.toPixels(ty + height);
    }

    /**
     * Tell if a place is in a tile of the ground.
     * 
     * @param air The air.
     * @param x The column in the air.
     * @param y The line in the air, y downwards.
     * @return {@code true} if it is.
     */
    static boolean isGround(Air air, double x, double y)
    {
        final int tx = (int) Math.floor(Scale.toMeters(air.getLevelX(x)));
        final int ty = (int) Math.floor(Scale.toMeters(air.getLevelY(y)));
        return isGround(air.getMap(), tx, ty);
    }

    /**
     * Tell if a tile has a ground.
     * 
     * @param map The tiles.
     * @param tx The column of the tile.
     * @param ty The row of the tile, from the bottom.
     * @return {@code true} if something can stand on it.
     */
    static boolean isGround(TileMap map, int tx, int ty)
    {
        final boolean inside = Math.clamp(tx, 0, map.getWidth() - 1) == tx
                               && Math.clamp(ty, 0, map.getHeight() - 1) == ty;
        if (!inside || map.isEmpty(tx, ty))
        {
            return false;
        }
        final Tileset tileset = map.getTileset();
        final int tile = map.get(tx, ty);
        final boolean flat = (tileset.getSides(tile) & TileSides.TOP) != 0;
        return flat || tileset.getCollision(tile) != TileCollision.EMPTY;
    }

    /**
     * Get the ground that something meets when it falls: the top of a tile, not the side of one nor a tile under
     * another one.
     * 
     * @param air The air.
     * @param x The column in the air.
     * @param from The line in the air before, y downwards.
     * @param to The line now, less than a tile under it.
     * @return The line of the ground, from {@code from} to {@code to} excluded,
     *         {@link Double#POSITIVE_INFINITY} for none.
     */
    static double getCrossed(Air air, double x, double from, double to)
    {
        double ground = getGround(air, x, from);
        if (ground < from)
        {
            return Double.POSITIVE_INFINITY;
        }
        if (ground >= to)
        {
            ground = getGround(air, x, to);
        }
        return ground >= from && ground < to ? ground : Double.POSITIVE_INFINITY;
    }

    /**
     * Choose a ground of a column, any of them as often.
     * 
     * @param air The air.
     * @param random The source of the choice.
     * @param x The column in the air.
     * @param top The first line where it may be.
     * @param bottom The line where it may not be any more.
     * @return The line of the ground in the air, {@link Double#POSITIVE_INFINITY} for none.
     */
    static double choose(Air air, RandomSource random, double x, double top, double bottom)
    {
        double chosen = Double.POSITIVE_INFINITY;
        int count = 0;
        for (double line = top; line < bottom + Scale.PIXELS_PER_METER; line += Scale.PIXELS_PER_METER)
        {
            final double ground = getGround(air, x, line);
            if (ground >= top
                && ground < bottom
                && !isGround(air, x, line - Scale.PIXELS_PER_METER))
            {
                count++;
                if (random.nextInt(count) == 0)
                {
                    chosen = ground;
                }
            }
        }
        return chosen;
    }

    /**
     * Tell if a place is in no tile, in the clear one, or out of the level.
     * 
     * @param air The air.
     * @param x The column in the air.
     * @param y The line in the air, y downwards.
     * @return {@code true} if only the sky is there.
     */
    static boolean isSky(Air air, double x, double y)
    {
        final TileMap map = air.getMap();
        final int tx = (int) Math.floor(Scale.toMeters(air.getLevelX(x)));
        final int ty = (int) Math.floor(Scale.toMeters(air.getLevelY(y)));
        return Math.clamp(tx, 0, map.getWidth() - 1) != tx
               || Math.clamp(ty, 0, map.getHeight() - 1) != ty
               || map.isEmpty(tx, ty)
               || map.get(tx, ty) == CLEAR;
    }

    /**
     * Tell if a column of the level is blank, out of the map or with clear tiles alone: the edge of a map that the
     * original never shows, where its water is not seen either.
     * 
     * @param air The air.
     * @param x The column in the air.
     * @return {@code true} if nothing is drawn there.
     */
    static boolean isBlank(Air air, double x)
    {
        final TileMap map = air.getMap();
        final int tx = (int) Math.floor(air.getLevelX(x) / Scale.TILE_PIXELS);
        final boolean inside = tx >= 0 && tx < map.getWidth();
        boolean blank = true;
        for (int ty = 0; inside && ty < map.getHeight() && blank; ty++)
        {
            blank = map.isEmpty(tx, ty) || map.get(tx, ty) == CLEAR;
        }
        return blank;
    }

    /**
     * No instance.
     */
    private AirGround()
    {
        throw new UnsupportedOperationException();
    }
}
