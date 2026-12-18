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
package com.b3dgs.lionheart.scene;

import java.util.BitSet;

import com.b3dgs.lionengine.physics.Box;
import com.b3dgs.lionengine.physics.SidedBox;
import com.b3dgs.lionengine.physics.Slope;
import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionengine.tilemap.TileMarks;
import com.b3dgs.lionengine.traits.CollisionSystem;
import com.b3dgs.lionheart.actor.Cells;

/**
 * The cells of a level that the actors change ({@link Cells}): the tiles of its ground map and their marks, and the
 * cells whose ground is removed, which give no floor, no wall and no slope to the collision whatever their tile. The
 * changes last as long as the play of the stage, also after a death (requirement B8).
 */
final class StageCells implements Cells
{
    /** The ground map. */
    private final TileMap map;
    /** The marks of the cells. */
    private final TileMarks marks;
    /** The cells without ground, by index. */
    private final BitSet cleared;

    /**
     * Create the cells of a map.
     * 
     * @param map The ground map.
     * @param marks The marks of the cells.
     */
    StageCells(TileMap map, TileMarks marks)
    {
        super();

        this.map = map;
        this.marks = marks;
        cleared = new BitSet(map.getWidth() * map.getHeight());
    }

    /**
     * Give the map to the collision, through the cells without ground.
     * 
     * @param collision The collision of the play.
     */
    void setCollision(CollisionSystem collision)
    {
        collision.setShapeQuery(this::query);
        collision.setPlatformQuery(this::queryPlatforms);
        collision.setSlopeQuery(this::querySlopes);
        collision.setSideQuery(this::querySides);
        collision.setMarkQuery(marks);
    }

    /**
     * Find the solid cells of an area, without the cells without ground.
     * 
     * @param area The area.
     * @param results The boxes found.
     * @return The count.
     */
    int query(Box area, Box[] results)
    {
        final int count = map.query(area, results);
        if (cleared.isEmpty())
        {
            return count;
        }
        int kept = 0;
        for (int i = 0; i < Math.min(count, results.length); i++)
        {
            if (!isCleared(results[i].getX(), results[i].getY()))
            {
                results[kept].set(results[i]);
                kept++;
            }
        }
        return kept;
    }

    /**
     * Find the platform cells of an area, without the cells without ground.
     * 
     * @param area The area.
     * @param results The boxes found.
     * @return The count.
     */
    int queryPlatforms(Box area, Box[] results)
    {
        final int count = map.queryPlatforms(area, results);
        if (cleared.isEmpty())
        {
            return count;
        }
        int kept = 0;
        for (int i = 0; i < Math.min(count, results.length); i++)
        {
            if (!isCleared(results[i].getX(), results[i].getY()))
            {
                results[kept].set(results[i]);
                kept++;
            }
        }
        return kept;
    }

    /**
     * Find the slope cells of an area, without the cells without ground.
     * 
     * @param area The area.
     * @param results The slopes found.
     * @return The count.
     */
    int querySlopes(Box area, Slope[] results)
    {
        final int count = map.querySlopes(area, results);
        if (cleared.isEmpty())
        {
            return count;
        }
        int kept = 0;
        for (int i = 0; i < Math.min(count, results.length); i++)
        {
            if (!isCleared(results[i].getX(), results[i].getY()))
            {
                results[kept].set(results[i]);
                kept++;
            }
        }
        return kept;
    }

    /**
     * Find the sided cells of an area, without the cells without ground.
     * 
     * @param area The area.
     * @param results The sided boxes found.
     * @return The count.
     */
    int querySides(Box area, SidedBox[] results)
    {
        final int count = map.querySides(area, results);
        if (cleared.isEmpty())
        {
            return count;
        }
        int kept = 0;
        for (int i = 0; i < Math.min(count, results.length); i++)
        {
            if (!isCleared(results[i].getX(), results[i].getY()))
            {
                results[kept].set(results[i]);
                kept++;
            }
        }
        return kept;
    }

    /**
     * Tell if the cell of the middle of a box of the collision has no ground.
     * 
     * @param x The middle of the box, m.
     * @param y The middle of the box, m.
     * @return {@code true} if its ground is removed.
     */
    private boolean isCleared(double x, double y)
    {
        final int column = (int) Math.floor((x - map.getOriginX()) / map.getTileSize());
        final int row = (int) Math.floor((y - map.getOriginY()) / map.getTileSize());
        return isInside(column, row) && cleared.get(row * map.getWidth() + column);
    }

    /**
     * Tell if a cell is in the map.
     * 
     * @param column The column.
     * @param row The row.
     * @return {@code true} if inside.
     */
    private boolean isInside(int column, int row)
    {
        return column >= 0 && row >= 0 && column < map.getWidth() && row < map.getHeight();
    }

    /**
     * Tell if the ground of a cell is removed.
     * 
     * @param column The column, from the left.
     * @param row The row, from the bottom.
     * @return {@code true} if removed.
     */
    boolean isGroundCleared(int column, int row)
    {
        return isInside(column, row) && cleared.get(row * map.getWidth() + column);
    }

    @Override
    public int getTile(int column, int row)
    {
        if (!isInside(column, row))
        {
            return NO_TILE;
        }
        final int tile = map.get(column, row);
        return tile == TileMap.EMPTY ? NO_TILE : tile;
    }

    @Override
    public void setTile(int column, int row, int tile, boolean keepMarks)
    {
        if (!isInside(column, row))
        {
            return;
        }
        if (tile == NO_TILE)
        {
            map.clear(column, row);
        }
        else
        {
            map.set(column, row, tile);
        }
        if (!keepMarks)
        {
            marks.set(column, row, 0);
        }
    }

    @Override
    public void clearGround(int column, int row)
    {
        if (isInside(column, row))
        {
            cleared.set(row * map.getWidth() + column);
        }
    }
}
