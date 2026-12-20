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
package com.b3dgs.lionheart.convert.cinematic;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionheart.convert.Output;
import com.b3dgs.lionheart.convert.picture.IndexedPicture;

/**
 * The pictures of a cinematic program to {@code cinematics/<set>/}: one paletted PNG per picture, its frames side by
 * side from the left, the table {@value #TABLE} (format {@value #FORMAT}) and the {@code provenance.json} of the
 * folder.
 * 
 * <p>
 * The programs fade their colours by palette (specs/cinematics.md 1.1) and give the same colour to several indexes
 * that other palettes tell apart (the black colours 16 to 31 of {@code roar}, lit by the lightning, 4.7): the game
 * needs the index of each pixel, not only its colour. Each colour of a picture keeps its 4-bit components of the
 * original in the high half of each byte, the half that the original gives; the low half of the red byte holds bits 0
 * to 3 of the index, the low half of the green byte bit 4 ({@link #encode(int, int)}). A picture looks as in the
 * original within 15 levels of 255, and the game reads back the index of each pixel. The table gives the colours of
 * each palette, 12 bits each, as the program has them.
 * </p>
 */
public final class CinematicPictures
{
    /** Folder of the cinematics in the resources. */
    public static final String FOLDER = "cinematics";
    /** Table of the pictures in each folder. */
    public static final String TABLE = "pictures.json";
    /** Format of the table. */
    public static final String FORMAT = "lionheart.cinematic-pictures";
    /** Pictures of the intro (specs/cinematics.md 4 to 6, original/programs/pictures.tsv). */
    public static final Folder INTRO = Folder.of("intro",
                                                 "landscape x_1_int landscape",
                                                 "foreground-0 x_1_int foreground_0",
                                                 "foreground-1 x_1_int foreground_1",
                                                 "foreground-2 x_1_int foreground_2",
                                                 "foreground-3 x_1_int foreground_3",
                                                 "foreground-4 x_1_int foreground_4",
                                                 "foreground-5 x_1_int foreground_5",
                                                 "gate x_1_int gate_*6",
                                                 "corridor-0 x_1_int corridor_0",
                                                 "corridor-1 x_1_int corridor_1",
                                                 "corridor-2 x_1_int corridor_2",
                                                 "corridor-4 x_1_int corridor_4",
                                                 "corridor-5 x_1_int corridor_5",
                                                 "corridor-6 x_1_int corridor_6",
                                                 "back x_1_int back",
                                                 "title x_1_int title",
                                                 "equipment x_1_int equipment_*9",
                                                 "dressing x_2_int dressing",
                                                 "roar x_2_int roar",
                                                 "castle x_4_int background",
                                                 "castle-hero x_4_int hero_*24",
                                                 "doorway x_4_int doorway",
                                                 "dragon-wing x_4_int dragon_wing/8",
                                                 "dragon-head x_4_int dragon_head/18",
                                                 "ride x_3_int ride_0_*10 ride_1_*9",
                                                 "story x_5_int story_*4");

    /** Folder of the programs in the original. */
    private static final String PROGRAMS = "programs/";
    /** Member of the format of a data file. */
    private static final String FORMAT_MEMBER = "format";
    /** Member of the version of a data file. */
    private static final String VERSION_MEMBER = "version";
    /** Separator of the folders of a path. */
    private static final String SLASH = "/";
    /** Mark of a series of files numbered from 00, followed by their count. */
    private static final String SERIES = "*";
    /** Colours of an attached sprite. */
    private static final int SPRITE_COLORS = 16;
    /** Start of an option of a picture. */
    private static final String OPTION = "+";
    /** Mark of a file of frames side by side, followed by their count. */
    private static final String STRIP = SLASH;
    /** Extension of the pictures. */
    private static final String PNG = ".png";
    /** Bits of a component of the original. */
    private static final int NIBBLE = 4;
    /** Bits of a byte. */
    private static final int BYTE = 8;
    /** Mask of a component of the original. */
    private static final int MASK = 0xF;
    /** Factor from a component of the original to a byte, without the index. */
    private static final int EXPAND = 17;
    /** Mask of a byte. */
    private static final int BYTE_MASK = 0xFF;
    /** Indexes of a palette held by the low half of the red byte. */
    private static final int LOW = 16;

