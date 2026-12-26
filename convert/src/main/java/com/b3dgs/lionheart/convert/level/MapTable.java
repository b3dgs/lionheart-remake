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
package com.b3dgs.lionheart.convert.level;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

/**
 * Reads the tables beside a class in the resources of the converters (docs/remake/beginner.md, "Tables"): the map of a
 * level of the old remake in tiles of the original, one row by cell drawn, x to the right and y down, with its tile,
 * its ground and its flags in hexadecimal.
 */
public final class MapTable
{
    /** Index of the column of the x of a cell. */
    private static final int COLUMN_X = 0;
    /** Index of the column of the y of a cell. */
    private static final int COLUMN_Y = 1;
    /** Index of the column of the tile of a cell. */
    private static final int COLUMN_TILE = 2;
    /** Index of the column of the ground of a cell, in hexadecimal. */
    private static final int COLUMN_GROUND = 3;
    /** Index of the column of the flags of a cell, in hexadecimal. */
    private static final int COLUMN_FLAGS = 4;
    /** Base of the ground and of the flags. */
    private static final int HEX = 16;

    /**
     * Read a map.
     * 
     * @param beside The class the table is beside.
     * @param name The name of the table.
     * @param width The width of the map in tiles.
     * @param height The height of the map in tiles.
     * @param blank The tile of the cells that the table does not list, without ground nor flags.
     * @return The map.
     * @throws IOException If the table cannot be read, or has a cell outside the map.
     */
    public static OriginalMap read(Class<?> beside, String name, int width, int height, int blank) throws IOException
    {
        final int count = width * height;
        final OriginalMap map = new OriginalMap(width, height, new int[count], new int[count], new int[count]);
        Arrays.fill(map.tiles(), blank);
        for (final String[] row : rows(beside, name))
        {
            final int x = Integer.parseInt(row[COLUMN_X]);
            final int y = Integer.parseInt(row[COLUMN_Y]);
            if (x < 0 || y < 0 || x >= width || y >= height)
            {
                throw new IOException(name + ": cell " + x + "," + y + " outside the map");
            }
            final int index = map.index(x, y);
            map.tiles()[index] = Integer.parseInt(row[COLUMN_TILE]);
            map.grounds()[index] = Integer.parseInt(row[COLUMN_GROUND], HEX);
            map.flags()[index] = Integer.parseInt(row[COLUMN_FLAGS], HEX);
        }
        return map;
    }

    /**
     * Read the rows of a table, without its header nor its blank lines.
     * 
     * @param beside The class the table is beside.
     * @param name The name of the table.
     * @return The rows, split by tab.
     * @throws IOException If there is no such table.
     */
    public static List<String[]> rows(Class<?> beside, String name) throws IOException
    {
        try (InputStream input = beside.getResourceAsStream(name))
        {
            if (input == null)
            {
                throw new IOException("No table " + name);
            }
            return new String(input.readAllBytes(), StandardCharsets.UTF_8).lines()
                                                                           .skip(1)
                                                                           .filter(line -> !line.isBlank())
                                                                           .map(line -> line.split("\t", -1))
                                                                           .toList();
        }
    }

    /**
     * Create the helper, never used.
     */
    private MapTable()
    {
        throw new UnsupportedOperationException();
    }
}
