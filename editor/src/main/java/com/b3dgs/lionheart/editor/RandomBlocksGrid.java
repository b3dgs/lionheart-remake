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
package com.b3dgs.lionheart.editor;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.function.IntPredicate;

import com.b3dgs.lionengine.level.TileLayer;
import com.b3dgs.lionengine.tilemap.TileBlock;

/**
 * The cells of a block while {@link RandomBlocks} makes it: values and marks, rows from the bottom.
 */
final class RandomBlocksGrid
{
    /** The columns. */
    private final int width;
    /** The rows. */
    private final int height;
    /** The value of the sky. */
    private final int sky;
    /** The values. */
    private final int[] values;
    /** The marks. */
    private final int[] marks;

    /**
     * Create a grid of sky.
     * 
     * @param width The columns.
     * @param height The rows.
     * @param sky The value of the sky.
     */
    RandomBlocksGrid(int width, int height, int sky)
    {
        super();

        this.width = width;
        this.height = height;
        this.sky = sky;
        values = new int[width * height];
        marks = new int[values.length];
        Arrays.fill(values, sky);
    }

    /**
     * Cut a rectangle of a map.
     * 
     * @param layer The map.
     * @param cut The rectangle.
     * @param sky The value of the sky, also of the cells under the map.
     * @return The cells.
     */
    static RandomBlocksGrid cut(TileLayer layer, RandomBlocksTable.Cut cut, int sky)
    {
        final RandomBlocksGrid grid = new RandomBlocksGrid(cut.right() - cut.left() + 1, cut.top() - cut.bottom(), sky);
        for (int y = Math.max(0, -cut.bottom()); y < grid.height; y++)
        {
            for (int x = 0; x < grid.width; x++)
            {
                final int tx = cut.left() + x;
                final int ty = cut.bottom() + y;
                grid.set(x, y, BrushMeasure.valueAt(layer, tx, ty), layer.hasMarks() ? layer.getMarks(tx, ty) : 0);
            }
        }
        return grid;
    }

    /**
     * Get the columns.
     * 
     * @return The columns.
     */
    int getWidth()
    {
        return width;
    }

    /**
     * Get the rows.
     * 
     * @return The rows.
     */
    int getHeight()
    {
        return height;
    }

    /**
     * Get a value.
     * 
     * @param x The column.
     * @param y The row.
     * @return The value, the sky outside.
     */
    int get(int x, int y)
    {
        final boolean across = x >= 0 && x < width;
        final boolean up = y >= 0 && y < height;
        return across && up ? values[y * width + x] : sky;
    }

    /**
     * Set a cell.
     * 
     * @param x The column.
     * @param y The row.
     * @param value The value.
     * @param mark The marks.
     */
    void set(int x, int y, int value, int mark)
    {
        values[y * width + x] = value;
        marks[y * width + x] = mark;
    }

    /**
     * Copy a grid in this one.
     * 
     * @param other The grid.
     * @param left The column of its first column.
     * @param bottom The row of its first row; the rows outside are left out.
     */
    void put(RandomBlocksGrid other, int left, int bottom)
    {
        for (int y = Math.max(0, -bottom); y < Math.min(other.height, height - bottom); y++)
        {
            for (int x = 0; x < other.width; x++)
            {
                final int index = y * other.width + x;
                set(left + x, bottom + y, other.values[index], other.marks[index]);
            }
        }
    }

    /**
     * Put sky in the cells of what the rectangle cut: each group of cells joined by their sides that reaches a side of
     * the grid, but the ground of the entry and of the exit.
     * 
     * @param entry The row of the ground on the left.
     * @param exit The row of the ground on the right.
     */
    void clearCut(int entry, int exit)
    {
        final IntPredicate drawn = value -> value != sky;
        final boolean[] ground = find(0, entry, drawn);
        final boolean[] end = find(width - 1, exit, drawn);
        for (int i = 0; i < values.length; i++)
        {
            if (isSide(i) && !ground[i] && !end[i])
            {
                clear(find(i % width, i / width, drawn));
            }
        }
    }

    /**
     * Tell if a cell is on a side of the grid.
     * 
     * @param index The index of the cell.
     * @return {@code true} if it is.
     */
    private boolean isSide(int index)
    {
        final int x = index % width;
        final int y = index / width;
        return x == 0 || y == 0 || x == width - 1 || y == height - 1;
    }

    /**
     * Find the groups of some tiles, joined by their sides, that the rectangle cut: they reach a side of the grid.
     * 
     * @param tiles Tells the values of a group.
     * @return {@code true} for each cell of these groups, rows from the bottom.
     */
    boolean[] findCut(IntPredicate tiles)
    {
        final boolean[] cut = new boolean[values.length];
        for (int i = 0; i < values.length; i++)
        {
            if (isSide(i) && tiles.test(values[i]))
            {
                final boolean[] group = find(i % width, i / width, tiles);
                for (int j = 0; j < group.length; j++)
                {
                    cut[j] |= group[j];
                }
            }
        }
        return cut;
    }

    /**
     * Put sky in cells.
     * 
     * @param cells The cells.
     */
    private void clear(boolean[] cells)
    {
        for (int i = 0; i < cells.length; i++)
        {
            if (cells[i])
            {
                values[i] = sky;
                marks[i] = 0;
            }
        }
    }

    /**
     * Find the cells of some tiles joined to a cell by their sides.
     * 
     * @param x The column of the cell.
     * @param y The row of the cell.
     * @param tiles Tells the values of the group.
     * @return {@code true} for each cell of the group.
     */
    private boolean[] find(int x, int y, IntPredicate tiles)
    {
        final boolean[] group = new boolean[values.length];
        final Deque<Integer> open = new ArrayDeque<>();
        open.add(Integer.valueOf(y * width + x));
        while (!open.isEmpty())
        {
            final int index = open.remove().intValue();
            if (tiles.test(values[index]) && !group[index])
            {
                group[index] = true;
                final int column = index % width;
                addIf(open, column > 0, index - 1);
                addIf(open, column < width - 1, index + 1);
                addIf(open, index >= width, index - width);
                addIf(open, index + width < values.length, index + width);
            }
        }
        return group;
    }

    /**
     * Add a cell to look at.
     * 
     * @param open The cells to look at.
     * @param inside {@code true} if the cell is in the grid.
     * @param index The index of the cell.
     */
    private static void addIf(Deque<Integer> open, boolean inside, int index)
    {
        if (inside)
        {
            open.add(Integer.valueOf(index));
        }
    }

    /**
     * Get the block of the cells.
     * 
     * @param name The name of the block.
     * @return The block.
     */
    TileBlock toBlock(String name)
    {
        return new TileBlock(name, width, height, values, marks);
    }
}
