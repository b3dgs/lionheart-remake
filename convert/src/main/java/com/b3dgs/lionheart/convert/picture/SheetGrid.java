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
package com.b3dgs.lionheart.convert.picture;

import java.util.Arrays;

/**
 * How the cells of a sheet are arranged in its picture, row by row from the top left corner. Every converter that draws
 * a sheet takes its grid from {@link #of(int, int, int)}, so that no texture is larger than it needs:
 * 
 * <ul>
 * <li>no side is over {@value #MAX_SIZE} pixels when a grid allows it;</li>
 * <li>the long side is at most {@value #MAX_RATIO} times the short one when a grid allows it;</li>
 * <li>then the grid has the fewest cells without picture, then it is the nearest to a square, the wide one of two.</li>
 * </ul>
 * 
 * <p>
 * The number of a cell does not depend on the grid: the animations and the type files keep their numbers when the
 * grid changes.
 * </p>
 * 
 * @param columns The number of columns.
 * @param rows The number of rows.
 */
public record SheetGrid(int columns, int rows)
{
    /** Longest side of a sheet, in pixels. */
    public static final int MAX_SIZE = 1024;
    /** Longest side of a sheet, times its shortest one. */
    public static final int MAX_RATIO = 3;

    /**
     * Get the grid of a sheet.
     * 
     * @param count The number of cells, at least 1.
     * @param width The width of a cell, in pixels.
     * @param height The height of a cell, in pixels.
     * @return The grid.
     */
    public static SheetGrid of(int count, int width, int height)
    {
        SheetGrid best = null;
        double[] cost = null;
        for (int columns = count; columns >= 1; columns--)
        {
            final SheetGrid grid = new SheetGrid(columns, (count + columns - 1) / columns);
            final double[] other = grid.getCost(count, width, height);
            if (cost == null || Arrays.compare(other, cost) < 0)
            {
                best = grid;
                cost = other;
            }
        }
        return best;
    }

    /**
     * Get what makes a grid worse than another, the most important first.
     * 
     * @param count The number of cells with a picture.
     * @param width The width of a cell, in pixels.
     * @param height The height of a cell, in pixels.
     * @return The pixels over the longest side, the ratio over the highest one, the cells without picture, the ratio.
     */
    private double[] getCost(int count, int width, int height)
    {
        final int longest = Math.max(columns * width, rows * height);
        final double ratio = longest / (double) Math.min(columns * width, rows * height);
        return new double[]
        {
            Math.max(0, longest - MAX_SIZE), Math.max(0.0, ratio - MAX_RATIO), columns * rows - count, ratio
        };
    }

    /**
     * Arrange the cells of a picture in this grid.
     * 
     * @param source The picture, its cells row by row.
     * @param width The width of a cell, in pixels.
     * @param height The height of a cell, in pixels.
     * @param cells The cells of the picture to keep, in the order of the new ones.
     * @return The picture, the cells left transparent.
     */
    public IndexedPicture arrange(IndexedPicture source, int width, int height, int... cells)
    {
        final int across = source.getWidth() / width;
        final IndexedPicture sheet = new IndexedPicture(columns * width,
                                                        rows * height,
                                                        source.getPalette(),
                                                        source.getTransparent());
        for (int i = 0; i < cells.length; i++)
        {
            sheet.copy(source,
                       cells[i] % across * width,
                       cells[i] / across * height,
                       width,
                       height,
                       i % columns * width,
                       i / columns * height);
        }
        return sheet;
    }
}
