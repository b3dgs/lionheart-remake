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

import java.util.Arrays;
import java.util.BitSet;
import java.util.function.IntFunction;
import java.util.function.Supplier;

import com.b3dgs.lionengine.physics.Box;
import com.b3dgs.lionengine.physics.SidedBox;
import com.b3dgs.lionengine.physics.Slope;
import com.b3dgs.lionengine.physics.TileShapes;
import com.b3dgs.lionengine.physics.TileSides;
import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionengine.tilemap.TileMarks;
import com.b3dgs.lionengine.traits.CollisionSystem;
import com.b3dgs.lionheart.actor.Cells;
import com.b3dgs.lionheart.core.Marks;

/**
 * The cells of a level that the actors change ({@link Cells}): the tiles of its ground map and their marks, and the
 * cells whose ground is removed, which give no floor, no wall and no slope to the collision whatever their tile. The
 * changes last as long as the play of the stage, also after a death (requirement B8).
 * 
 * <p>
 * A cell marked {@link Marks#FLOOR} keeps the floor of the original instead of the floor of its tile (requirements
 * section 7, "Collision from the tile"): its slope or its top is the one of its marks, decoded as the ground byte of
 * the original (docs/levels.md, "Collision, in the form of the engine"), its walls and its ceiling those of its tile,
 * without walls under a slope. A cell placed turned keeps the floor of its marks as it is.
 * </p>
 * 
 * <p>
 * A cell marked {@link Marks#WALL_LEFT} or {@link Marks#WALL_RIGHT} keeps that wall of the original that its tile
 * lacks, added to the sides of its tile or of its kept floor (3_3, the walls of the red pit of the start).
 * </p>
 */
final class StageCells implements Cells, TileShapes
{
    /** Pixels of a cell of the original. */
    private static final double CELL = 16.0;
    /** Half a cell of the original, pixels. */
    private static final double HALF_CELL = 8.0;
    /** First room for the cells changed. */
    private static final int CHANGES = 64;
    /** The slope of 30 degrees in the ground byte. */
    private static final int SLOPE_30 = 1;
    /** The slope of 45 degrees in the ground byte. */
    private static final int SLOPE_45 = 2;

