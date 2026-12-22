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
package com.b3dgs.lionheart.convert.theme;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionheart.convert.Converter;
import com.b3dgs.lionheart.convert.Output;
import com.b3dgs.lionheart.convert.level.Stage;

/**
 * The converter {@value #NAME}: the colour lists of each original stage ({@code original/colors/lists.tsv} and
 * {@code sky.tsv}, {@code original/stages.tsv}) to the file {@code worlds/world-<n>/theme/<stage>.json} named by its
 * stage. Members written:
 * 
 * <ul>
 * <li>{@code sky}: {@code lines} (original height of the lists), {@code extend} ({@code repeat-last}: the last colour
 * continues up to 240 lines), {@code stops}: line, {@code first} and {@code second} colour as three hexadecimal digits
 * RGB, {@code mean} as six digits (V4, no flicker). A stage without list has one stop, the colour 0 of its
 * palette;</li>
 * <li>{@code gradation}: {@code foreground} and {@code background}, each by colour register the changes {@code [line,
 * colour]} where the colour differs from the previous one (the line of the entry is its index minus 16);</li>
 * <li>{@code tints.palette}: the 32 colours of the palette of the stage;</li>
 * <li>{@code flash}: the colour register of the hit flash ({@link Flash});</li>
 * <li>{@code layers} and {@code ground}: the parallax layers, if the stage has some ({@link Layers});</li>
 * <li>{@code water}: the water or the lava, if the stage has some ({@link Water});</li>
 * <li>{@code light}: the moon, if the stage has it ({@link Light}).</li>
 * </ul>
 * 
 * <p>
 * The folder of a theme also holds the pictures of its layers and the picture shown while its world loads
 * ({@link Loading}), copied from {@code original/}, and the provenance of all its files.
 * </p>
 */
public final class ThemeConverter implements Converter
{
    /** Name of the converter. */
    public static final String NAME = "theme";
    /** Number of lines of a view of the game. */
    public static final int VIEW_LINES = 240;
    /** Number of entries before the first line in a list of colours. */
    private static final int LIST_OFFSET = 16;
    /** Folder of the themes in a world. */
    private static final String THEME = "/theme";
    /** Separator of a path. */
    private static final String SLASH = "/";
    /** Name of the tool. */
    private static final String TOOL = "lionheart-remake-convert";
    /** Name of the member of the format. */
    private static final String FORMAT = "format";
    /** Name of the member of the version. */
    private static final String VERSION = "version";
    /** Number of lines of the lists of the original. */
    private static final int ORIGINAL_LINES = 208;
    /** Number of hexadecimal digits of a colour. */
    private static final int DIGITS = 3;
    /** Scale from a nibble to a byte. */
    private static final int NIBBLE = 17;
    /** Radix of the colours. */
    private static final int HEX = 16;
    /** Column of the palette in {@code stages.tsv}. */
    private static final int PALETTE_COLUMN = 11;
    /** Column of the value in a row. */
    private static final int VALUE = 3;
    /** Name of the member of a line. */
    private static final String LINE = "line";
    /** Name of the member of a colour. */
    private static final String COLOR = "color";

    /**
     * Create the converter.
     */
    public ThemeConverter()
    {
        super();
    }

    /**
     * Get the mean of two colours, component by component, on 8 bits.
     * 
     * @param first The first colour, three hexadecimal digits RGB.
     * @param second The second colour, three hexadecimal digits RGB.
     * @return The mean, six hexadecimal digits RRGGBB, each component {@code (a + b) * 17 / 2} rounded up.
     */
    public static String mean(String first, String second)
    {
        final StringBuilder mean = new StringBuilder(6);
        for (int i = 0; i < DIGITS; i++)
        {
            final int a = Character.digit(first.charAt(i), HEX);
            final int b = Character.digit(second.charAt(i), HEX);
            mean.append(String.format("%02x", ((a + b) * NIBBLE + 1) / 2));
        }
        return mean.toString();
    }

