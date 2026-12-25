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
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A placed object of {@code original/entities.tsv} and the types of {@code original/enemies.tsv}.
 * 
 * @param number The number of the record in its file, from 1.
 * @param enemy The index in the types of the world, negative for a place without an object.
 * @param x The left of the area, pixels of the map.
 * @param y The top of the area, pixels of the map, down.
 * @param x2 The right of the area.
 * @param y2 The bottom of the area.
 * @param attached The record it is attached to, from 1, {@code 0} for none.
 * @param delay The initial delay, steps.
 * @param flags The flags.
 * @param params The parameters.
 */
public record Placement(int number, int enemy, int x, int y, int x2, int y2, int attached, int delay, int flags,
                        int[] params)
{
    /** Type of the revive point: start, checkpoint and exit (docs/reference/specs/objects-common.md). */
    public static final int REVIVE = 12;
    /** Parameter of the start of the hero. */
    public static final int START = 9999;
    /** Parameter of the entry to the secret stage, and of its return. */
    public static final int SECRET = -8888;
    /** Separator of the columns. */
    private static final String TAB = "\t";
    /** Separator of a stage and its version. */
    private static final String SLASH = "/";
    /** Number of the columns of {@code entities.tsv}. */
    private static final int COLUMNS = 12;
    /** Index of the column of the record number in {@code entities.tsv}. */
    private static final int COLUMN_RECORD = 2;
    /** Index of the column of the enemy index in {@code entities.tsv}. */
    private static final int COLUMN_ENEMY = 3;
    /** Index of the column of the left of the area in {@code entities.tsv}. */
    private static final int COLUMN_X = 4;
    /** Index of the column of the top of the area in {@code entities.tsv}. */
    private static final int COLUMN_Y = 5;
    /** Index of the column of the right of the area in {@code entities.tsv}. */
    private static final int COLUMN_X2 = 6;
    /** Index of the column of the bottom of the area in {@code entities.tsv}. */
    private static final int COLUMN_Y2 = 7;
    /** Index of the column of the attached record in {@code entities.tsv}. */
    private static final int COLUMN_ATTACHED = 8;
    /** Index of the column of the initial delay in {@code entities.tsv}. */
    private static final int COLUMN_DELAY = 9;
    /** Index of the column of the flags, in hexadecimal in {@code entities.tsv}. */
    private static final int COLUMN_FLAGS = 10;
    /** Index of the column of the parameters, separated by spaces in {@code entities.tsv}. */
    private static final int COLUMN_PARAMS = 11;

    // CHECKSTYLE OFF: MagicNumber
    /**
     * Read the objects of every stage.
     * 
     * @param original The folder of the original.
     * @return The objects by stage, hard flag ({@code 0} or {@code 1}) and then in the order of the records:
     *         the key is {@code stage + "/" + hard}.
     * @throws IOException If the file cannot be read.
     */
    public static Map<String, List<Placement>> read(Path original) throws IOException
    {
        final Map<String, List<Placement>> result = new HashMap<>();
        final List<String> lines = Files.readAllLines(original.resolve("entities.tsv"));
        for (final String line : lines.subList(1, lines.size()))
        {
            final String[] cells = line.split(TAB, -1);
            if (cells.length != COLUMNS)
            {
                throw new IOException("entities.tsv: " + cells.length + " columns in " + line);
            }
            result.computeIfAbsent(cells[0] + SLASH + cells[1], key -> new ArrayList<>()).add(of(cells, COLUMN_RECORD));
        }
        return result;
    }

    /**
     * Read a record from the cells of a table: its number, enemy, area, attached record, delay, flags in hexadecimal
     * and parameters separated by spaces.
     * 
     * @param cells The cells of a row.
     * @param first The index of the cell of its number.
     * @return The object.
     */
    public static Placement of(String[] cells, int first)
    {
        final int shift = first - COLUMN_RECORD;
        final String paras = cells[COLUMN_PARAMS + shift].trim();
        final int[] params;
        if (paras.isEmpty())
        {
            params = new int[0];
        }
        else
        {
            final String[] values = paras.split(" ");
            params = new int[values.length];
            for (int i = 0; i < values.length; i++)
            {
                params[i] = Integer.parseInt(values[i]);
            }
        }
        return new Placement(Integer.parseInt(cells[COLUMN_RECORD + shift]),
                             Integer.parseInt(cells[COLUMN_ENEMY + shift]),
                             Integer.parseInt(cells[COLUMN_X + shift]),
                             Integer.parseInt(cells[COLUMN_Y + shift]),
                             Integer.parseInt(cells[COLUMN_X2 + shift]),
                             Integer.parseInt(cells[COLUMN_Y2 + shift]),
                             Integer.parseInt(cells[COLUMN_ATTACHED + shift]),
                             Integer.parseInt(cells[COLUMN_DELAY + shift]),
                             Integer.parseInt(cells[COLUMN_FLAGS + shift], 16),
                             params);
    }
    // CHECKSTYLE ON: MagicNumber

    /**
     * Read the types of the objects.
     * 
     * @param original The folder of the original.
     * @return The type ({@code tactic}) of each enemy, by set name and then enemy index: the key is
     *         {@code set + "/" + enemy}.
     * @throws IOException If the file cannot be read.
     */
    public static Map<String, Integer> readTypes(Path original) throws IOException
    {
        final Map<String, Integer> types = new HashMap<>();
        final List<String> lines = Files.readAllLines(original.resolve("enemies.tsv"));
        for (final String line : lines.subList(1, lines.size()))
        {
            final String[] cells = line.split(TAB, -1);
            types.put(cells[0] + SLASH + cells[1], Integer.valueOf(cells[2]));
        }
        return types;
    }

    /**
     * Get the first parameter.
     * 
     * @return The first parameter, {@code 0} if none.
     */
    public int first()
    {
        return params.length > 0 ? params[0] : 0;
    }

    @Override
    public boolean equals(Object object)
    {
        return object instanceof Placement other && Arrays.deepEquals(components(), other.components());
    }

    @Override
    public int hashCode()
    {
        return Arrays.deepHashCode(components());
    }

    @Override
    public String toString()
    {
        return "Placement[number=" + number + ", enemy=" + enemy + ", x=" + x + ", y=" + y + ", x2=" + x2 + ", y2="
               + y2 + ", attached=" + attached + ", delay=" + delay + ", flags=" + flags + ", params="
               + Arrays.toString(params) + "]";
    }

    /**
     * Get the components, compared and hashed with the content of their arrays.
     * 
     * @return The components.
     */
    private Object[] components()
    {
        return new Object[]
        {
            Integer.valueOf(number),
            Integer.valueOf(enemy),
            Integer.valueOf(x),
            Integer.valueOf(y),
            Integer.valueOf(x2),
            Integer.valueOf(y2),
            Integer.valueOf(attached),
            Integer.valueOf(delay),
            Integer.valueOf(flags),
            params
        };
    }
}
