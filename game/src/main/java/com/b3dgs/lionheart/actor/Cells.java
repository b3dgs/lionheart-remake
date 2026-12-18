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
package com.b3dgs.lionheart.actor;

/**
 * The cells of the level that the actors change: a part to destroy breaks its cell and changes the tiles around it
 * (docs/reference/specs/objects-common.md, "Type 15: destroy part"). The stage gives it over its tile map; the changes
 * last until the stage is loaded again, also after a death (requirement B8). Cells are counted from the bottom left of
 * the level, one meter each.
 */
public interface Cells
{
    /** Tile of a cell without a tile. */
    int NO_TILE = -1;

    /**
     * Get the tile of a cell.
     * 
     * @param column The column, from the left.
     * @param row The row, from the bottom.
     * @return The number of the tile in its tileset, {@link #NO_TILE} for none or out of the level.
     */
    int getTile(int column, int row);

    /**
     * Change the tile of a cell, its collision and its marks following the usual ones of the new tile.
     * 
     * @param column The column, from the left.
     * @param row The row, from the bottom.
     * @param tile The number of the new tile, {@link #NO_TILE} for none.
     * @param keepMarks {@code true} to keep the marks of the cell, {@code false} to clear them all.
     */
    void setTile(int column, int row, int tile, boolean keepMarks);

    /**
     * Remove the ground of a cell: no floor, no wall, no slope.
     * 
     * @param column The column, from the left.
     * @param row The row, from the bottom.
     */
    void clearGround(int column, int row);
}