    @Override
    public String getName()
    {
        return NAME;
    }

    @Override
    public void convert(Path original, Output output) throws IOException
    {
        final List<String[]> sky = rows(original.resolve("colors/sky.tsv"));
        final List<String[]> lists = rows(original.resolve("colors/lists.tsv"));
        final Map<String, String[]> palettes = new LinkedHashMap<>();
        for (final String[] row : rows(original.resolve("stages.tsv")))
        {
            palettes.putIfAbsent(row[0], row[PALETTE_COLUMN].split(" "));
        }
        final Map<String, List<String>> folders = new TreeMap<>();
        for (final Stage stage : Stage.ALL)
        {
            final String folder = stage.getWorldFolder() + THEME;
            final String name = stage.getName() + ".json";
            output.write(folder + SLASH + name, theme(stage, original, sky, lists, palettes.get(stage.id())));
            folders.computeIfAbsent(folder, f -> new ArrayList<>()).add(name);
        }
        copyBackgrounds(original, output, folders);
        for (final Map.Entry<String, List<String>> folder : folders.entrySet())
        {
            output.write(folder.getKey() + "/provenance.json", provenance(folder.getValue()));
        }
    }

    /**
     * Copy the backgrounds and the loading picture of every stage next to its theme.
     * 
     * @param original The folder of the original.
     * @param output The output.
     * @param folders The names of the files of each folder, completed.
     * @throws IOException If a file cannot be read or written.
     */
    private static void copyBackgrounds(Path original, Output output, Map<String, List<String>> folders)
            throws IOException
    {
        for (final Stage stage : Stage.ALL)
        {
            final String folder = stage.getWorldFolder() + THEME;
            for (final String source : Layers.sources(stage))
            {
                final String name = Layers.name(source);
                output.write(folder + SLASH + name, LayerKeys.read(original.resolve("backgrounds/" + source)));
                folders.get(folder).add(name);
            }
            if (Loading.picture(stage) != null)
            {
                output.write(folder + SLASH + Loading.FILE,
                             Files.readAllBytes(original.resolve("pictures/" + Loading.source(stage.world()))));
                folders.get(folder).add(Loading.FILE);
            }
        }
    }

    /**
     * Write the theme of a stage.
     * 
     * @param stage The stage.
     * @param original The folder of the original.
     * @param sky The rows of the skies.
     * @param lists The rows of the lists.
     * @param palette The palette of the stage.
     * @return The bytes.
     * @throws IOException If a table cannot be read.
     */
    private static byte[] theme(Stage stage, Path original, List<String[]> sky, List<String[]> lists, String[] palette)
            throws IOException
    {
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name(FORMAT).value("lionheart.theme");
        writer.name(VERSION).value(1);
        writeSky(writer, stage, sky, palette);
        writeGradation(writer, stage.file(), lists);
        writer.name("tints").beginObject();
        writer.name("palette").beginArray();
        for (final String colour : palette)
        {
            writer.value(colour);
        }
        writer.endArray();
        writer.endObject();
        writer.name("flash").value(Flash.register(stage));
        if (Layers.has(stage))
        {
            Layers.write(writer, stage, original);
        }
        if (Water.has(stage))
        {
            Water.write(writer, stage);
        }
        if (Light.has(stage))
        {
            Light.write(writer);
        }
        writer.endObject();
        return writer.toBytes();
    }