    /**
     * No instance.
     */
    private CinematicPictures()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * Get the colour of the converted picture for a colour of the original and its index.
     * 
     * @param rgb12 The colour of the original, 4 bits per component, red highest.
     * @param index The index of the colour in its palette, from 0 to 31.
     * @return The colour, 0xRRGGBB.
     */
    public static int encode(int rgb12, int index)
    {
        final int red = (rgb12 >> NIBBLE * 2 & MASK) << NIBBLE | index % LOW;
        final int green = (rgb12 >> NIBBLE & MASK) << NIBBLE | index / LOW;
        final int blue = (rgb12 & MASK) * EXPAND;
        return red << BYTE * 2 | green << BYTE | blue;
    }

    /**
     * Get the colour of the original of a colour of a picture of the original.
     * 
     * @param rgb The colour, 0xRRGGBB, each component a multiple of 17.
     * @return The colour, 4 bits per component, red highest.
     */
    public static int toOriginal(int rgb)
    {
        final int red = (rgb >> BYTE * 2 & BYTE_MASK) / EXPAND;
        final int green = (rgb >> BYTE & BYTE_MASK) / EXPAND;
        final int blue = (rgb & BYTE_MASK) / EXPAND;
        return red << NIBBLE * 2 | green << NIBBLE | blue;
    }

    /**
     * Convert the pictures of a set.
     * 
     * @param original The folder of the original material.
     * @param output The resources written.
     * @param set The pictures.
     * @throws IOException If a file cannot be read or written.
     */
    public static void convert(Path original, Output output, Folder set) throws IOException
    {
        convert(original, output, set, Map.of());
    }

    /**
     * Convert the pictures of a folder, with other files of the same origin written beside them.
     * 
     * @param original The folder of the original material.
     * @param output The resources written.
     * @param set The pictures.
     * @param others The other files of the folder, by name.
     * @throws IOException If a file cannot be read or written.
     */
    public static void convert(Path original, Output output, Folder set, Map<String, byte[]> others)
                                                                                                    throws IOException
    {
        final String folder = FOLDER + SLASH + set.folder() + SLASH;
        final JsonWriter table = new JsonWriter();
        table.beginObject();
        table.name(FORMAT_MEMBER).value(FORMAT);
        table.name(VERSION_MEMBER).value(1);
        table.name("pictures").beginArray();
        final List<String> names = new ArrayList<>();
        for (final Source source : set.sources())
        {
            names.add(convert(original, output, folder, source, table));
        }
        table.endArray();
        table.endObject();
        output.write(folder + TABLE, table.toBytes());
        names.add(TABLE);
        for (final Map.Entry<String, byte[]> other : others.entrySet())
        {
            output.write(folder + other.getKey(), other.getValue());
            names.add(other.getKey());
        }
        output.write(folder + "provenance.json", provenance(names, set));
    }

    /**
     * Convert one picture and add it to the table.
     * 
     * @param original The folder of the original material.
     * @param output The resources written.
     * @param folder The folder of the picture in the resources, ending with a slash.
     * @param source The picture.
     * @param table The table, in its list of pictures.
     * @return The name of the file written.
     * @throws IOException If a file cannot be read or written.
     */
    private static String convert(Path original,
                                  Output output,
                                  String folder,
                                  Source source,
                                  JsonWriter table)
                                                    throws IOException
    {
        final List<IndexedPicture> parts = new ArrayList<>();
        for (final String file : source.files())
        {
            parts.add(IndexedPicture.read(original.resolve(PROGRAMS + source.program() + SLASH + file + PNG)));
        }
        final IndexedPicture first = parts.get(0);
        final int colors = colorsOf(first);
        final int[] palette = new int[colors];
        for (int i = 0; i < colors; i++)
        {
            palette[i] = toOriginal(first.getPalette()[i]);
        }
        IndexedPicture picture = join(parts, palette);
        PictureEffects.apply(original.resolve(PROGRAMS + source.program()), source.options(), picture, palette);
        int[][] lines = null;
        int[] colorsOut = palette;
        if (source.options().contains(PictureEffects.LINES))
        {
            lines = PictureEffects.lines(picture, palette);
            colorsOut = lines[0];
            picture = renumber(picture, colorsOut);
        }
        final String file = source.name() + PNG;
        output.write(folder + file, picture.toPng());
        table.beginObject();
        table.name("name").value(source.name());
        table.name("file").value(file);
        table.name("width").value(picture.getWidth() / source.frames());
        table.name("height").value(picture.getHeight());
        table.name("frames").value(source.frames());
        table.name("palette").value(palette(colorsOut));
        if (lines != null)
        {
            table.name("lines").beginArray();
            for (final int[] line : lines)
            {
                table.value(palette(line));
            }
            table.endArray();
        }
        table.endObject();
        return file;
    }

