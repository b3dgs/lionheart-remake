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
package com.b3dgs.lionheart.convert.desert;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A grid of cells of {@code original/desert}: one row of the file per row of cells, from the top, the values separated
 * by tabs, a tile number in decimal or a ground in hexadecimal.
 * 
 * @param width The number of columns.
 * @param height The number of rows.
 * @param values The value of each cell, row by row from the top.
 */
public record CellGrid(int width, int height, int[] values)
{
    /** Radix of a tile number. */
    public static final int DECIMAL = 10;
    /** Radix of a ground. */
    public static final int HEXADECIMAL = 16;

    /**
     * Read a grid.
     * 
     * @param file The file, without header.
     * @param radix The radix of its values.
     * @return The grid.
     * @throws IOException If the file cannot be read or its rows differ in length.
     */
    public static CellGrid read(Path file, int radix) throws IOException
    {
        final List<String[]> rows = new ArrayList<>();
        for (final String line : Files.readAllLines(file, StandardCharsets.UTF_8))
        {
            if (!line.isBlank())
            {
                rows.add(line.split("\t", -1));
            }
        }
        final int width = rows.get(0).length;
        final int[] values = new int[width * rows.size()];
        for (int y = 0; y < rows.size(); y++)
        {
            final String[] row = rows.get(y);
            if (row.length != width)
            {
                throw new IOException("Row " + y + " of " + file + " has " + row.length + " cells, not " + width);
            }
            for (int x = 0; x < width; x++)
            {
                values[y * width + x] = Integer.parseInt(row[x].trim(), radix);
            }
        }
        return new CellGrid(width, rows.size(), values);
    }

    /**
     * Get the value of a cell.
     * 
     * @param x The column, from the left.
     * @param y The row, from the top.
     * @return The value.
     */
    public int get(int x, int y)
    {
        return values[y * width + x];
    }

    @Override
    public boolean equals(Object object)
    {
        return object instanceof final CellGrid other
               && width == other.width
               && height == other.height
               && Arrays.equals(values, other.values);
    }

    @Override
    public int hashCode()
    {
        return Arrays.hashCode(values) * 31 + width;
    }

    @Override
    public String toString()
    {
        return "CellGrid[" + width + " x " + height + "]";
    }
}
