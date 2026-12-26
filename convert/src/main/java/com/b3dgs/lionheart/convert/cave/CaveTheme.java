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
package com.b3dgs.lionheart.convert.cave;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionheart.convert.Tables;
import com.b3dgs.lionheart.convert.theme.Ambience;
import com.b3dgs.lionheart.theme.ThemeColor;

/**
 * The theme of the third cave: the theme of 2_2, a black sky and a palette, with the shift of its colours
 * ({@code tints.shift} and {@code tints.objects}, {@link com.b3dgs.lionheart.theme.ThemeParts}) and the fog of the
 * world ({@link Ambience}). No picture.
 * 
 * <p>
 * The shift is the table {@value #COLORS}, one new colour for each colour of the tiles. The objects are drawn through
 * the same registers. {@code objects} holds the colours of {@value #SPRITES}, rounded to the 4 bits of the registers,
 * that the shift of the tiles does not give within one step of 4 bits by component; a colour of the table that several
 * rows give is the one of the most pixels. A row of a colour that the palette does not have is left out: the old
 * remake had it from a picture in the colours of 2_1.
 * </p>
 */
final class CaveTheme
{
    /** Name of the table of the colours of the tiles. */
    static final String COLORS = "cave3-colors.tsv";
    /** Name of the table of the colours of the objects. */
    static final String SPRITES = "cave3-sprites.tsv";
    /** The stage whose palette is shifted. */
    private static final String BASE = "2_2";
    /** Column of the palette in {@code stages.tsv}. */
    private static final int COLUMN_PALETTE = 11;
    /** Column of the pixels in the table of the objects. */
    private static final int COLUMN_PIXELS = 2;
    /** Lines of the lists of the original. */
    private static final int LINES = 208;
    /** Divisor of the sky of the original. */
    private static final int SKY_DIVISOR = 4;
    /** Colour register of the hit flash in world 2. */
    private static final int FLASH = 17;
    /** The world of the caves. */
    private static final int WORLD = 2;
    /** Radix of the colours. */
    private static final int HEX = 16;
    /** Digits of a colour of 12 bits. */
    private static final int DIGITS = 3;
    /** Step of a digit of 4 bits in a component of 8 bits. */
    private static final double NIBBLE = 17.0;

    /**
     * Write the theme.
     * 
     * @param original The folder of the original.
     * @param formats The folder of the tables.
     * @return The bytes of the theme file.
     * @throws IOException If a table cannot be read.
     */
    static byte[] write(Path original, Path formats) throws IOException
    {
        final String[] palette = readPalette(original);
        final Map<String, String> shift = new LinkedHashMap<>();
        for (final String[] row : Tables.rows(formats.resolve(COLORS)))
        {
            shift.put(lower(row[0]), lower(row[1]));
        }
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name("format").value("lionheart.theme");
        writer.name("version").value(1);
        writeSky(writer, shift.getOrDefault(palette[0], palette[0]));
        writer.name("tints").beginObject();
        writer.name("palette").beginArray();
        for (final String color : palette)
        {
            writer.value(color);
        }
        writer.endArray();
        writeColors(writer, "shift", shift);
        writeColors(writer, "objects", getObjects(palette, shift, formats));
        writer.endObject();
        writer.name("flash").value(FLASH);
        Ambience.write(writer, WORLD);
        writer.endObject();
        return writer.toBytes();
    }

    /**
     * Read the palette of 2_2.
     * 
     * @param original The folder of the original.
     * @return The colours, three hexadecimal digits in lower case.
     * @throws IOException If the table cannot be read or has no such stage.
     */
    private static String[] readPalette(Path original) throws IOException
    {
        for (final String[] row : Tables.rows(original.resolve("stages.tsv")))
        {
            if (BASE.equals(row[0]))
            {
                return lower(row[COLUMN_PALETTE]).split(" ");
            }
        }
        throw new IOException("stages.tsv: no stage " + BASE);
    }

