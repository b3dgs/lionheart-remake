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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.b3dgs.lionengine.JsonWriter;

/**
 * The usual collision of the tiles of a tileset (docs/requirements.md, section 7, "Collision from the tile"): for
 * each tile, the ground byte it has most often in the maps that use the tileset, the lowest of the bytes when
 * several have it as often, and the flags every cell of the tile has.
 * 
 * <p>
 * The collision of a tile is written in the tileset file in the form of the engine: a slope, or the solid sides. The
 * flags are the marks of the tile, numbered as in {@link #ROPE} to {@link #DESTRUCTIBLE}.
 */
public final class Tilesets
{
    /** Mark of a rope. */
    public static final int ROPE = 0;
    /** Mark of an edge that can be climbed. */
    public static final int CLIMBING = 1;
    /** Mark of a cell that hurts. */
    public static final int DAMAGING = 2;
    /** Mark of a cell that kills. */
    public static final int DEADLY = 3;
    /** Mark of a cell that can be destroyed. */
    public static final int DESTRUCTIBLE = 4;
    /** Size of a cell, pixels. */
    private static final int CELL = 16;
    /** Every flag. */
    private static final int ALL_FLAGS = 0x1F;

    /** The ground byte most frequent of each tile. */
    private final Map<Integer, Integer> grounds = new HashMap<>();
    /** The flags every cell of each tile has. */
    private final Map<Integer, Integer> marks = new HashMap<>();

    /**
     * Learn the usual collision from the maps of a tileset, each map once.
     * 
     * @param maps The maps that use the tileset.
     */
    public Tilesets(List<OriginalMap> maps)
    {
        super();

        final Map<Integer, Map<Integer, Integer>> counts = new HashMap<>();
        for (final OriginalMap map : maps)
        {
            for (int i = 0; i < map.tiles().length; i++)
            {
                final int tile = map.tiles()[i];
                counts.computeIfAbsent(tile, key -> new HashMap<>()).merge(map.grounds()[i], 1, Integer::sum);
                marks.merge(tile, map.flags()[i], (a, b) -> a & b);
            }
        }
        for (final Map.Entry<Integer, Map<Integer, Integer>> entry : counts.entrySet())
        {
            int best = -1;
            int count = 0;
            for (final Map.Entry<Integer, Integer> ground : entry.getValue().entrySet())
            {
                if (ground.getValue() > count || ground.getValue() == count && ground.getKey() < best)
                {
                    best = ground.getKey();
                    count = ground.getValue();
                }
            }
            grounds.put(entry.getKey(), Integer.valueOf(best));
        }
    }

    /**
     * Get the usual ground byte of a tile.
     * 
     * @param tile The tile.
     * @return The ground byte, {@code 0} for a tile that no map uses.
     */
    public int getGround(int tile)
    {
        return grounds.getOrDefault(tile, Integer.valueOf(0));
    }

    /**
     * Get the flags that every cell of a tile has: the marks of the tile in the tileset.
     * 
     * @param tile The tile.
     * @return The flags, {@code 0} for a tile that no map uses.
     */
    public int getMarks(int tile)
    {
        return marks.getOrDefault(tile, Integer.valueOf(0)) & ALL_FLAGS;
    }

    /**
     * Get the tiles that have a collision or marks.
     * 
     * @return The tile numbers, sorted.
     */
    private List<Integer> getTiles()
    {
        final List<Integer> tiles = new ArrayList<>();
        for (final Map.Entry<Integer, Integer> entry : new TreeMap<>(grounds).entrySet())
        {
            if (!Ground.decode(entry.getValue()).isEmpty() || getMarks(entry.getKey()) != 0)
            {
                tiles.add(entry.getKey());
            }
        }
        return tiles;
    }

    // CHECKSTYLE OFF: ExecutableStatementCount
    /**
     * Write the tileset file.
     * 
     * @param image The key of the picture of the tiles.
     * @param columns The columns of the picture, in tiles.
     * @param rows The rows of the picture, in tiles.
     * @return The bytes of the file, of the format {@code lionengine.tileset}.
     */
    public byte[] write(String image, int columns, int rows)
    {
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name("format").value("lionengine.tileset");
        writer.name("version").value(1);
        writer.name("image").value(image);
        writer.name("cellWidth").value(CELL);
        writer.name("cellHeight").value(CELL);
        writer.name("columns").value(columns);
        writer.name("rows").value(rows);
        writer.name("tiles").beginArray();
        for (final int tile : getTiles())
        {
            writeTile(writer, tile);
        }
        writer.endArray();
        writer.endObject();
        return writer.toBytes();
    }
    // CHECKSTYLE ON: ExecutableStatementCount

    /**
     * Write a tile of the tileset file.
     * 
     * @param writer The writer.
     * @param tile The tile.
     */
    private void writeTile(JsonWriter writer, int tile)
    {
        final Ground ground = Ground.decode(getGround(tile));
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
        writeMarks(writer, getMarks(tile));
        writer.endObject();
    }

    /**
     * Write the marks of a tile, if any.
     * 
     * @param writer The writer.
     * @param flags The mark flags.
     */
    private static void writeMarks(JsonWriter writer, int flags)
    {
        if (flags != 0)
        {
            writer.name("marks").beginArray();
            for (int mark = 0; mark < Integer.SIZE; mark++)
            {
                if ((flags & 1 << mark) != 0)
                {
                    writer.value(mark);
                }
            }
            writer.endArray();
        }
    }
}
