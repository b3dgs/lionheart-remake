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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import com.b3dgs.lionengine.edit.live.LevelEdits;
import com.b3dgs.lionengine.level.TileLayer;
import com.b3dgs.lionengine.tilemap.TileClasses;
import com.b3dgs.lionengine.tilemap.TileMap;

/**
 * The line tool of the editor (batch F6): a line of ground drawn as a polyline is written with the columns of a
 * {@link LineSet}: for each column of the line, its cells from the sky above it down to the fill, the fill down to
 * the bottom of the area; at each end of the line, a column learnt as an end of that side. The columns side by side
 * form a chain: the tool chooses one column per place so that the fewest pairs are unseen, exactly, by dynamic
 * programming from the right, then draws among the best columns from the left with a seeded random source weighted by
 * the times each column was seen. The choice takes the sky of the set around the line; the cells above the columns
 * written are kept.
 * 
 * <p>
 * The cells of the columns learnt written (not the fill under them) and the surface cells of a column without any
 * column learnt (an angle the tileset has no class for, a column too deep for the area) are the drawn cells; a cell
 * written is reported when one of its four pairs in the grid after was never seen, a drawn cell of a column without
 * column learnt always.
 * </p>
 */
public final class LineBrush
{
    /**
     * Draw a line on a grid of values.
     * 
     * @param set The columns learnt.
     * @param fill The fill, one of {@link LineSet#getFills()}.
     * @param grid The values before, kept.
     * @param line The line.
     * @param bottom The bottom row of the area: the fill goes down to it.
     * @param seed The seed of the choice among the best columns.
     * @return The line drawn.
     * @throws IllegalArgumentException If the line leaves the grid on a side or the bottom is out of it.
     */
    public static Drawn draw(LineSet set, int fill, Grid grid, Line line, int bottom, long seed)
    {
        final List<LineSet.Column> columns = set.columns(line);
        if (columns.get(0).tx() < 0 || columns.get(columns.size() - 1).tx() >= grid.getWidth())
        {
            throw new IllegalArgumentException("The line leaves the grid");
        }
        if (bottom < 0 || bottom >= grid.getHeight())
        {
            throw new IllegalArgumentException("Bottom out of the grid: " + bottom);
        }
        return new LineSolver(set, fill, grid, columns, bottom).draw(new Random(seed));
    }

    /**
     * Create the tool.
     */
    private LineBrush()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * The values of a tile layer, rows from the bottom.
     */
    public static final class Grid
    {
        /**
         * Get the values of a tile layer.
         * 
         * @param layer The layer.
         * @return The grid.
         */
        public static Grid of(TileLayer layer)
        {
            final int[] values = new int[layer.width() * layer.height()];
            for (int ty = 0; ty < layer.height(); ty++)
            {
                for (int tx = 0; tx < layer.width(); tx++)
                {
                    values[ty * layer.width() + tx] = BrushMeasure.valueAt(layer, tx, ty);
                }
            }
            return new Grid(layer.width(), layer.height(), values);
        }

        /**
         * Get a grid of one value.
         * 
         * @param width The width.
         * @param height The height.
         * @param value The value of every cell.
         * @return The grid.
         */
        public static Grid filled(int width, int height, int value)
        {
            final int[] values = new int[width * height];
            Arrays.fill(values, value);
            return new Grid(width, height, values);
        }

        /** The width. */
        private final int width;
        /** The height. */
        private final int height;
        /** The values. */
        private final int[] values;

        /**
         * Create a grid.
         * 
         * @param width The width.
         * @param height The height.
         * @param values The values, {@code ty * width + tx}, kept.
         */
        public Grid(int width, int height, int[] values)
        {
            if (values.length != width * height)
            {
                throw new IllegalArgumentException("Values do not match the size");
            }
            this.width = width;
            this.height = height;
            this.values = values.clone();
        }

        /**
         * Get the width.
         * 
         * @return The width.
         */
        public int getWidth()
        {
            return width;
        }

        /**
         * Get the height.
         * 
         * @return The height.
         */
        public int getHeight()
        {
            return height;
        }

        /**
         * Get a value.
         * 
         * @param tx The column.
         * @param ty The row from the bottom.
         * @return The value.
         */
        public int get(int tx, int ty)
        {
            return values[ty * width + tx];
        }

        /**
         * Get a copy of the values.
         * 
         * @return The values, {@code ty * width + tx}.
         */
        public int[] getValues()
        {
            return values.clone();
        }
    }

    /**
     * A line drawn.
     */
    public static final class Drawn
    {
        /** The values after. */
        private final Grid after;
        /** The cells written. */
        private final boolean[] written;
        /** The cells reported. */
        private final boolean[] reported;
        /** The count of drawn cells. */
        private final int drawnCount;
        /** The count of drawn cells reported. */
        private final int reportedCount;

        /**
         * Create the line drawn.
         * 
         * @param after The values after.
         * @param written The cells written, kept.
         * @param reported The cells reported, kept.
         * @param drawnCount The count of drawn cells.
         * @param reportedCount The count of drawn cells reported.
         */
        Drawn(Grid after, boolean[] written, boolean[] reported, int drawnCount, int reportedCount)
        {
            this.after = after;
            this.written = written;
            this.reported = reported;
            this.drawnCount = drawnCount;
            this.reportedCount = reportedCount;
        }

        /**
         * Get the values after.
         * 
         * @return The grid after.
         */
        public Grid getAfter()
        {
            return after;
        }

        /**
         * Tell if a cell was written.
         * 
         * @param tx The column.
         * @param ty The row.
         * @return {@code true} if written.
         */
        public boolean isWritten(int tx, int ty)
        {
            return written[ty * after.getWidth() + tx];
        }

        /**
         * Tell if a cell is reported.
         * 
         * @param tx The column.
         * @param ty The row.
         * @return {@code true} if reported.
         */
        public boolean isReported(int tx, int ty)
        {
            return reported[ty * after.getWidth() + tx];
        }

        /**
         * Get the count of the drawn cells.
         * 
         * @return The count.
         */
        public int getDrawn()
        {
            return drawnCount;
        }

        /**
         * Get the count of the drawn cells reported.
         * 
         * @return The count.
         */
        public int getReported()
        {
            return reportedCount;
        }

        /**
         * Get the cells written, as the edits of a tile layer.
         * 
         * @return The cells, rows from the bottom then columns.
         */
        public List<LevelEdits.Cell> cells()
        {
            final List<LevelEdits.Cell> cells = new ArrayList<>();
            for (int ty = 0; ty < after.getHeight(); ty++)
            {
                for (int tx = 0; tx < after.getWidth(); tx++)
                {
                    if (isWritten(tx, ty))
                    {
                        final int value = after.get(tx, ty);
                        if (value == TileClasses.EMPTY_VALUE)
                        {
                            cells.add(new LevelEdits.Cell(tx, ty, TileMap.EMPTY, 0));
                        }
                        else
                        {
                            cells.add(new LevelEdits.Cell(tx,
                                                          ty,
                                                          TileClasses.tileOf(value),
                                                          TileClasses.orientationOf(value)));
                        }
                    }
                }
            }
            return cells;
        }
    }
}
