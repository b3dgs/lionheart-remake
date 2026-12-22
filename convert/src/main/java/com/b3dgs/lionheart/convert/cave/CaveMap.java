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
package com.b3dgs.lionheart.convert.cave;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import com.b3dgs.lionheart.convert.Tables;
import com.b3dgs.lionheart.convert.level.OriginalMap;

/**
 * The map of the third cave, {@value #FILE} of docs/reference/formats: for each cell its tile of 2_2, with the usual
 * ground byte and the usual flags of this tile in world 2, as a map of the original.
 */
final class CaveMap
{
    /** Name of the table. */
    static final String FILE = "cave3-map.tsv";
    /** Width of the map, tiles. */
    static final int WIDTH = 264;
    /** Height of the map, tiles. */
    static final int HEIGHT = 64;
    /** Column of the x in the table, tiles. */
    private static final int COLUMN_X = 0;
    /** Column of the y in the table, tiles from the top. */
    private static final int COLUMN_Y = 1;
    /** Column of the tile. */
    private static final int COLUMN_TILE = 2;
    /** Column of the ground byte, hexadecimal. */
    private static final int COLUMN_GROUND = 3;
    /** Column of the flags, hexadecimal. */
    private static final int COLUMN_FLAGS = 4;
    /** Radix of the bytes. */
    private static final int HEX = 16;

    /**
     * Read the map.
     * 
     * @param formats The folder of the table.
     * @return The map.
     * @throws IOException If the table cannot be read or has not one row for each cell.
     */
    static OriginalMap read(Path formats) throws IOException
    {
        final List<String[]> rows = Tables.rows(formats.resolve(FILE));
        final int count = WIDTH * HEIGHT;
        if (rows.size() != count)
        {
            throw new IOException(FILE + ": " + rows.size() + " cells, expected " + count);
        }
        final int[] tiles = new int[count];
        final int[] flags = new int[count];
        final int[] grounds = new int[count];
        for (int i = 0; i < count; i++)
        {
            final String[] row = rows.get(i);
            if (Integer.parseInt(row[COLUMN_Y]) * WIDTH + Integer.parseInt(row[COLUMN_X]) != i)
            {
                throw new IOException(FILE + ": cell " + row[COLUMN_X] + "," + row[COLUMN_Y] + " at the row " + i);
            }
            tiles[i] = Integer.parseInt(row[COLUMN_TILE]);
            grounds[i] = Integer.parseInt(row[COLUMN_GROUND], HEX);
            flags[i] = Integer.parseInt(row[COLUMN_FLAGS], HEX);
        }
        return new OriginalMap(WIDTH, HEIGHT, tiles, flags, grounds);
    }

    /**
     * Create the helper, never used.
     */
    private CaveMap()
    {
        throw new UnsupportedOperationException();
    }
}