    /**
     * Write the sky.
     * 
     * @param writer The writer.
     * @param stage The stage: its lists, its flag {@code INTERLACE} and its world.
     * @param sky The rows of the skies.
     * @param palette The palette, for a stage without list.
     */
    private static void writeSky(JsonWriter writer, Stage stage, List<String[]> sky, String[] palette)
    {
        final String file = stage.file();
        final List<String[]> stops = new ArrayList<>();
        for (final String[] row : sky)
        {
            if (row[0].equals(file + ".SKY"))
            {
                stops.add(row);
            }
        }
        if (stops.isEmpty())
        {
            stops.add(new String[]{"", "0", palette[0], palette[0]});
        }
        writer.name("sky").beginObject();
        writer.name("lines").value(ORIGINAL_LINES);
        writer.name("extend").value("repeat-last");
        writer.name("divisor").value(Water.skyDivisor(stage));
        writer.name("interlace").value(Water.interlace(stage));
        writer.name("stops").beginArray();
        for (final String[] row : stops)
        {
            writer.beginObject();
            writer.name(LINE).value(Integer.parseInt(row[1]));
            writer.name("first").value(row[2]);
            writer.name("second").value(row[VALUE]);
            writer.name("mean").value(mean(row[2], row[VALUE]));
            writer.endObject();
        }
        writer.endArray();
        writer.endObject();
    }

    /**
     * Write the gradation, if the stage has lists.
     * 
     * @param writer The writer.
     * @param file The name of the lists of the stage.
     * @param lists The rows of the lists.
     */
    private static void writeGradation(JsonWriter writer, String file, List<String[]> lists)
    {
        final Map<String, Map<Integer, List<String[]>>> kinds = new TreeMap<>();
        final Map<String, String> values = new TreeMap<>();
        for (final String[] row : lists)
        {
            if (row[0].startsWith(file + "."))
            {
                final String kind = row[0].endsWith("FOR") ? "foreground" : "background";
                final String key = kind + row[2];
                if (!row[VALUE].equals(values.put(key, row[VALUE])))
                {
                    kinds.computeIfAbsent(kind, k -> new TreeMap<>())
                         .computeIfAbsent(Integer.valueOf(row[2]), c -> new ArrayList<>())
                         .add(new String[]{String.valueOf(Integer.parseInt(row[1]) - LIST_OFFSET), row[VALUE]});
                }
            }
        }
        if (!kinds.isEmpty())
        {
            writer.name("gradation").beginObject();
            kinds.forEach((kind, colours) -> writeKind(writer, kind, colours));
            writer.endObject();
        }
    }

    /**
     * Write the changes of one list.
     * 
     * @param writer The writer.
     * @param kind The name of the list.
     * @param colours The changes by colour register.
     */
    private static void writeKind(JsonWriter writer, String kind, Map<Integer, List<String[]>> colours)
    {
        writer.name(kind).beginObject();
        colours.forEach((colour, changes) ->
        {
            writer.name(String.valueOf(colour)).beginArray();
            for (final String[] change : changes)
            {
                writer.beginObject();
                writer.name(LINE).value(Integer.parseInt(change[0]));
                writer.name(COLOR).value(change[1]);
                writer.endObject();
            }
            writer.endArray();
        });
        writer.endObject();
    }

    /**
     * Write the provenance of a folder.
     * 
     * @param names The theme files.
     * @return The bytes.
     */
    private static byte[] provenance(List<String> names)
    {
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name(FORMAT).value("game.provenance");
        writer.name(VERSION).value(1);
        writer.name("files").beginObject();
        for (final String name : names)
        {
            writer.name(name).beginObject();
            writer.name("author").value("Thalion Software GmbH, 1993");
            writer.name("source").value("generated");
            writer.name("license").value("LicenseRef-Thalion-Lionheart");
            writer.name("tools").beginArray().value(TOOL).endArray();
            writer.name("comment").value("Converted from original/. All rights reserved by their holders,"
                                         + " published by decision of the repository owner");
            writer.endObject();
        }
        writer.endObject();
        writer.endObject();
        return writer.toBytes();
    }

    /**
     * Read a table of tabulated values, without its header.
     * 
     * @param file The file.
     * @return The rows, split.
     * @throws IOException If the file cannot be read.
     */
    private static List<String[]> rows(Path file) throws IOException
    {
        final List<String[]> rows = new ArrayList<>();
        final List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        for (int i = 1; i < lines.size(); i++)
        {
            if (!lines.get(i).isBlank())
            {
                rows.add(lines.get(i).split("\t", -1));
            }
        }
        return rows;
    }
}
