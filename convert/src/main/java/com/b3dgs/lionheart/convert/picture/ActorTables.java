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
package com.b3dgs.lionheart.convert.picture;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The tables of the original that the sprites of the actors need: the types, the animations, the objects, and the
 * stages with their palettes.
 */
final class ActorTables
{
    /** Sets of objects and the stages that use them, the first one gives the palette. */
    private static final String[] SETS =
    {
        "1_x:1_1,1_2,1_3", "1_e:1_e", "2_x:2_1,2_2", "3_x:3_1,3_2,3_3", "4_x:4_1", "5_x:5_1,5_e", "6_x:6_1",
        "6_e:6_e", "7_x:7_1", "7_e:7_2", "8_x:8_1",
    };
    /** Separator of a set and a number. */
    private static final String SLASH = "/";
    /** Separator of the colours of a palette. */
    private static final String SPACE = " ";
    /** Column of the depth in {@code stages.tsv}. */
    private static final int STAGE_DEPTH = 10;
    /** Column of the colours in {@code stages.tsv}. */
    private static final int STAGE_COLORS = 11;
    /** Number of colours of the list of a stage. */
    private static final int LIST = 32;
    /** Digits of a colour. */
    private static final int DIGITS = 3;
    /** Radix of the colours. */
    private static final int HEX = 16;
    /** Scale from a nibble to a byte. */
    private static final int NIBBLE = 17;
    /** Bits of a component of a colour. */
    private static final int BYTE = 8;

    /** The folder {@code original}. */
    private final Path original;
    /** The rows of {@code enemies.tsv}. */
    private final List<String[]> enemies;
    /** The rows of {@code animations.tsv}. */
    private final List<String[]> animations;
    /** The rows of {@code objects.tsv}, by set and number. */
    private final Map<String, String[]> objects = new HashMap<>();
    /** The rows of {@code stages.tsv} of the version of the original, by stage. */
    private final Map<String, String[]> stages = new HashMap<>();
    /** The stage whose colours the picture of an object has ({@code object-colors.tsv}), by set and number. */
    private final Map<String, String> colours = new HashMap<>();
    /** The pictures read, by set and number. */
    private final Map<String, IndexedPicture> pictures = new HashMap<>();

    /**
     * Read the tables.
     * 
     * @param original The folder {@code original}.
     * @throws IOException If a table cannot be read.
     */
    ActorTables(Path original) throws IOException
    {
        super();

        this.original = original;
        enemies = rows(original.resolve("enemies.tsv"));
        animations = rows(original.resolve("animations.tsv"));
        for (final String[] row : rows(original.resolve("objects.tsv")))
        {
            objects.put(row[0] + SLASH + row[1], row);
        }
        for (final String[] row : rows(original.resolve("stages.tsv")))
        {
            stages.putIfAbsent(row[0], row);
        }
        for (final String[] row : rows(original.resolve("object-colors.tsv")))
        {
            colours.put(row[0] + SLASH + row[1], row[2]);
        }
    }

    /**
     * Get the rows of a table without its header.
     * 
     * @param file The file.
     * @return The rows, split by tab.
     * @throws IOException If the file cannot be read.
     */
    private static List<String[]> rows(Path file) throws IOException
    {
        final List<String[]> rows = new ArrayList<>();
        final List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        for (int i = 1; i < lines.size(); i++)
        {
            if (!lines.get(i).isEmpty())
            {
                rows.add(lines.get(i).split("\t", -1));
            }
        }
        return rows;
    }

    /**
     * Get the rows of {@code enemies.tsv}.
     * 
     * @return The rows.
     */
    List<String[]> getEnemies()
    {
        return enemies;
    }

    /**
     * Get the rows of {@code animations.tsv}.
     * 
     * @return The rows.
     */
    List<String[]> getAnimations()
    {
        return animations;
    }

    /**
     * Get the row of an object.
     * 
     * @param set The set.
     * @param object The number of the object, from 1.
     * @return The row of {@code objects.tsv}.
     * @throws IOException If the object is not in the table.
     */
    String[] object(String set, int object) throws IOException
    {
        final String[] row = objects.get(set + SLASH + object);
        if (row == null)
        {
            throw new IOException("Unknown object: " + set + SPACE + object);
        }
        return row;
    }

    /**
     * Get the stage whose colours the picture of an object has in {@code original/objects} ({@code object-colors.tsv},
     * docs/reference/formats/obj.md): the stage where it is seen, 5_e for the enemies of the airship.
     * 
     * @param set The set.
     * @param object The number of the object, from 1.
     * @return The identifier of the stage, the first stage of the set when the table does not name it.
     * @throws IOException If the set is unknown.
     */
    String coloursOf(String set, int object) throws IOException
    {
        final String stage = colours.get(set + SLASH + object);
        return stage != null ? stage : stagesOf(set).get(0);
    }

    /**
     * Get the picture of an object: its frames in a grid, each in a cell one pixel larger than the frame.
     * 
     * @param set The set.
     * @param object The number of the object, from 1.
     * @return The picture.
     * @throws IOException If the picture cannot be read.
     */
    IndexedPicture picture(String set, int object) throws IOException
    {
        final String key = set + SLASH + object;
        final IndexedPicture known = pictures.get(key);
        if (known != null)
        {
            return known;
        }
        final IndexedPicture picture = IndexedPicture.read(original.resolve(String.format("objects/%s/%02d.png",
                                                                                          set,
                                                                                          Integer.valueOf(object))));
        pictures.put(key, picture);
        return picture;
    }

    /**
     * Get the stages that use a set of objects.
     * 
     * @param set The set.
     * @return The identifiers of the stages, the first one gives the palette.
     * @throws IOException If the set is unknown.
     */
    static List<String> stagesOf(String set) throws IOException
    {
        for (final String entry : SETS)
        {
            if (entry.startsWith(set + ":"))
            {
                return List.of(entry.substring(set.length() + 1).split(","));
            }
        }
        throw new IOException("Unknown set: " + set);
    }

    /**
     * Get the palette of a stage as the picture of a sprite has it: one colour for each index of its depth (the
     * second half of 64 colours is the first one at half the light), then the transparent one.
     * 
     * @param stage The identifier of the stage.
     * @return The colours as {@code 0xRRGGBB}, the last one is the transparent index.
     * @throws IOException If the stage is unknown.
     */
    int[] palette(String stage) throws IOException
    {
        final String[] row = stages.get(stage);
        if (row == null)
        {
            throw new IOException("Unknown stage: " + stage);
        }
        final String[] list = row[STAGE_COLORS].split(SPACE);
        if (list.length != LIST)
        {
            throw new IOException("Palette of " + stage + " has " + list.length + " colours");
        }
        final int count = 1 << Integer.parseInt(row[STAGE_DEPTH]);
        final int[] palette = new int[count + 1];
        for (int i = 0; i < count; i++)
        {
            palette[i] = color(list[i % LIST], i >= LIST);
        }
        return palette;
    }

    /**
     * Get a colour.
     * 
     * @param text Its 3 hexadecimal digits.
     * @param half {@code true} for half of the light.
     * @return The colour as {@code 0xRRGGBB}.
     */
    private static int color(String text, boolean half)
    {
        int rgb = 0;
        for (int i = 0; i < DIGITS; i++)
        {
            int component = Integer.parseInt(text.substring(i, i + 1), HEX);
            if (half)
            {
                component >>= 1;
            }
            rgb = rgb << BYTE | component * NIBBLE;
        }
        return rgb;
    }
}
