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
package com.b3dgs.lionheart.convert.underworld;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.w3c.dom.Element;

import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionheart.convert.OldXml;

/**
 * The collision of the tiles of the old remake, by group (docs/remake/underworld.md, "Collision of the tiles"), written
 * as the tileset file of the engine. A tile has the number of its map: its place in the sheet of the old remake plus 1.
 */
final class OldGroups
{
    /** The group whose floor is the bottom of its cell: the top of the cell under it. */
    private static final String GROUND = "ground";
    /** The top of a cell. */
    private static final String TOP = "top";
    /** The bottom of a cell. */
    private static final String BOTTOM = "bottom";
    /** The left side of a cell. */
    private static final String LEFT = "left";
    /** The right side of a cell. */
    private static final String RIGHT = "right";
    // CHECKSTYLE OFF: MagicNumber
    /** The collision of each group. */
    private static final Map<String, Group> GROUPS = Map.ofEntries(Map.entry(GROUND, Group.NONE),
                                                                   Map.entry("ground7", Group.slope(8, 8)),
                                                                   Map.entry("ground15", Group.sides(TOP)),
                                                                   Map.entry("incline7_1_left", Group.slope(-8, 8)),
                                                                   Map.entry("incline7_2_left", Group.slope(8, 24)),
                                                                   Map.entry("incline7_1_right", Group.slope(8, -8)),
                                                                   Map.entry("incline7_2_right", Group.slope(24, 8)),
                                                                   Map.entry("horizontal", Group.sides(BOTTOM)),
                                                                   Map.entry("left_vertical", Group.sides(LEFT)),
                                                                   Map.entry("right_vertical", Group.sides(RIGHT)),
                                                                   Map.entry("left_horizontal",
                                                                             Group.sides(LEFT, BOTTOM)),
                                                                   Map.entry("right_horizontal",
                                                                             Group.sides(RIGHT, BOTTOM)));

    // CHECKSTYLE ON: MagicNumber
    /** The group of each tile that has one. */
    private final Map<Integer, Group> tiles = new TreeMap<>();

    /**
     * Read the groups.
     * 
     * @param file The file of the groups.
     * @throws IOException If the file cannot be read, or gives a tile to an unknown group.
     */
    OldGroups(Path file) throws IOException
    {
        super();

        for (final Element element : OldXml.getAll(OldXml.read(file), "lionengine:group"))
        {
            final String name = element.getAttribute("name");
            for (final Element tile : OldXml.getAll(element, "lionengine:tile"))
            {
                final Group group = GROUPS.get(name);
                if (group == null)
                {
                    throw new IOException(file + ": unknown group " + name);
                }
                tiles.put(Integer.valueOf(Integer.parseInt(tile.getAttribute("number")) + 1), group);
            }
        }
    }

    /**
     * Get the number of tiles that have a group.
     * 
     * @return The number.
     */
    int getCount()
    {
        return tiles.size();
    }

    /**
     * Tell if a tile has a floor.
     * 
     * @param tile The tile of a map.
     * @return {@code true} with a floor.
     */
    boolean isFloor(int tile)
    {
        final Group group = tiles.get(Integer.valueOf(tile));
        return isGround(tile) || group != null && (group.slope() || group.sides().contains(TOP));
    }

    /**
     * Tell if the floor of a tile is the bottom of its cell, the top of the cell under it.
     * 
     * @param tile The tile of a map.
     * @return {@code true} if it is.
     */
    boolean isGround(int tile)
    {
        return Group.NONE.equals(tiles.get(Integer.valueOf(tile)));
    }

    /**
     * Tell if a tile has a ceiling.
     * 
     * @param tile The tile of a map.
     * @return {@code true} with a ceiling.
     */
    boolean isCeiling(int tile)
    {
        final Group group = tiles.get(Integer.valueOf(tile));
        return group != null && group.sides().contains(BOTTOM);
    }

    /**
     * Write the tileset file.
     * 
     * @param image The key of the picture of the tiles.
     * @param columns The columns of the picture, in tiles.
     * @param rows The rows of the picture, in tiles.
     * @return The bytes of the file, of the format {@code lionengine.tileset}.
     */
    byte[] write(String image, int columns, int rows)
    {
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name("format").value("lionengine.tileset");
        writer.name("version").value(1);
        writer.name("image").value(image);
        writer.name("cellWidth").value(OldMap.TILE);
        writer.name("cellHeight").value(OldMap.TILE);
        writer.name("columns").value(columns);
        writer.name("rows").value(rows);
        writer.name("tiles").beginArray();
        for (final Map.Entry<Integer, Group> tile : tiles.entrySet())
        {
            if (!isGround(tile.getKey().intValue()))
            {
                writeTile(writer, tile.getKey().intValue(), tile.getValue());
            }
        }
        writer.endArray();
        writer.endObject();
        return writer.toBytes();
    }

    /**
     * Write a tile.
     * 
     * @param writer The writer.
     * @param tile The tile.
     * @param group Its group.
     */
    private static void writeTile(JsonWriter writer, int tile, Group group)
    {
        writer.beginObject();
        writer.name("tile").value(tile);
        if (group.slope())
        {
            writer.name("collision").value("slope");
            writer.name("slopeLeft").value(group.left());
            writer.name("slopeRight").value(group.right());
        }
        if (!group.sides().isEmpty())
        {
            writer.name("sides").beginArray();
            for (final String side : group.sides())
            {
                writer.value(side);
            }
            writer.endArray();
        }
        writer.endObject();
    }

    /**
     * The collision of a group: a floor, the line between its heights at the left and at the right of the cell, or the
     * solid sides of the cell.
     * 
     * @param slope {@code true} for a floor inside the cell.
     * @param left The height of the floor at the left, a fraction of the cell from its bottom.
     * @param right The height of the floor at the right.
     * @param sides The names of the solid sides.
     */
    private record Group(boolean slope, double left, double right, List<String> sides)
    {
        /** No collision in the cell itself. */
        static final Group NONE = new Group(false, 0.0, 0.0, List.of());

        /**
         * Create a floor inside a cell. The hero of the old remake has his feet on a row of pixels, whose top is the
         * floor: the row 7 gives 8.
         * 
         * @param left The height at the left, pixels from the bottom of the cell.
         * @param right The height at the right.
         * @return The group.
         */
        static Group slope(int left, int right)
        {
            return new Group(true, (double) left / OldMap.TILE, (double) right / OldMap.TILE, List.of());
        }

        /**
         * Create solid sides.
         * 
         * @param sides The names of the sides.
         * @return The group.
         */
        static Group sides(String... sides)
        {
            return new Group(false, 0.0, 0.0, List.of(sides));
        }
    }
}
