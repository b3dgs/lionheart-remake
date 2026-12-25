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
package com.b3dgs.lionheart.convert.beginner;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.b3dgs.lionheart.convert.level.OriginalMap;
import com.b3dgs.lionheart.convert.level.Placement;

/**
 * The tables of a stage, beside this class (docs/remake/beginner.md, "Tables"):
 * 
 * <ul>
 * <li>{@code <stage>-map.tsv}: the tile, the ground and the flags of each cell drawn, x to the right and y down, with
 * the pixels its picture in the old remake has different from the tile;</li>
 * <li>{@code <stage>-objects.tsv}: the records of its objects, the columns of {@code original/entities.tsv} and the
 * object of the old remake they come from.</li>
 * </ul>
 */
final class BeginnerTables
{
    /** Suffix of the table of the map. */
    static final String MAP = "-map.tsv";
    /** Suffix of the table of the objects. */
    static final String OBJECTS = "-objects.tsv";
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
     * Read the map of a stage.
     * 
     * @param stage The stage, with a map of its own.
     * @param blank The tile of the cells that the table does not list, without ground nor flags.
     * @return The map.
     * @throws IOException If the table cannot be read, or has a cell outside the map.
     */
    static OriginalMap readMap(BeginnerStage stage, int blank) throws IOException
    {
        final int count = stage.width() * stage.height();
        final OriginalMap map = new OriginalMap(stage.width(),
                                                stage.height(),
                                                new int[count],
                                                new int[count],
                                                new int[count]);
        Arrays.fill(map.tiles(), blank);
        final String name = stage.stage().getName() + MAP;
        for (final String[] row : rows(name))
        {
            final int x = Integer.parseInt(row[COLUMN_X]);
            final int y = Integer.parseInt(row[COLUMN_Y]);
            if (x < 0 || y < 0 || x >= stage.width() || y >= stage.height())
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
     * Read the objects of a stage.
     * 
     * @param stage The stage.
     * @return The records, in the order of the table.
     * @throws IOException If the table cannot be read.
     */
    static List<Placement> readObjects(BeginnerStage stage) throws IOException
    {
        final List<Placement> objects = new ArrayList<>();
        for (final String[] row : rows(stage.stage().getName() + OBJECTS))
        {
            objects.add(Placement.of(row, 0));
        }
        return objects;
    }

    /**
     * Read the rows of a table, without its header nor its blank lines.
     * 
     * @param name The name of the table.
     * @return The rows, split by tab.
     * @throws IOException If there is no such table.
     */
    private static List<String[]> rows(String name) throws IOException
    {
        try (InputStream input = BeginnerTables.class.getResourceAsStream(name))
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
     * Private constructor.
     */
    private BeginnerTables()
    {
        throw new UnsupportedOperationException();
    }
}
