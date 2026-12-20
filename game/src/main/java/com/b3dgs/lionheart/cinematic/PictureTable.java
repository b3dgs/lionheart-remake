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
package com.b3dgs.lionheart.cinematic;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.DataFiles;

/**
 * The pictures of a folder of {@code cinematics/}, format {@value #FORMAT}, written by the converter
 * {@code cinematic}: for each picture its file, the size of a frame, its frames side by side from the left and the
 * colours of its palette, 12 bits each. The red byte of each colour of a picture holds bits 0 to 3 of its index in
 * its low half, the green byte bit 4 ({@link #indexOf(int)}).
 * 
 * <pre>
 * {"format": "lionheart.cinematic-pictures", "version": 1,
 *  "pictures": [{"name": "gate", "file": "gate.png", "width": 112, "height": 144, "frames": 6,
 *                "palette": "000 ccb aa8 886 664 443 221 000 362 140 696 c96 a74 852 531 320"}]}
 * </pre>
 */
public final class PictureTable
{
    /** Format of the file. */
    public static final String FORMAT = DataFiles.PREFIX + "cinematic-pictures";
    /** Version of the format. */
    public static final int VERSION = 1;
    /** Name of the file in its folder. */
    public static final String FILE = "pictures.json";
    /** Mask of the low half of a byte. */
    private static final int LOW = 0xF;
    /** Shift of the red byte. */
    private static final int RED = 16;
    /** Shift of the green byte. */
    private static final int GREEN = 8;
    /** Indexes held by the red byte. */
    private static final int RED_INDEXES = 16;

    /** Members of a picture. */
    private static final Schema PICTURE = new Schema();
    /** Name. */
    private static final Parameter<String> NAME = PICTURE.text("name")
                                                         .description("Name of the picture.")
                                                         .minLength(1)
                                                         .required();
    /** File. */
    private static final Parameter<String> PICTURE_FILE = PICTURE.text("file")
                                                                 .description("File, in the folder of the table.")
                                                                 .minLength(1)
                                                                 .required();
    /** Width. */
    private static final Parameter<Integer> WIDTH = PICTURE.integer("width")
                                                           .description("Width of a frame, pixels.")
                                                           .min(Integer.valueOf(1))
                                                           .required();
    /** Height. */
    private static final Parameter<Integer> HEIGHT = PICTURE.integer("height")
                                                            .description("Height, pixels.")
                                                            .min(Integer.valueOf(1))
                                                            .required();
    /** Frames. */
    private static final Parameter<Integer> FRAMES = PICTURE.integer("frames")
                                                            .description("Frames, side by side from the left.")
                                                            .min(Integer.valueOf(1))
                                                            .required();
    /** Palette. */
    private static final Parameter<String> PALETTE = PICTURE.text("palette")
                                                            .description("Colours of 12 bits, in hexadecimal.")
                                                            .minLength(1)
                                                            .required();
    /** Colours of each line. */
    private static final Parameter<List<String>> LINES = PICTURE.text("lines")
                                                               .description("Colours of each line, from the top, of a"
                                                                            + " picture whose colours change at each"
                                                                            + " line; the same count as the palette.")
                                                               .list()
                                                               .optional();
    /** Members of the root. */
    private static final Schema SCHEMA = new Schema();
    /** Pictures. */
    private static final Parameter<List<Configuration>> PICTURES = SCHEMA.object("pictures", PICTURE)
                                                                                   .description("The pictures.")
                                                                                   .list()
                                                                                   .required();

    static
    {
        PICTURE.close();
        SCHEMA.close();
    }

    /** The pictures, by name. */
    private final Map<String, Picture> pictures = new HashMap<>();

    /**
     * Read a table.
     * 
     * @param root The root of the document.
     * @param folder The folder of the table, ending with a slash.
     * @throws com.b3dgs.lionengine.DefinitionException If the document is not a valid table.
     */
    public PictureTable(JsonValue root, String folder)
    {
        super();

        final Configuration configuration = DataFiles.open(root, FORMAT, VERSION);
        for (final Configuration picture : PICTURES.read(configuration))
        {
            final String name = NAME.read(picture);
            final int[] palette;
            final int[] lines;
            try
            {
                palette = Palettes.parse(PALETTE.read(picture));
                lines = readLines(LINES.isPresent(picture) ? LINES.read(picture) : List.of(), palette.length);
            }
            catch (final IllegalArgumentException exception)
            {
                throw picture.createError(PALETTE.getName(), exception.getMessage());
            }
            pictures.put(name,
                         new Picture(name,
                                     new ResourceKey(folder + PICTURE_FILE.read(picture)),
                                     WIDTH.readInt(picture),
                                     HEIGHT.readInt(picture),
                                     FRAMES.readInt(picture),
                                     palette,
                                     lines));
        }
        configuration.checkAllRead();
    }

