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

import java.util.List;
import java.util.regex.Pattern;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelLayer;
import com.b3dgs.lionengine.level.LevelReferences;
import com.b3dgs.lionengine.level.LevelWriter;
import com.b3dgs.lionengine.level.TileLayer;

/**
 * The files of the editor that let a new stage of the Desert be drawn (docs/remake/desert.md, "Files"): the pieces of
 * {@code pieces.tsv} as the blocks of a {@code lionengine.blocks} file, and the catalogue of {@code catalogue.tsv},
 * every tile next to its neighbours, as a level whose pairs of tiles the brush learns.
 */
final class BrushFiles
{
    /** Column of the name of a piece. */
    private static final int NAME = 0;
    /** Column of the kind of a piece. */
    private static final int KIND = 1;
    /** Column of the tiles of a piece. */
    private static final int TILES = 4;
    /** Separator of the rows of a piece. */
    private static final Pattern ROWS = Pattern.compile("\\|");
    /** Separator of the cells of a row. */
    private static final Pattern CELLS = Pattern.compile(" +");
    /** An empty cell of a row. */
    private static final String EMPTY = ".";

    /**
     * Write the blocks file of the pieces.
     * 
     * @param tileset The key of the tileset.
     * @param pieces The rows of {@code pieces.tsv}.
     * @return The bytes.
     */
    static byte[] writeBlocks(String tileset, List<String[]> pieces)
    {
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name("format").value("lionengine.blocks");
        writer.name("version").value(1);
        writer.name("tileset").value(tileset);
        writer.name("blocks").beginArray();
        for (final String[] piece : pieces)
        {
            writer.beginObject();
            writer.name("name").value(piece[KIND] + "-" + piece[NAME]);
            writer.name("rows").beginArray();
            final String[] rows = ROWS.split(piece[TILES]);
            for (int i = rows.length - 1; i >= 0; i--)
            {
                writer.value(getRow(rows[i]));
            }
            writer.endArray();
            writer.endObject();
        }
        writer.endArray();
        writer.endObject();
        return writer.toBytes();
    }

    /**
     * Get a row of a piece as a row of a level: the tile 0 is an empty cell.
     * 
     * @param row The tiles of the row, separated by spaces.
     * @return The row.
     */
    private static String getRow(String row)
    {
        final StringBuilder builder = new StringBuilder();
        for (final String cell : CELLS.split(row.trim()))
        {
            if (!builder.isEmpty())
            {
                builder.append(' ');
            }
            builder.append("0".equals(cell) ? EMPTY : cell);
        }
        return builder.toString();
    }

    /**
     * Write the level of the catalogue.
     * 
     * @param tiles Its tile layer.
     * @return The bytes.
     */
    static byte[] writeCatalogue(TileLayer tiles)
    {
        return new LevelWriter().write(new Level(tiles.width(),
                                                 tiles.height(),
                                                 1.0,
                                                 List.<LevelLayer>of(tiles),
                                                 new JsonReader().read("{}", "properties").asObject(),
                                                 LevelReferences.NONE));
    }

    /**
     * Create the helper, never used.
     */
    private BrushFiles()
    {
        throw new UnsupportedOperationException();
    }
}