    /**
     * Put the parts of a picture side by side, in the colours of the game.
     * 
     * @param parts The pictures of the original, of the same height and palette.
     * @param palette The colours of the original.
     * @return The picture.
     */
    private static IndexedPicture join(List<IndexedPicture> parts, int[] palette)
    {
        final int[] colors = new int[palette.length + 1];
        for (int i = 0; i < palette.length; i++)
        {
            colors[i] = encode(palette[i], i);
        }
        int width = 0;
        for (final IndexedPicture part : parts)
        {
            width += part.getWidth();
        }
        final IndexedPicture picture = new IndexedPicture(width, parts.get(0).getHeight(), colors, palette.length);
        int x = 0;
        for (final IndexedPicture part : parts)
        {
            for (int y = 0; y < part.getHeight(); y++)
            {
                copyLine(part, y, picture, x);
            }
            x += part.getWidth();
        }
        return picture;
    }

    /**
     * Get the colours of a picture of the original: those before its transparent entry. A sprite, whose entry 0 is
     * transparent and drawn as such by the game, keeps its 16 colours (extro 2, {@code hero}).
     * 
     * @param picture The picture of the original.
     * @return The colours of its palette.
     */
    private static int colorsOf(IndexedPicture picture)
    {
        final int transparent = picture.getTransparent();
        if (transparent == 0)
        {
            return SPRITE_COLORS;
        }
        return transparent > 0 ? transparent : picture.getPalette().length;
    }

    /**
     * Copy a picture whose indexes are those of its lines to a picture of the colours of its first line: the indexes
     * are kept, the game takes the colours of each line from the table.
     * 
     * @param picture The picture, its indexes those of its lines.
     * @param first The colours of the first line.
     * @return The picture with the palette of its first line.
     */
    private static IndexedPicture renumber(IndexedPicture picture, int[] first)
    {
        final int[] colors = new int[first.length + 1];
        for (int i = 0; i < first.length; i++)
        {
            colors[i] = encode(first[i], i);
        }
        final IndexedPicture lines = new IndexedPicture(picture.getWidth(), picture.getHeight(), colors, first.length);
        for (int y = 0; y < picture.getHeight(); y++)
        {
            for (int x = 0; x < picture.getWidth(); x++)
            {
                lines.set(x, y, Math.min(picture.get(x, y), first.length));
            }
        }
        return lines;
    }

    /**
     * Copy a line of a part to the picture, the transparent pixels to the transparent index of the picture.
     * 
     * @param part The part.
     * @param y The line.
     * @param picture The picture, its transparent index after the colours.
     * @param x The column of the part in the picture.
     */
    private static void copyLine(IndexedPicture part, int y, IndexedPicture picture, int x)
    {
        final int colors = picture.getTransparent();
        for (int i = 0; i < part.getWidth(); i++)
        {
            final int index = part.get(i, y);
            picture.set(x + i, y, index < colors ? index : colors);
        }
    }

    /**
     * Write a palette as text: the colours of 12 bits in hexadecimal, separated by a space.
     * 
     * @param palette The colours.
     * @return The text.
     */
    private static String palette(int[] palette)
    {
        final StringBuilder text = new StringBuilder();
        for (final int color : palette)
        {
            if (!text.isEmpty())
            {
                text.append(' ');
            }
            text.append(String.format(Locale.ROOT, "%03x", Integer.valueOf(color)));
        }
        return text.toString();
    }

