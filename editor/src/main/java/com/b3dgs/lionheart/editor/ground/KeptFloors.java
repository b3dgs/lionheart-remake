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

import com.b3dgs.lionengine.editor.swing.GroundSurface;
import com.b3dgs.lionengine.editor.swing.GroundSurfaces;
import com.b3dgs.lionengine.tilemap.TilesetDefinition;
import com.b3dgs.lionheart.core.Marks;

/**
 * The surfaces the hero stands on, by the marks of the cells: a cell with the mark {@link Marks#FLOOR} has the surface
 * of its marks, or none, any other the one of its tile.
 */
public final class KeptFloors implements GroundSurfaces
{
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
     * Create the surfaces.
     */
    public KeptFloors()
    {
        super();
    }

    @Override
    public GroundSurface get(TilesetDefinition tileset, int tile, int marks)
    {
        return (marks & Marks.FLOOR) == 0 ? GroundSurface.of(tileset, tile) : ofMarks(marks);
    }

    /**
     * Get the surface kept by marks, as the game reads them.
     * 
     * @param own The marks.
     * @return The surface, {@code null} for none.
     */
    private static GroundSurface ofMarks(int own)
    {
        final boolean half = (own & Marks.FLOOR_HALF) != 0;
        final int kind = ((own & Marks.FLOOR_SLOPE_LOW) == 0 ? 0 : GENTLE)
                         + ((own & Marks.FLOOR_SLOPE_HIGH) == 0 ? 0 : EVEN);
        final double first = FIRSTS[kind] - (half ? HALVES[kind] : 0.0);
        final double span = SPANS[kind];
        final GroundSurface surface;
        if (kind == 0)
        {
            surface = half ? GroundSurface.FLOOR : null;
        }
        else if ((own & Marks.FLOOR_TO_LEFT) == 0)
        {
            surface = new GroundSurface(first, first - span);
        }
        else
        {
            surface = new GroundSurface(first - span, first);
        }
        return surface;
    }
}
