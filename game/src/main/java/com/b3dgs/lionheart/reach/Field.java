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
package com.b3dgs.lionheart.reach;

import java.util.Arrays;
import java.util.Comparator;
import java.util.PriorityQueue;

import com.b3dgs.lionengine.level.LevelLayer;
import com.b3dgs.lionengine.level.TileLayer;
import com.b3dgs.lionengine.physics.Box;
import com.b3dgs.lionengine.physics.SidedBox;
import com.b3dgs.lionengine.physics.Slope;
import com.b3dgs.lionengine.physics.TileSides;
import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionengine.tilemap.TileMarks;
import com.b3dgs.lionheart.core.Marks;
import com.b3dgs.lionheart.scene.StageLevel;

/**
 * The way left to a goal from each cell of a level, an estimate that guides a search: it goes round the walls and the
 * floors, a climb costs more than a walk, and the air out of the reach of a jump costs the most. It proves nothing.
 */
final class Field
{
    /** The way from a cell that has none. */
    private static final double NONE = Double.MAX_VALUE;
    /** Way added where no way was found, over the straight one. */
    private static final double LOST = 1000.0;
    /** The feet on the top of a cell are in the cell over it, meters. */
    private static final double FEET = 0.1;
    /** Cost of a cell to the side, meters. */
    private static final double ASIDE = 1.0;
    /** Cost of a cell down. */
    private static final double DOWN = 0.75;
    /** Cost of a cell up. */
    private static final double UP = 1.5;
    /** Factor of the cost of a cell of air out of the reach of a jump. */
    private static final double FAR = 5.0;
    /** Columns a jump reaches on each side of a ground (docs/levels.md, "Can this place be reached"). */
    private static final int JUMP_COLUMNS = 4;
    /** Rows a jump reaches over a ground. */
    private static final int JUMP_ROWS = 4;
    /** Rows of the hero under the rope he hangs from. */
    private static final int HANG_ROWS = 3;
    /** Rows looked over a cell without way: the hero stands in the ground of a slope. */
    private static final int ROWS_OVER = 3;
    /** Half the side of the part of a cell looked at, meters. */
    private static final double PART = 0.5;

    /** The columns. */
    private final int width;
    /** The rows. */
    private final int height;
    /** The sides of each cell that stop the hero ({@link TileSides}). */
    private final int[][] sides;
    /** The cells with a slope: he stands in them and does not leave them down. */
    private final boolean[][] slopes;
    /** The cells near a ground or a rope. */
    private final boolean[][] near;
    /** The way left from each cell. */
    private final double[][] left;
    /** The middle of the goal. */
    private final double goalX;
    /** The bottom of the goal. */
    private final double goalY;

    /**
     * Create the field of a goal.
     * 
     * @param stage The level, as at the start of the play.
     * @param goal The goal.
     */
    Field(StageLevel stage, Goal goal)
    {
        super();

        final TileMap map = stage.getMap();
        width = map.getWidth();
        height = map.getHeight();
        sides = new int[width][height];
        slopes = new boolean[width][height];
        near = new boolean[width][height];
        left = new double[width][height];
        goalX = (goal.getLeft() + goal.getRight() + 1) / 2.0;
        goalY = goal.getBottom();
        readSides(map);
        readGrounds(stage, map);
        spread(goal);
    }

    /**
     * Read what stops the hero in each cell, by the shapes of the collision of the map.
     * 
     * @param map The map.
     */
    private void readSides(TileMap map)
    {
        final Box[] boxes =
        {
            new Box(), new Box()
        };
        final SidedBox[] sided =
        {
            new SidedBox()
        };
        final Slope[] found =
        {
            new Slope()
        };
        for (int x = 0; x < width; x++)
        {
            for (int y = 0; y < height; y++)
            {
                final Box cell = new Box(x + PART, y + PART, PART, PART);
                if (map.query(cell, boxes) > 0)
                {
                    sides[x][y] = TileSides.ALL;
                }
                else if (map.querySides(cell, sided) > 0)
                {
                    sides[x][y] = sided[0].getSides();
                }
                else if (map.queryPlatforms(cell, boxes) > 0)
                {
                    sides[x][y] = TileSides.TOP;
                }
                slopes[x][y] = map.querySlopes(cell, found) > 0;
            }
        }
    }

    /**
     * Find the cells in the reach of a jump from a ground or a rope.
     * 
     * @param stage The level.
     * @param map The map.
     */
    private void readGrounds(StageLevel stage, TileMap map)
    {
        TileLayer layer = null;
        for (final LevelLayer candidate : stage.getLevel().layers())
        {
            if (candidate instanceof final TileLayer tiles && StageLevel.GROUND.equals(tiles.name()))
            {
                layer = tiles;
            }
        }
        final TileMarks usual = new TileMarks(map);
        for (int x = 0; x < width; x++)
        {
            for (int y = 0; y < height; y++)
            {
                final int marks = usual.get(x, y) | getMarks(layer, x, y);
                final boolean floor = ((sides[x][y] & TileSides.TOP) | (marks & Marks.FLOOR)) != 0;
                if (floor || slopes[x][y])
                {
                    reach(x, y);
                }
                if ((marks & (Marks.ROPE | Marks.CLIMBING)) != 0)
                {
                    reach(x, y - HANG_ROWS);
                }
            }
        }
    }

