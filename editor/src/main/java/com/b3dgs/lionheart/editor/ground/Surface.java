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
package com.b3dgs.lionheart.editor.ground;

import com.b3dgs.lionengine.physics.TileSides;
import com.b3dgs.lionengine.tilemap.TileCollision;
import com.b3dgs.lionengine.tilemap.TilesetDefinition;
import com.b3dgs.lionheart.core.Marks;

/**
 * The surface the hero stands on in a cell, by its heights at both sides from the bottom of the cell: 1 and 1 for a
 * floor, 0 and 0.5 for the start of a gentle slope. A cell with the mark {@link Marks#FLOOR} has the surface of its
 * marks, or none, any other the one of its tile.
 * 
 * @param left The height at the left, tiles.
 * @param right The height at the right, tiles.
 */
public record Surface(double left, double right)
{
    /** A floor at the top of the cell. */
    public static final Surface FLOOR = new Surface(1.0, 1.0);
    /** Half a tile. */
    private static final double HALF = 0.5;
    /** The height where the slope of each kind starts: none, half a tile, one, two for a column. */
    private static final double[] FIRSTS =
    {
        1.0, HALF, 1.0, 2.0
    };
    /** What the mark of the half takes from it. */
    private static final double[] HALVES =
    {
        0.0, -HALF, HALF, 1.0
    };
    /** The height a slope of each kind takes. */
    private static final double[] SPANS =
    {
        0.0, HALF, 1.0, 2.0
    };
    /** The slope of half a tile for a column in the marks. */
    private static final int GENTLE = 1;
    /** The slope of a tile for a column in the marks. */
    private static final int EVEN = 2;

    /**
     * Get the surface of a cell.
     * 
     * @param tileset The tiles.
     * @param tile The tile of the cell, below 0 for none.
     * @param own The marks of the cell itself.
     * @return The surface, {@code null} for none.
     */
    public static Surface of(TilesetDefinition tileset, int tile, int own)
    {
        final Surface surface;
        if ((own & Marks.FLOOR) != 0)
        {
            surface = ofMarks(own);
        }
        else if (tile < 0 || tile >= tileset.getTileCount())
        {
            surface = null;
        }
        else if (tileset.getCollision(tile) == TileCollision.SLOPE)
        {
            surface = new Surface(tileset.getSlopeLeft(tile), tileset.getSlopeRight(tile));
        }
        else
        {
            surface = (tileset.getSides(tile) & TileSides.TOP) == 0 ? null : FLOOR;
        }
        return surface;
    }

    /**
     * Get the surface kept by marks, as the game reads them.
     * 
     * @param own The marks.
     * @return The surface, {@code null} for none.
     */
    private static Surface ofMarks(int own)
    {
        final boolean half = (own & Marks.FLOOR_HALF) != 0;
        final int kind = ((own & Marks.FLOOR_SLOPE_LOW) == 0 ? 0 : GENTLE)
                         + ((own & Marks.FLOOR_SLOPE_HIGH) == 0 ? 0 : EVEN);
        final double first = FIRSTS[kind] - (half ? HALVES[kind] : 0.0);
        final double span = SPANS[kind];
        final Surface surface;
        if (kind == 0)
        {
            surface = half ? FLOOR : null;
        }
        else if ((own & Marks.FLOOR_TO_LEFT) == 0)
        {
            surface = new Surface(first, first - span);
        }
        else
        {
            surface = new Surface(first - span, first);
        }
        return surface;
    }

    /**
     * Tell whether the surface is flat.
     * 
     * @return {@code true} for a floor.
     */
    public boolean isFlat()
    {
        return Double.compare(left, right) == 0;
    }
}
