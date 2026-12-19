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

import java.util.Arrays;

import com.b3dgs.lionengine.level.TileLayer;

/**
 * The values of a tile layer for the line tool ({@link LineBrush}, batch F6), rows from the bottom.
 * 
 * @param width The width.
 * @param height The height.
 * @param values The values, {@code ty * width + tx}, copied.
 */
public record LineGrid(int width, int height, int[] values)
{
    /**
     * Get the values of a tile layer.
     * 
     * @param layer The layer.
     * @return The grid.
     */
    public static LineGrid of(TileLayer layer)
    {
        final int[] values = new int[layer.width() * layer.height()];
        for (int ty = 0; ty < layer.height(); ty++)
        {
            for (int tx = 0; tx < layer.width(); tx++)
            {
                values[ty * layer.width() + tx] = BrushMeasure.valueAt(layer, tx, ty);
            }
        }
        return new LineGrid(layer.width(), layer.height(), values);
    }

    /**
     * Get a grid of one value.
     * 
     * @param width The width.
     * @param height The height.
     * @param value The value of every cell.
     * @return The grid.
     */
    public static LineGrid filled(int width, int height, int value)
    {
        final int[] values = new int[width * height];
        Arrays.fill(values, value);
        return new LineGrid(width, height, values);
    }

    /**
     * Create a grid.
     * 
     * @param width The width.
     * @param height The height.
     * @param values The values, {@code ty * width + tx}, copied.
     * @throws IllegalArgumentException If the values do not match the size.
     */
    public LineGrid
    {
        if (values.length != width * height)
        {
            throw new IllegalArgumentException("Values do not match the size");
        }
        values = values.clone();
    }

    /**
     * Get the value of a cell.
     * 
     * @param tx The column.
     * @param ty The row.
     * @return The value.
     */
    public int get(int tx, int ty)
    {
        return values[ty * width + tx];
    }

    /**
     * Get the values.
     * 
     * @return The values, a copy.
     */
    @Override
    public int[] values()
    {
        return values.clone();
    }

    @Override
    public boolean equals(Object object)
    {
        return object instanceof LineGrid(int otherWidth, int otherHeight, int[] otherValues)
               && width == otherWidth
               && height == otherHeight
               && Arrays.equals(values, otherValues);
    }

    @Override
    public int hashCode()
    {
        return (31 * width + height) * 31 + Arrays.hashCode(values);
    }

    @Override
    public String toString()
    {
        return "LineGrid[width=" + width + ", height=" + height + ", values=" + Arrays.toString(values) + "]";
    }
}
