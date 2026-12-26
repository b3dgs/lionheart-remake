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
    /** Tiles above something that comes where a ground is a roof for it: more than a view. */
    private static final int ROOF = 18;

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
            height = Scale.interpolate(tileset.getSlopeLeft(tile), tileset.getSlopeRight(tile), column - tx);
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
    private static boolean isGround(TileMap map, int tx, int ty)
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
     * Tell if a place is under the water or a roof: in a tile of the ground, or under one of the {@value #ROOF} next
     * ones upwards.
     * 
     * @param air The air.
     * @param x The column in the air.
     * @param y The line in the air, y downwards.
     * @return {@code true} if it is.
     */
    static boolean isSheltered(Air air, double x, double y)
    {
        final int tx = (int) Math.floor(Scale.toMeters(air.getLevelX(x)));
        final int ty = (int) Math.floor(Scale.toMeters(air.getLevelY(y)));
        boolean sheltered = y >= air.getSurface();
        for (int i = 0; i <= ROOF && !sheltered; i++)
        {
            sheltered = isGround(air.getMap(), tx, ty + i);
        }
        return sheltered;
    }

    /**
     * No instance.
     */
    private AirGround()
    {
        throw new UnsupportedOperationException();
    }
}