    /**
     * Get the marks of a cell of the level file.
     * 
     * @param layer The layer of the ground, {@code null} for none.
     * @param x The column.
     * @param y The row.
     * @return The marks.
     */
    private static int getMarks(TileLayer layer, int x, int y)
    {
        if (layer != null && layer.hasMarks())
        {
            return layer.getMarks(x, y);
        }
        return 0;
    }

    /**
     * Keep the cells in the reach of a jump from a cell.
     * 
     * @param x The column.
     * @param y The row.
     */
    private void reach(int x, int y)
    {
        for (int tx = Math.max(0, x - JUMP_COLUMNS); tx <= Math.min(width - 1, x + JUMP_COLUMNS); tx++)
        {
            for (int ty = Math.max(0, y); ty <= Math.min(height - 1, y + 1 + JUMP_ROWS); ty++)
            {
                near[tx][ty] = true;
            }
        }
    }

    /**
     * Spread the way left from the goal to every cell.
     * 
     * @param goal The goal.
     */
    private void spread(Goal goal)
    {
        for (final double[] column : left)
        {
            Arrays.fill(column, NONE);
        }
        final PriorityQueue<Cell> queue = new PriorityQueue<>(Comparator.comparingDouble(Cell::way)
                                                                        .thenComparingInt(Cell::x)
                                                                        .thenComparingInt(Cell::y));
        for (int x = Math.max(0, goal.getLeft()); x <= Math.min(width - 1, goal.getRight()); x++)
        {
            for (int y = Math.max(0, goal.getBottom()); y <= Math.min(height - 1, goal.getTop()); y++)
            {
                left[x][y] = 0.0;
                queue.add(new Cell(x, y, 0.0));
            }
        }
        while (!queue.isEmpty())
        {
            final Cell cell = queue.poll();
            if (cell.way() <= left[cell.x()][cell.y()])
            {
                come(queue, cell, -1, 0);
                come(queue, cell, 1, 0);
                come(queue, cell, 0, -1);
                come(queue, cell, 0, 1);
            }
        }
    }

    /**
     * Come to a cell from the one beside it, if the hero can move so.
     * 
     * @param queue The cells to spread from.
     * @param cell The cell.
     * @param dx The columns from it to the one beside.
     * @param dy The rows from it to the one beside.
     */
    private void come(PriorityQueue<Cell> queue, Cell cell, int dx, int dy)
    {
        final int x = cell.x() + dx;
        final int y = cell.y() + dy;
        if (x != Math.clamp(x, 0, width - 1) || y != Math.clamp(y, 0, height - 1) || !isOpen(x, y, cell, dx, dy))
        {
            return;
        }
        double cost = ASIDE;
        if (dy > 0)
        {
            cost = DOWN;
        }
        else
        {
            if (dy < 0)
            {
                cost = UP;
            }
            if (!near[cell.x()][cell.y()])
            {
                cost *= FAR;
            }
        }
        final double way = cell.way() + cost;
        if (way < left[x][y])
        {
            left[x][y] = way;
            queue.add(new Cell(x, y, way));
        }
    }

    /**
     * Tell if nothing stops the hero from a cell to the one beside it.
     * 
     * @param x The column he comes from.
     * @param y The row he comes from.
     * @param to The cell he goes to.
     * @param dx The columns back.
     * @param dy The rows back.
     * @return {@code true} if nothing stops him.
     */
    private boolean isOpen(int x, int y, Cell to, int dx, int dy)
    {
        final int stop;
        if (dx < 0)
        {
            stop = TileSides.LEFT;
        }
        else if (dx > 0)
        {
            stop = TileSides.RIGHT;
        }
        else if (dy < 0)
        {
            stop = TileSides.BOTTOM;
        }
        else
        {
            stop = TileSides.TOP;
        }
        return (sides[to.x()][to.y()] & stop) == 0 && !(dy > 0 && slopes[x][y]);
    }

    /**
     * Get the way left from the place of the hero.
     * 
     * @param run The run.
     * @return The way, meters.
     */
    double getLeft(Run run)
    {
        final int x = Math.max(0, Math.min(width - 1, (int) Math.floor(run.getX())));
        final int y = Math.max(0, Math.min(height - 1, (int) Math.floor(run.getFeet() + FEET)));
        for (int over = y; over < Math.min(height, y + ROWS_OVER); over++)
        {
            if (left[x][over] < NONE)
            {
                return left[x][over] + over - y;
            }
        }
        return LOST + Math.hypot(run.getX() - goalX, run.getFeet() - goalY);
    }

    /**
     * A cell to spread from.
     * 
     * @param x The column.
     * @param y The row.
     * @param way The way left from it.
     */
    private record Cell(int x, int y, double way)
    {
    }
}