    /**
     * Write the provenance of the files of a set.
     * 
     * @param names The files.
     * @param set The set.
     * @return The bytes of {@code provenance.json}.
     */
    private static byte[] provenance(List<String> names, Folder set)
    {
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name(FORMAT_MEMBER).value("game.provenance");
        writer.name(VERSION_MEMBER).value(1);
        writer.name("files").beginObject();
        for (final String name : names.stream().sorted().toList())
        {
            writer.name(name).beginObject();
            writer.name("author").value("Thalion Software GmbH, 1993");
            writer.name("source").value("generated");
            writer.name("license").value("LicenseRef-Thalion-Lionheart");
            writer.name("tools").beginArray().value("lionheart-remake-convert").endArray();
            writer.name("comment").value("Converted from original/programs/ for the " + set.folder()
                                         + ". All rights reserved by their holders, published by decision of the"
                                         + " repository owner");
            writer.endObject();
        }
        writer.endObject();
        writer.endObject();
        return writer.toBytes();
    }

    /**
     * A picture of the game and its files in the original.
     * 
     * @param name The name in the game, lowercase and hyphenated.
     * @param program The folder of the program in {@code original/programs/}.
     * @param files The files, without extension, put side by side from the left.
     * @param frames The number of frames of the picture, of the same width.
     * @param options The changes made to the picture ({@link PictureEffects}), without their {@code +}.
     */
    public record Source(String name, String program, List<String> files, int frames, List<String> options)
    {
        /**
         * Check the source.
         * 
         * @param name The name in the game, lowercase and hyphenated.
         * @param program The folder of the program in {@code original/programs/}.
         * @param files The files, without extension, put side by side from the left.
         * @param frames The number of frames of the picture, of the same width.
         * @param options The changes made to the picture ({@link PictureEffects}), without their {@code +}.
         */
        public Source
        {
            files = List.copyOf(files);
            options = List.copyOf(options);
        }
    }

    /**
     * The pictures of a folder.
     * 
     * @param folder The folder in {@code cinematics/}.
     * @param sources The pictures.
     */
    public record Folder(String folder, List<Source> sources)
    {
        /**
         * Check the set.
         * 
         * @param folder The folder in {@code cinematics/}.
         * @param sources The pictures.
         */
        public Folder
        {
            sources = List.copyOf(sources);
        }

        /**
         * Create the pictures of a folder from their lines: the name in the game, the folder of the program, then its
         * files without extension, separated by a space. A file {@code name*n} is the series {@code name00} to
         * {@code name<n - 1>}, one frame each; a file {@code name/n} holds n frames side by side. A word that starts
         * with {@code +} is an option of {@link PictureEffects}.
         * 
         * @param folder The folder in {@code cinematics/}.
         * @param lines The pictures, one per line.
         * @return The pictures of the folder.
         */
        public static Folder of(String folder, String... lines)
        {
            final List<Source> sources = new ArrayList<>();
            for (final String line : lines)
            {
                final String[] words = line.split(" ");
                final List<String> files = new ArrayList<>();
                final List<String> options = new ArrayList<>();
                int frames = 0;
                for (int i = 2; i < words.length; i++)
                {
                    if (words[i].startsWith(OPTION))
                    {
                        options.add(words[i].substring(OPTION.length()));
                    }
                    else
                    {
                        frames += add(words[i], files);
                    }
                }
                sources.add(new Source(words[0], words[1], files, frames, options));
            }
            return new Folder(folder, sources);
        }

        /**
         * Add the files of a word of a line.
         * 
         * @param word The file, a series or a file of frames.
         * @param files The files.
         * @return The number of frames added.
         */
        private static int add(String word, List<String> files)
        {
            final int count;
            if (word.contains(SERIES))
            {
                final String prefix = word.substring(0, word.indexOf(SERIES));
                count = Integer.parseInt(word.substring(word.indexOf(SERIES) + 1));
                for (int i = 0; i < count; i++)
                {
                    files.add(prefix + String.format(Locale.ROOT, "%02d", Integer.valueOf(i)));
                }
            }
            else if (word.contains(STRIP))
            {
                files.add(word.substring(0, word.indexOf(STRIP)));
                count = Integer.parseInt(word.substring(word.indexOf(STRIP) + 1));
            }
            else
            {
                files.add(word);
                count = 1;
            }
            return count;
        }
    }
}
