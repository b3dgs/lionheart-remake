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
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * The places where the replacement of a ground by the usual one of its tile (docs/requirements.md, section 7,
 * "Collision from the tile") would make a floor or a slope appear, disappear or change: the cells that keep the floor
 * of the original as a mark ({@code Marks.FLOOR}, written by {@link Levels}), the table of {@code docs/levels.md}, for
 * the owner to look at when the stage is played.
 * 
 * <p>
 * Run it with the original folder and the document as arguments to write the table again below the marker.
 */
public final class Replacements
{
    /** The line of the document after which the table is written. */
    public static final String MARKER = "<!-- table written by convert.level.Replacements: do not edit below -->";

    /** Separator of the cells of a line of the table. */
    private static final String SEPARATOR = " | ";

    /** What a cell becomes. */
    private enum Change
    {
        /** A floor where there was none. */
        FLOOR_APPEARS("floor appears"),
        /** A slope where there was none. */
        SLOPE_APPEARS("slope appears"),
        /** A floor that was there is gone. */
        FLOOR_DISAPPEARS("floor disappears"),
        /** A slope that was there is gone. */
        SLOPE_DISAPPEARS("slope disappears"),
        /** A slope and a floor of another shape. */
        SLOPE_CHANGES("slope changes");

        /** The words of the table. */
        private final String text;

        /**
         * Create the change.
         * 
         * @param text The words of the table.
         */
        Change(String text)
        {
            this.text = text;
        }
    }

    /**
     * Get the table.
     * 
     * @param original The folder of the original.
     * @return The lines of the table, with the counts.
     * @throws IOException If a file cannot be read.
     */
    public static String report(Path original) throws IOException
    {
        final Material material = Material.read(original);
        final StringBuilder table = new StringBuilder();
        final int[] counts = new int[2];
        for (final Stage stage : Stage.ALL)
        {
            final Tilesets tileset = material.tilesets().get(stage.tileset());
            final OriginalMap normal = material.maps().get(stage.id() + "/0");
            table.append(map(stage.id(), normal, tileset, counts));
            final OriginalMap hard = material.maps().get(stage.id() + "/1");
            if (hard != null && !hard.sameCells(normal))
            {
                table.append(map(stage.id() + "h", hard, tileset, counts));
            }
        }
        return "Cells that keep the floor of the original as a mark, since the usual collision of their tile would make"
               + " their floor or slope appear, disappear or change (what is written below): " + counts[0]
               + ". Cells whose walls or ceiling change to those of their tile, not listed: " + counts[1]
               + ".\n\n| Map | x | y | Cells | What |\n|---|---|---|---|---|\n" + table;
    }

    /**
     * Get the lines of a map, from the top row.
     * 
     * @param name The name of the map.
     * @param map The map.
     * @param tileset The usual collision.
     * @param counts Receives the cells that change: floors and slopes, then walls and ceilings.
     * @return The lines.
     */
    private static String map(String name, OriginalMap map, Tilesets tileset, int[] counts)
    {
        final List<String> rows = new ArrayList<>();
        for (int ty = map.height() - 1; ty >= 0; ty--)
        {
            counts[0] += row(map, tileset, name, ty, rows);
            counts[1] += walls(map, tileset, ty);
        }
        final StringBuilder lines = new StringBuilder();
        for (final String row : rows)
        {
            lines.append(row).append('\n');
        }
        return lines.toString();
    }

    /**
     * Find the changes of a row, grouped in runs of the same change.
     * 
     * @param map The map.
     * @param tileset The usual collision.
     * @param name The name of the map.
     * @param ty The row from the top.
     * @param rows Receives a line for each run.
     * @return The cells that change.
     */
    private static int row(OriginalMap map, Tilesets tileset, String name, int ty, List<String> rows)
    {
        int count = 0;
        Change run = null;
        int start = 0;
        for (int tx = 0; tx <= map.width(); tx++)
        {
            final Change change = tx > 0 && tx < map.width() - 1 ? change(map, tileset, tx, ty) : null;
            if (change != run)
            {
                if (run != null)
                {
                    final String y = String.valueOf(map.height() - 1 - ty);
                    final String width = String.valueOf(tx - start);
                    rows.add("| " + String.join(SEPARATOR, name, String.valueOf(start), y, width, run.text) + " |");
                }
                run = change;
                start = tx;
            }
            if (change != null)
            {
                count++;
            }
        }
        return count;
    }

