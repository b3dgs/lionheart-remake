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
import java.nio.file.Path;
import java.util.List;

import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionheart.convert.Tables;
import com.b3dgs.lionheart.convert.level.Ground;

/**
 * The tiles of {@code tiles.tsv}: the usual ground of each tile, the byte of a {@code .MAP} in hexadecimal with the
 * flags of the tile as a third digit ({@code 420}: the ground {@code 20}, the flag 4, damaging), and the tileset file
 * written from them, the collision of a tile decoded as for the worlds of the original ({@link Ground}).
 */
final class TileTable
{
    /** Size of a cell, pixels. */
    static final int CELL = 16;
    /** Columns of the picture of the tiles. */
    static final int COLUMNS = 20;
    /** Mask of the ground byte. */
    private static final int BYTE = 0xFF;
    /** Shift of the flags. */
    private static final int FLAGS_SHIFT = 8;
    /** Column of the kind. */
    private static final int KIND = 1;
    /** Column of the ground. */
    private static final int GROUND = 5;

    /** The kind of each tile. */
    private final String[] kinds;
    /** The ground byte of each tile. */
    private final int[] grounds;
    /** The flags of each tile, the marks of the game ({@link com.b3dgs.lionheart.core.Marks}). */
    private final int[] flags;

    /**
     * Read the table.
     * 
     * @param file The file {@code tiles.tsv}.
     * @throws IOException If it cannot be read, or a tile is missing or out of its order.
     */
    TileTable(Path file) throws IOException
    {
        super();

        final List<String[]> rows = Tables.rows(file);
        kinds = new String[rows.size()];
        grounds = new int[rows.size()];
        flags = new int[rows.size()];
        for (int i = 0; i < rows.size(); i++)
        {
            final String[] row = rows.get(i);
            if (Integer.parseInt(row[0]) != i)
            {
                throw new IOException("Tile " + i + " expected in " + file + ", found " + row[0]);
            }
            final int value = Integer.parseInt(row[GROUND], CellGrid.HEXADECIMAL);
            kinds[i] = row[KIND];
            grounds[i] = value & BYTE;
            flags[i] = value >>> FLAGS_SHIFT;
        }
    }

    /**
     * Get the number of tiles.
     * 
     * @return The number of tiles, the empty tile 0 included.
     */
    int size()
    {
        return grounds.length;
    }

    /**
     * Get the kind of a tile.
     * 
     * @param tile The tile.
     * @return Its kind: {@code flat}, {@code rise}, {@code tree}...
     */
    String getKind(int tile)
    {
        return kinds[tile];
    }

    /**
     * Get the usual ground byte of a tile.
     * 
     * @param tile The tile.
     * @return The ground byte.
     */
    int getGround(int tile)
    {
        return grounds[tile];
    }

    /**
     * Get the flags of a tile.
     * 
     * @param tile The tile.
     * @return The flags, the marks of the game.
     */
    int getFlags(int tile)
    {
        return flags[tile];
    }

    /**
     * Write the tileset file.
     * 
     * @param image The key of the picture of the tiles.
     * @param rows The rows of the picture, in tiles.
     * @return The bytes of the file, of the format {@code lionengine.tileset}.
     */
    byte[] write(String image, int rows)
    {
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name("format").value("lionengine.tileset");
        writer.name("version").value(1);
        writer.name("image").value(image);
        writer.name("cellWidth").value(CELL);
        writer.name("cellHeight").value(CELL);
        writer.name("columns").value(COLUMNS);
        writer.name("rows").value(rows);
        writer.name("tiles").beginArray();
        for (int tile = 1; tile < grounds.length; tile++)
        {
            final Ground ground = Ground.decode(grounds[tile]);
            if (!ground.isEmpty() || flags[tile] != 0)
            {
                writeTile(writer, tile, ground);
            }
        }
        writer.endArray();
        writer.endObject();
        return writer.toBytes();
    }

    /**
     * Write a tile of the tileset file.
     * 
     * @param writer The writer.
     * @param tile The tile.
     * @param ground Its collision.
     */
    private void writeTile(JsonWriter writer, int tile, Ground ground)
    {
        writer.beginObject();
        writer.name("tile").value(tile);
        if (ground.slope())
        {
            writer.name("collision").value("slope");
            writer.name("slopeLeft").value(ground.left());
            writer.name("slopeRight").value(ground.right());
        }
        if (ground.sides() != 0)
        {
            writer.name("sides").beginArray();
            for (final String side : ground.sideNames())
            {
                writer.value(side);
            }
            writer.endArray();
        }
        if (flags[tile] != 0)
        {
            writer.name("marks").beginArray();
            for (int mark = 0; mark < Integer.SIZE; mark++)
            {
                if ((flags[tile] & 1 << mark) != 0)
                {
                    writer.value(mark);
                }
            }
            writer.endArray();
        }
        writer.endObject();
    }
}