    /** The ground map. */
    private final TileMap map;
    /** The marks of the cells. */
    private final TileMarks marks;
    /** The cells without ground, by index. */
    private final BitSet cleared;
    /** The cells whose tile was changed, by index. */
    private final BitSet changed = new BitSet();
    /** The indexes of the cells changed, in the order of their first change. */
    private int[] changedCells = new int[0];
    /** The number of cells changed. */
    private int changeCount;
    /** The solid or platform cells found before the cells without ground are taken out. */
    private Box[] boxes = new Box[0];
    /** The slopes found before the cells without ground are taken out. */
    private Slope[] slopes = new Slope[0];
    /** The sided cells found before the cells without ground are taken out. */
    private SidedBox[] sides = new SidedBox[0];
    /** The cells that keep the floor of the original, found in an area. */
    private Box[] floorCells = new Box[0];
    /** {@code true} if a cell of the map keeps the floor of the original ({@link Marks#FLOOR}). */
    private final boolean floors;
    /** {@code true} if a cell of the map keeps a wall of the original ({@link Marks#WALLS}). */
    private final boolean walls;
    /** The cells that keep a wall of the original, found in an area. */
    private Box[] wallCells = new Box[0];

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
        floors = hasMarks(map, marks, Marks.FLOOR);
        walls = hasMarks(map, marks, Marks.WALLS);
    }

    /**
     * Tell if a cell of a map has one of some own marks.
     * 
     * @param map The ground map.
     * @param marks The marks of its cells.
     * @param mask The marks looked for.
     * @return {@code true} if one has one of them.
     */
    private static boolean hasMarks(TileMap map, TileMarks marks, int mask)
    {
        for (int ty = 0; ty < map.getHeight(); ty++)
        {
            for (int tx = 0; tx < map.getWidth(); tx++)
            {
                if ((marks.getOwn(tx, ty) & mask) != 0)
                {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Give the map to the collision, through the cells without ground.
     * 
     * @param collision The collision of the play.
     */
    void setCollision(CollisionSystem collision)
    {
        collision.setTiles(this);
        collision.setMarkQuery(marks);
    }

    @Override
    public int query(Box area, Box[] results)
    {
        if (cleared.isEmpty())
        {
            return map.query(area, results);
        }
        boxes = ensure(boxes, map.query(area, boxes), Box::new, Box[]::new);
        final int count = map.query(area, boxes);
        int kept = 0;
        for (int i = 0; i < count; i++)
        {
            if (!isCleared(boxes[i].getX(), boxes[i].getY()))
            {
                if (kept < results.length)
                {
                    results[kept].set(boxes[i]);
                }
                kept++;
            }
        }
        return kept;
    }

    @Override
    public int queryPlatforms(Box area, Box[] results)
    {
        if (cleared.isEmpty())
        {
            return map.queryPlatforms(area, results);
        }
        boxes = ensure(boxes, map.queryPlatforms(area, boxes), Box::new, Box[]::new);
        final int count = map.queryPlatforms(area, boxes);
        int kept = 0;
        for (int i = 0; i < count; i++)
        {
            if (!isCleared(boxes[i].getX(), boxes[i].getY()))
            {
                if (kept < results.length)
                {
                    results[kept].set(boxes[i]);
                }
                kept++;
            }
        }
        return kept;
    }

    @Override
    public int querySlopes(Box area, Slope[] results)
    {
        if (cleared.isEmpty() && !floors)
        {
            return map.querySlopes(area, results);
        }
        slopes = ensure(slopes, map.querySlopes(area, slopes), Slope::new, Slope[]::new);
        final int count = map.querySlopes(area, slopes);
        int kept = 0;
        for (int i = 0; i < count; i++)
        {
            if (!isReplaced(slopes[i].getX(), slopes[i].getY()))
            {
                if (kept < results.length)
                {
                    results[kept].set(slopes[i]);
                }
                kept++;
            }
        }
        if (floors)
        {
            kept = addFloorSlopes(area, results, kept);
        }
        return kept;
    }

    /**
     * Add the slopes of the cells of an area that keep the floor of the original.
     * 
     * @param area The area.
     * @param results The slopes found.
     * @param kept The count found before.
     * @return The count, beyond the buffer when more are found.
     */
    private int addFloorSlopes(Box area, Slope[] results, int kept)
    {
        int count = kept;
        final int found = findFloors(area);
        for (int i = 0; i < found; i++)
        {
            final Box cell = floorCells[i];
            final int floor = getFloor(cell);
            if (floor != 0 && isSlope(floor))
            {
                if (count < results.length)
                {
                    results[count].set(cell.getX(),
                                       cell.getY(),
                                       cell.getWidth(),
                                       cell.getHeight(),
                                       getSlopeLeft(floor),
                                       getSlopeRight(floor));
                }
                count++;
            }
        }
        return count;
    }

    @Override
    public int querySides(Box area, SidedBox[] results)
    {
        if (cleared.isEmpty() && !floors && !walls)
        {
            return map.querySides(area, results);
        }
        sides = ensure(sides, map.querySides(area, sides), SidedBox::new, SidedBox[]::new);
        final int count = map.querySides(area, sides);
        int kept = 0;
        for (int i = 0; i < count; i++)
        {
            if (!isReplaced(sides[i].getX(), sides[i].getY()) && !isWalled(sides[i].getX(), sides[i].getY()))
            {
                if (kept < results.length)
                {
                    results[kept].set(sides[i]);
                }
                kept++;
            }
        }
        if (floors)
        {
            kept = addFloorSides(area, results, kept);
        }
        if (walls)
        {
            kept = addWallSides(area, results, kept);
        }
        return kept;
    }

    /**
     * Add the sides of the cells of an area that keep a wall of the original and no floor of the original: the sides
     * of their tile and their kept walls.
     * 
     * @param area The area.
     * @param results The sided boxes found.
     * @param kept The count found before.
     * @return The count, beyond the buffer when more are found.
     */
    private int addWallSides(Box area, SidedBox[] results, int kept)
    {
        int count = kept;
        wallCells = ensure(wallCells, marks.query(area, Marks.WALLS, wallCells), Box::new, Box[]::new);
        final int found = marks.query(area, Marks.WALLS, wallCells);
        for (int i = 0; i < found; i++)
        {
            final Box cell = wallCells[i];
            if (isCleared(cell.getX(), cell.getY())
                || floors && (marks.getMarks(cell.getX(), cell.getY()) & Marks.FLOOR) != 0)
            {
                continue;
            }
            final int sided = getTileSides(cell) | getWalls(marks.getMarks(cell.getX(), cell.getY()));
            if (count < results.length)
            {
                results[count].set(cell.getX(), cell.getY(), cell.getWidth(), cell.getHeight(), sided);
            }
            count++;
        }
        return count;
    }

    /**
     * Get the sides of the walls of the original that a cell keeps.
     * 
     * @param marks The marks of the cell.
     * @return The sides {@link TileSides#LEFT} and {@link TileSides#RIGHT} of its marks {@link Marks#WALLS}.
     */
    static int getWalls(int marks)
    {
        int sided = TileSides.NONE;
        if ((marks & Marks.WALL_LEFT) != 0)
        {
            sided |= TileSides.LEFT;
        }
        if ((marks & Marks.WALL_RIGHT) != 0)
        {
            sided |= TileSides.RIGHT;
        }
        return sided;
    }

    /**
     * Tell if the cell of the middle of a box of the collision keeps a wall of the original: its sides are given by
     * {@link #addFloorSides(Box, SidedBox[], int)} or {@link #addWallSides(Box, SidedBox[], int)}.
     * 
     * @param x The middle of the box, m.
     * @param y The middle of the box, m.
     * @return {@code true} if it keeps a wall.
     */
    private boolean isWalled(double x, double y)
    {
        return walls && (marks.getMarks(x, y) & Marks.WALLS) != 0;
    }

    /**
     * Add the sides of the cells of an area that keep the floor of the original: the top of a flat floor, the walls
     * and the ceiling of their tile, without walls under a slope.
     * 
     * @param area The area.
     * @param results The sided boxes found.
     * @param kept The count found before.
     * @return The count, beyond the buffer when more are found.
     */
    private int addFloorSides(Box area, SidedBox[] results, int kept)
    {
        int count = kept;
        final int found = findFloors(area);
        for (int i = 0; i < found; i++)
        {
            final Box cell = floorCells[i];
            final int floor = getFloor(cell);
            if (floor == 0)
            {
                continue;
            }
            final int sided = getSides(floor, getTileSides(cell))
                              | (isSlope(floor) ? TileSides.NONE : getWalls(marks.getMarks(cell.getX(), cell.getY())));
            if (sided != TileSides.NONE)
            {
                if (count < results.length)
                {
                    results[count].set(cell.getX(), cell.getY(), cell.getWidth(), cell.getHeight(), sided);
                }
                count++;
            }
        }
        return count;
    }

    /**
     * Find the cells of an area that keep the floor of the original, into {@link #floorCells}.
     * 
     * @param area The area.
     * @return The count.
     */
    private int findFloors(Box area)
    {
        floorCells = ensure(floorCells, marks.query(area, Marks.FLOOR, floorCells), Box::new, Box[]::new);
        return marks.query(area, Marks.FLOOR, floorCells);
    }

    /**
     * Get the marks of the floor of the original of a cell, without ground removed.
     * 
     * @param cell The box of the cell.
     * @return The marks of {@link Marks#FLOOR_ALL}, {@code 0} for a cell without ground or not marked.
     */
    private int getFloor(Box cell)
    {
        if (isCleared(cell.getX(), cell.getY()))
        {
            return 0;
        }
        return marks.getMarks(cell.getX(), cell.getY()) & Marks.FLOOR_ALL;
    }

    /**
     * Get the sides of the tile of a cell.
     * 
     * @param cell The box of the cell.
     * @return The sides of its tile, {@link TileSides#NONE} for an empty cell.
     */
    private int getTileSides(Box cell)
    {
        final int column = (int) Math.floor((cell.getX() - map.getOriginX()) / map.getTileSize());
        final int row = (int) Math.floor((cell.getY() - map.getOriginY()) / map.getTileSize());
        final int tile = isInside(column, row) ? map.get(column, row) : TileMap.EMPTY;
        return tile == TileMap.EMPTY ? TileSides.NONE : map.getTileset().getSides(tile);
    }

    /**
     * Tell if a kept floor is a slope.
     * 
     * @param floor The marks of the floor ({@link Marks#FLOOR_ALL}).
     * @return {@code true} for a slope.
     */
    static boolean isSlope(int floor)
    {
        return getSlopeKind(floor) != 0;
    }

    /**
     * Get the sides of a cell that keeps the floor of the original: the top of a flat floor with the bit 5 of the
     * original, and the walls and the ceiling of its tile, the walls ignored under a slope as the original does
     * (docs/levels.md, "Collision, in the form of the engine").
     * 
     * @param floor The marks of the floor ({@link Marks#FLOOR_ALL}).
     * @param tile The sides of its tile.
     * @return The sides.
     */
    static int getSides(int floor, int tile)
    {
        if (isSlope(floor))
        {
            return tile & TileSides.BOTTOM;
        }
        int sided = tile & ~TileSides.TOP;
        if ((floor & Marks.FLOOR_HALF) != 0)
        {
            sided |= TileSides.TOP;
        }
        return sided;
    }

    /**
     * Get the height of a kept slope at the left of its cell, a fraction of the cell from its bottom: the heights of
     * the table of collisions.md, {@code 1 - h / 16}, mirrored by the bit 3 (docs/levels.md, "Collision, in the form
     * of the engine").
     * 
     * @param floor The marks of the floor ({@link Marks#FLOOR_ALL}), a slope.
     * @return The height.
     */
    static double getSlopeLeft(int floor)
    {
        return (floor & Marks.FLOOR_TO_LEFT) == 0 ? getFirst(floor) : getLast(floor);
    }

    /**
     * Get the height of a kept slope at the right of its cell, a fraction of the cell from its bottom.
     * 
     * @param floor The marks of the floor ({@link Marks#FLOOR_ALL}), a slope.
     * @return The height.
     */
    static double getSlopeRight(int floor)
    {
        return (floor & Marks.FLOOR_TO_LEFT) == 0 ? getLast(floor) : getFirst(floor);
    }

    /**
     * Get the height where a slope of the original starts, a fraction of the cell from its bottom.
     * 
     * @param floor The marks of the floor, a slope.
     * @return The height.
     */
    private static double getFirst(int floor)
    {
        return 1.0 - getStart(floor) / CELL;
    }

    /**
     * Get the height where a slope of the original ends, a fraction of the cell from its bottom.
     * 
     * @param floor The marks of the floor, a slope.
     * @return The height.
     */
    private static double getLast(int floor)
    {
        return 1.0 - (getStart(floor) + getSpan(floor)) / CELL;
    }

    /**
     * Get the start of a slope of the original, pixels from the top of its cell: 30 degrees from 8 (0 with the bit
     * 5), 45 degrees from 0 (8 with the bit 5), 60 degrees from -16 (0 with the bit 5).
     * 
     * @param floor The marks of the floor, a slope.
     * @return The pixels.
     */
    private static double getStart(int floor)
    {
        final boolean half = (floor & Marks.FLOOR_HALF) != 0;
        return switch (getSlopeKind(floor))
        {
            case SLOPE_30 -> half ? 0.0 : HALF_CELL;
            case SLOPE_45 -> half ? HALF_CELL : 0.0;
            default -> half ? 0.0 : -CELL;
        };
    }

    /**
     * Get the pixels a slope of the original goes down over its cell: 8 for 30 degrees, 16 for 45, 32 for 60.
     * 
     * @param floor The marks of the floor, a slope.
     * @return The pixels.
     */
    private static double getSpan(int floor)
    {
        return switch (getSlopeKind(floor))
        {
            case SLOPE_30 -> HALF_CELL;
            case SLOPE_45 -> CELL;
            default -> 2 * CELL;
        };
    }

    /**
     * Get the slope of the ground byte of a kept floor, its bits 0 and 1.
     * 
     * @param floor The marks of the floor.
     * @return 0 flat, 1 for 30 degrees, 2 for 45, 3 for 60.
     */
    private static int getSlopeKind(int floor)
    {
        int kind = 0;
        if ((floor & Marks.FLOOR_SLOPE_LOW) != 0)
        {
            kind |= SLOPE_30;
        }
        if ((floor & Marks.FLOOR_SLOPE_HIGH) != 0)
        {
            kind |= SLOPE_45;
        }
        return kind;
    }

    /**
     * Get a buffer that holds every result of a query: the same one when it is large enough, else a larger one, made
     * once for the largest area met.
     * 
     * @param <T> The type of the results.
     * @param buffer The buffer.
     * @param count The count found by the query.
     * @param element The maker of a result.
     * @param array The maker of a buffer.
     * @return The buffer.
     */
    private static <T> T[] ensure(T[] buffer, int count, Supplier<T> element, IntFunction<T[]> array)
    {
        if (count <= buffer.length)
        {
            return buffer;
        }
        final T[] larger = array.apply(Math.max(count, buffer.length * 2));
        for (int i = 0; i < larger.length; i++)
        {
            larger[i] = element.get();
        }
        return larger;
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
     * Tell if the cell of the middle of a box of the collision gives no shape of its tile: its ground is removed, or
     * it keeps the floor of the original.
     * 
     * @param x The middle of the box, m.
     * @param y The middle of the box, m.
     * @return {@code true} if the shapes of its tile are left out.
     */
    private boolean isReplaced(double x, double y)
    {
        return isCleared(x, y) || floors && (marks.getMarks(x, y) & Marks.FLOOR) != 0;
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

    /**
     * Keep a changed cell.
     * 
     * @param index The index of the cell.
     */
    private void keepChange(int index)
    {
        if (!changed.get(index))
        {
            changed.set(index);
            if (changeCount == changedCells.length)
            {
                changedCells = Arrays.copyOf(changedCells, Math.max(CHANGES, changeCount * 2));
            }
            changedCells[changeCount] = index;
            changeCount++;
        }
    }

    /**
     * Get the number of cells whose tile was changed since the map was entered.
     * 
     * @return The number.
     */
    int getChangeCount()
    {
        return changeCount;
    }

    /**
     * Get a cell whose tile was changed.
     * 
     * @param index The index, in the order of the first changes.
     * @return The column and the row of the cell: row x width + column.
     */
    int getChange(int index)
    {
        return changedCells[index];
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
        keepChange(row * map.getWidth() + column);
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
