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
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import com.b3dgs.lionengine.JsonWriter;

/**
 * The usual collision of the tiles of a tileset (docs/requirements.md, section 7, "Collision from the tile"): for
 * each tile, the ground byte it has most often in the maps that use the tileset, the lowest of the bytes when
 * several have it as often, and the flags every cell of the tile has.
 * 
 * <p>
 * The collision of a tile is written in the tileset file in the form of the engine: a slope, or the solid sides. The
 * flags are the marks of the tile, numbered as in {@link #ROPE} to {@link #DESTRUCTIBLE}.
 * </p>
 * 
 * <p>
 * A cell whose floor the usual collision would make appear, disappear or change its slope (the table of
 * {@link Replacements}) keeps the collision of the original (owner's playtest of 2026-12-20: the flat ground before
 * the slide of 1_2, the red pit of 3_3 and the spikes on the slopes of world 1 were crossed): its tile becomes a
 * variant, a copy of the picture of the tile after the cells of the picture, with the ground byte of the cell as its
 * collision and the marks of its tile. Only the walls and the ceilings of the other cells are replaced.
 * </p>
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
    /** Bits of a ground byte in the key of a variant. */
    private static final int GROUND_BITS = 8;
    /** Mask of a ground byte in the key of a variant. */
    private static final int GROUND_MASK = 0xFF;

    /** The ground byte most frequent of each tile. */
    private final Map<Integer, Integer> grounds = new HashMap<>();
    /** The flags every cell of each tile has. */
    private final Map<Integer, Integer> marks = new HashMap<>();
    /** The tile of each variant, by its key {@code tile << 8 | ground}. */
    private final Map<Integer, Integer> variants = new TreeMap<>();
    /** The cells of the picture of the tiles: the first variant. */
    private final int cells;

    /**
     * Learn the usual collision from the maps of a tileset, each map once, without variant.
     * 
     * @param maps The maps that use the tileset.
     */
    public Tilesets(List<OriginalMap> maps)
    {
        this(maps, 0);
    }

    /**
     * Learn the usual collision from the maps of a tileset, each map once, and the variants of the cells whose floor
     * it would change, numbered from the cells of the picture.
     * 
     * @param maps The maps that use the tileset.
     * @param cells The cells of the picture of the tiles, {@code 0} for no variant.
     */
    public Tilesets(List<OriginalMap> maps, int cells)
    {
        super();

        this.cells = cells;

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
        if (cells > 0)
        {
            findVariants(maps);
        }
    }

    /**
     * Find the variants: the tile and ground byte of each cell, but the borders, whose floor the usual collision
     * changes, numbered in the order of their tile, then their ground byte.
     * 
     * @param maps The maps that use the tileset.
     */
    private void findVariants(List<OriginalMap> maps)
    {
        final Set<Integer> keys = new TreeSet<>();
        for (final OriginalMap map : maps)
        {
            for (int ty = 0; ty < map.height(); ty++)
            {
                findVariants(map, ty, keys);
            }
        }
        int next = cells;
        for (final Integer key : keys)
        {
            variants.put(key, Integer.valueOf(next));
            next++;
        }
    }

    /**
     * Find the variants of a row of a map, but its borders.
     * 
     * @param map The map.
     * @param ty The row from the top.
     * @param keys Receives the key of each variant, {@code tile << 8 | ground}.
     */
    private void findVariants(OriginalMap map, int ty, Set<Integer> keys)
    {
        for (int tx = 1; tx < map.width() - 1; tx++)
        {
            final int at = map.index(tx, ty);
            final int tile = map.tiles()[at];
            final int ground = map.grounds()[at];
            if (Replacements.changesFloor(ground, getGround(tile)))
            {
                keys.add(Integer.valueOf(tile << GROUND_BITS | ground));
            }
        }
    }

    /**
     * Get the tile of a cell of a map: its variant when the usual collision changes its floor, else the tile (always
     * the tile on the first and last columns, the borders).
     * 
     * @param map The map.
     * @param tx The column.
     * @param ty The row from the top.
     * @return The tile of the level file.
     */
    public int getTile(OriginalMap map, int tx, int ty)
    {
        final int at = map.index(tx, ty);
        final int tile = map.tiles()[at];
        if (tx == 0 || tx == map.width() - 1)
        {
            return tile;
        }
        final Integer variant = variants.get(Integer.valueOf(tile << GROUND_BITS | map.grounds()[at]));
        return variant == null ? tile : variant.intValue();
    }

    /**
     * Get the cells of the picture of the tiles: the number of the first variant.
     * 
     * @return The cells, {@code 0} without variant.
     */
    public int getCells()
    {
        return cells;
    }

    /**
     * Get the variants: the tile of the picture each copies, in the order of their numbers from the cells of the
     * picture.
     * 
     * @return The tiles copied, empty for none.
     */
    public List<Integer> getVariantTiles()
    {
        final List<Integer> tiles = new ArrayList<>();
        for (final Integer key : variants.keySet())
        {
            tiles.add(Integer.valueOf(key.intValue() >>> GROUND_BITS));
        }
        return tiles;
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
            writeTile(writer, tile, getGround(tile), getMarks(tile));
        }
        for (final Map.Entry<Integer, Integer> variant : variants.entrySet())
        {
            final int key = variant.getKey().intValue();
            writeTile(writer, variant.getValue().intValue(), key & GROUND_MASK, getMarks(key >>> GROUND_BITS));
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
     * @param groundByte The ground byte of its collision.
     * @param flags The flags of its marks.
     */
    private static void writeTile(JsonWriter writer, int tile, int groundByte, int flags)
    {
        final Ground ground = Ground.decode(groundByte);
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
        writeMarks(writer, flags);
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