    /**
     * Get the colours of the objects that the shift of the tiles does not give.
     * 
     * @param palette The palette of 2_2.
     * @param shift The shift of the tiles.
     * @param formats The folder of the tables.
     * @return The new colours, by colour of the palette.
     * @throws IOException If the table cannot be read.
     */
    private static Map<String, String> getObjects(String[] palette, Map<String, String> shift, Path formats)
            throws IOException
    {
        final int[] colors = new int[palette.length];
        for (int i = 0; i < colors.length; i++)
        {
            colors[i] = ThemeColor.parse(palette[i]);
        }
        final Map<String, Map<String, Integer>> measured = new TreeMap<>();
        for (final int register : ThemeColor.registers(colors))
        {
            measured.put(ThemeColor.name(register), new HashMap<>());
        }
        for (final String[] row : Tables.rows(formats.resolve(SPRITES)))
        {
            final Map<String, Integer> found = measured.get(getSource(row[0]));
            if (found != null)
            {
                found.merge(round(row[1]), Integer.valueOf(row[COLUMN_PIXELS]), Integer::sum);
            }
        }
        final Map<String, String> objects = new LinkedHashMap<>();
        for (final Map.Entry<String, Map<String, Integer>> entry : measured.entrySet())
        {
            final String color = entry.getKey();
            final String target = getMost(entry.getValue());
            if (target != null && !isNear(target, shift.getOrDefault(color, color)))
            {
                objects.put(color, target);
            }
        }
        return objects;
    }

    /**
     * Get the colour of 4 bits of a colour of the old remake: the high digit of each component. Its pictures had the
     * colours of 2_2 with 0 or the same digit as the low digit, or half of that.
     * 
     * @param color Six hexadecimal digits.
     * @return Three hexadecimal digits, in lower case.
     */
    static String getSource(String color)
    {
        return lower("" + color.charAt(0) + color.charAt(2) + color.charAt(2 * 2));
    }

    /**
     * Round a colour to 4 bits by component.
     * 
     * @param color Six hexadecimal digits.
     * @return Three hexadecimal digits, in lower case.
     */
    static String round(String color)
    {
        final StringBuilder rounded = new StringBuilder(DIGITS);
        for (int i = 0; i < DIGITS; i++)
        {
            final int component = Integer.parseInt(color.substring(2 * i, 2 * i + 2), HEX);
            rounded.append(Character.forDigit((int) Math.round(component / NIBBLE), HEX));
        }
        return rounded.toString();
    }

    /**
     * Tell if two colours are the same within one step of 4 bits by component.
     * 
     * @param first The first colour, three hexadecimal digits.
     * @param second The second colour.
     * @return {@code true} if they are.
     */
    static boolean isNear(String first, String second)
    {
        boolean near = true;
        for (int i = 0; i < DIGITS; i++)
        {
            near &= Math.abs(Character.digit(first.charAt(i), HEX) - Character.digit(second.charAt(i), HEX)) <= 1;
        }
        return near;
    }

    /**
     * Get the colour of the most pixels.
     * 
     * @param counts The pixels, by colour.
     * @return The colour, the first by name for the same count, {@code null} if none.
     */
    private static String getMost(Map<String, Integer> counts)
    {
        String most = null;
        int best = 0;
        for (final Map.Entry<String, Integer> count : new TreeMap<>(counts).entrySet())
        {
            if (count.getValue().intValue() > best)
            {
                most = count.getKey();
                best = count.getValue().intValue();
            }
        }
        return most;
    }

    /**
     * Write the sky: one colour.
     * 
     * @param writer The writer, in the root object.
     * @param color The colour.
     */
    private static void writeSky(JsonWriter writer, String color)
    {
        writer.name("sky").beginObject();
        writer.name("lines").value(LINES);
        writer.name("extend").value("repeat-last");
        writer.name("divisor").value(SKY_DIVISOR);
        writer.name("interlace").value(false);
        writer.name("stops").beginArray();
        writer.beginObject();
        writer.name("line").value(0);
        writer.name("first").value(color);
        writer.name("second").value(color);
        writer.name("mean").value(String.format("%06x", ThemeColor.parse(color)));
        writer.endObject();
        writer.endArray();
        writer.endObject();
    }

    /**
     * Write new colours.
     * 
     * @param writer The writer, in the tints.
     * @param name The name of the member.
     * @param colors The new colours, by colour.
     */
    private static void writeColors(JsonWriter writer, String name, Map<String, String> colors)
    {
        writer.name(name).beginObject();
        for (final Map.Entry<String, String> color : colors.entrySet())
        {
            writer.name(color.getKey()).value(color.getValue());
        }
        writer.endObject();
    }

    /**
     * Get a text in lower case.
     * 
     * @param text The text.
     * @return The text in lower case.
     */
    private static String lower(String text)
    {
        return text.toLowerCase(java.util.Locale.ROOT);
    }

    /**
     * Create the helper, never used.
     */
    private CaveTheme()
    {
        throw new UnsupportedOperationException();
    }
}
