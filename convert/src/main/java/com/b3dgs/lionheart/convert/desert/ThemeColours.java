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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.b3dgs.lionheart.convert.Tables;

/**
 * The colours of one theme of the Desert, a folder {@code dusk/}, {@code day/} or {@code dawn/} of
 * {@code original/desert}: its lists ({@code lists.tsv}), its sky ({@code sky.tsv}) and its values
 * ({@code theme.tsv}).
 * 
 * @param name The name of the theme.
 * @param lists The rows of {@code lists.tsv}: list, entry, colour number, value.
 * @param sky The rows of {@code sky.tsv}: entry, colour of the even frames, colour of the odd frames.
 * @param values The values of {@code theme.tsv}, by key.
 */
record ThemeColours(String name, List<String[]> lists, List<String[]> sky, Map<String, String> values)
{
    /** Column of the entry in a row of a list. */
    static final int LIST_ENTRY = 1;
    /** Column of the colour number in a row of a list. */
    static final int LIST_COLOR = 2;
    /** Column of the value in a row of a list. */
    static final int LIST_VALUE = 3;
    /** Name of the list of the background. */
    static final String BACKGROUND = "BCK";
    /** Prefix of the list of the tiles of a stage. */
    static final String FOREGROUND = "FOR-";

    /**
     * Read the colours of a theme.
     * 
     * @param folder The folder of the Desert.
     * @param name The name of the theme.
     * @return The colours.
     * @throws IOException If a table cannot be read.
     */
    static ThemeColours read(Path folder, String name) throws IOException
    {
        final Path theme = folder.resolve(name);
        final Map<String, String> values = new HashMap<>();
        for (final String[] row : Tables.rows(theme.resolve("theme.tsv")))
        {
            values.put(row[0], row[1]);
        }
        return new ThemeColours(name,
                                Tables.rows(theme.resolve("lists.tsv")),
                                Tables.rows(theme.resolve("sky.tsv")),
                                values);
    }

    /**
     * Get a value of {@code theme.tsv}.
     * 
     * @param key The key.
     * @return The value.
     * @throws IllegalArgumentException If the key is not there.
     */
    String get(String key)
    {
        final String value = values.get(key);
        if (value == null)
        {
            throw new IllegalArgumentException("No value " + key + " in the theme " + name);
        }
        return value;
    }

    /**
     * Get the colours of a value of {@code theme.tsv}.
     * 
     * @param key The key.
     * @return The colours, three hexadecimal digits each.
     */
    String[] colours(String key)
    {
        return get(key).split(" ");
    }

    /**
     * Get the rows of a list, by entry.
     * 
     * @param list The name of the list: {@code BCK}, {@code FOR-1}...
     * @return The colour number and the value of each entry, by entry.
     */
    Map<Integer, String[]> list(String list)
    {
        final Map<Integer, String[]> entries = new TreeMap<>();
        for (final String[] row : lists)
        {
            if (row[0].equals(list))
            {
                entries.put(Integer.valueOf(row[LIST_ENTRY]), new String[]
                {
                    row[LIST_COLOR], row[LIST_VALUE]
                });
            }
        }
        return entries;
    }
}