    /**
     * Read the colours of each line.
     * 
     * @param lines The colours of each line, in hexadecimal.
     * @param count The colours of a line.
     * @return The colours, {@code count} per line, empty for none.
     * @throws IllegalArgumentException If a line has not {@code count} colours.
     */
    private static int[] readLines(List<String> lines, int count)
    {
        final int[] colors = new int[lines.size() * count];
        for (int i = 0; i < lines.size(); i++)
        {
            final int[] line = Palettes.parse(lines.get(i));
            if (line.length != count)
            {
                throw new IllegalArgumentException("Line " + i + " has " + line.length + " colours, not " + count);
            }
            System.arraycopy(line, 0, colors, i * count, count);
        }
        return colors;
    }

    /**
     * Get the schema of the format.
     * 
     * @return The schema.
     */
    public static Schema getSchema()
    {
        return SCHEMA;
    }

    /**
     * Read a table of a folder.
     * 
     * @param root The root of the document.
     * @return The table, its files in the folder {@code folder}.
     */
    public static PictureTable read(JsonValue root)
    {
        return new PictureTable(root, "");
    }

    /**
     * Load the table of a folder.
     * 
     * @param resources The resources.
     * @param folder The folder, ending with a slash.
     * @return The table.
     * @throws com.b3dgs.lionengine.DefinitionException If the file is not a valid table.
     */
    public static PictureTable load(Resources resources, String folder)
    {
        return new PictureTable(DataFiles.read(resources, new ResourceKey(folder + FILE)), folder);
    }

    /**
     * Get the index of a colour of a converted picture.
     * 
     * @param argb The colour of the pixel.
     * @return The index of the colour in the palette of the picture.
     */
    public static int indexOf(int argb)
    {
        return (argb >> RED & LOW) + (argb >> GREEN & LOW) * RED_INDEXES;
    }

    /**
     * Get a picture.
     * 
     * @param name The name.
     * @return The picture.
     * @throws IllegalArgumentException If the table has no such picture.
     */
    public Picture get(String name)
    {
        final Picture picture = pictures.get(name);
        if (picture == null)
        {
            throw new IllegalArgumentException("No picture " + name);
        }
        return picture;
    }

    /**
     * Tell if the table has a picture.
     * 
     * @param name The name.
     * @return {@code true} if it has.
     */
    public boolean has(String name)
    {
        return pictures.containsKey(name);
    }

    /**
     * A picture of the table.
     * 
     * @param name The name.
     * @param file The file.
     * @param width The width of a frame, pixels.
     * @param height The height, pixels.
     * @param frames The number of frames, side by side from the left.
     * @param palette The colours, 12 bits each.
     * @param lines The colours of each line, as many per line as the palette, empty when the colours are those of the
     *            screen.
     */
    public record Picture(String name,
                          ResourceKey file,
                          int width,
                          int height,
                          int frames,
                          int[] palette,
                          int[] lines)
    {
        /**
         * Check the picture.
         * 
         * @param name The name.
         * @param file The file.
         * @param width The width of a frame, pixels.
         * @param height The height, pixels.
         * @param frames The number of frames, side by side from the left.
         * @param palette The colours, 12 bits each.
         * @param lines The colours of each line, as many per line as the palette, empty when the colours are those
         *            of the screen.
         */
        public Picture
        {
            palette = palette.clone();
            lines = lines.clone();
        }

        /**
         * Get the colours of each line.
         * 
         * @return The colours, as many per line as the palette, a copy, empty when the colours are those of the
         *         screen.
         */
        @Override
        public int[] lines()
        {
            return lines.clone();
        }

        /**
         * Get the colours.
         * 
         * @return The colours, 12 bits each, a copy.
         */
        @Override
        public int[] palette()
        {
            return palette.clone();
        }
    }
}