    /**
     * Count the cells of a row whose walls or ceiling change.
     * 
     * @param map The map.
     * @param tileset The usual collision.
     * @param ty The row from the top.
     * @return The cells that change.
     */
    private static int walls(OriginalMap map, Tilesets tileset, int ty)
    {
        int count = 0;
        for (int tx = 1; tx < map.width() - 1; tx++)
        {
            final int at = map.index(tx, ty);
            final int usual = tileset.getGround(map.tiles()[at]);
            if (map.grounds()[at] != usual && sides(map.grounds()[at]) != sides(usual))
            {
                count++;
            }
        }
        return count;
    }

    /**
     * Get the walls and the ceiling of a ground byte.
     * 
     * @param ground The ground byte.
     * @return The solid sides but the top.
     */
    private static int sides(int ground)
    {
        return Ground.decode(ground).sides() & ~Ground.TOP;
    }

    /**
     * Get what a cell becomes.
     * 
     * @param map The map.
     * @param tileset The usual collision.
     * @param tx The column.
     * @param ty The row from the top.
     * @return The change, {@code null} for none.
     */
    private static Change change(OriginalMap map, Tilesets tileset, int tx, int ty)
    {
        final int at = map.index(tx, ty);
        final int usualGround = tileset.getGround(map.tiles()[at]);
        if (map.grounds()[at] == usualGround)
        {
            return null;
        }
        return change(Ground.decode(map.grounds()[at]), Ground.decode(usualGround));
    }

    /**
     * Tell if the usual collision of a tile makes the floor of a cell appear, disappear or change its shape: the cells
     * of the table, which keep the floor of the original as a mark ({@link Levels}).
     * 
     * @param original The ground byte of the cell.
     * @param usual The usual ground byte of its tile.
     * @return {@code true} if the floor changes.
     */
    static boolean changesFloor(int original, int usual)
    {
        return original != usual && change(Ground.decode(original), Ground.decode(usual)) != null;
    }

    // CHECKSTYLE OFF: CyclomaticComplexity
    /**
     * Get what a collision becomes when replaced.
     * 
     * @param original The collision of the original.
     * @param usual The usual collision of the tile.
     * @return The change, {@code null} for none.
     */
    private static Change change(Ground original, Ground usual)
    {
        final Change change;
        if (!original.hasFloor() && usual.hasFloor())
        {
            change = usual.slope() ? Change.SLOPE_APPEARS : Change.FLOOR_APPEARS;
        }
        else if (original.hasFloor() && !usual.hasFloor())
        {
            change = original.slope() ? Change.SLOPE_DISAPPEARS : Change.FLOOR_DISAPPEARS;
        }
        else if (changesShape(original, usual))
        {
            change = Change.SLOPE_CHANGES;
        }
        else
        {
            change = null;
        }
        return change;
    }
    // CHECKSTYLE ON: CyclomaticComplexity

    /**
     * Check if a floor of the original changes its shape when replaced.
     * 
     * @param original The collision of the original.
     * @param usual The usual collision of the tile.
     * @return {@code true} if the original has a floor, a slope on a side, of another shape.
     */
    private static boolean changesShape(Ground original, Ground usual)
    {
        return original.hasFloor() && (original.slope() || usual.slope()) && !sameShape(original, usual);
    }

    /**
     * Check if two collisions have the same floor.
     * 
     * @param a The first.
     * @param b The second.
     * @return {@code true} if both are slopes of the same heights, or both flat floors.
     */
    private static boolean sameShape(Ground a, Ground b)
    {
        return a.slope() == b.slope() && Double.compare(a.left(), b.left()) == 0
               && Double.compare(a.right(), b.right()) == 0;
    }

    /**
     * Write the table below the marker of a document.
     * 
     * @param args The folder of the original, and the document.
     * @throws UncheckedIOException If a file cannot be read or written.
     */
    public static void main(String[] args) // CHECKSTYLE IGNORE LINE: TrailingComment|UncommentedMain
    {
        final Path document = Path.of(args[1]);
        try
        {
            final String text = Files.readString(document, StandardCharsets.UTF_8);
            final String head = text.substring(0, text.indexOf(MARKER) + MARKER.length());
            Files.writeString(document, head + "\n\n" + report(Path.of(args[0])), StandardCharsets.UTF_8);
        }
        catch (final IOException exception)
        {
            throw new UncheckedIOException(exception);
        }
    }

    /**
     * Private constructor.
     */
    private Replacements()
    {
        throw new UnsupportedOperationException();
    }
}
