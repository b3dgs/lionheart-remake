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
package com.b3dgs.lionheart.convert.menu;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;

import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionheart.convert.Output;
import com.b3dgs.lionheart.convert.picture.IndexedPicture;

/**
 * The pictures of the menu screens of the original to the folder {@code menu/} (menu.md, "Pictures and their
 * positions"):
 * 
 * <ul>
 * <li>{@code background.png}: the frame of 240 x 141 pixels, with the palette of the options, the game over and the
 * continue;</li>
 * <li>{@code background-title.png}: the same frame with the palette of the main menu, whose colours 10 to 15 are
 * blue and green instead of brown and red;</li>
 * <li>{@code emblem.png}: the crown of 96 x 50 pixels, opaque (its black is drawn over the frame);</li>
 * <li>{@code title.png}: the logo of 192 x 66 pixels, opaque;</li>
 * <li>{@code hero-0.png} to {@code hero-6.png}: the seven pictures of the hero of the continue, 64 x 63 pixels, the
 * colour 0 transparent, with the colours 16 to 31 of the menu palette;</li>
 * <li>{@code launcher-frame.png}: the larger frame of the launcher menu, 297 x 200 pixels, the colour 0 transparent,
 * assembled by the owner from elements of the options screen that the original does not use
 * ({@code original/unused/options_test.png}): a band of two corners and a crown at the top, the same at the bottom, an
 * ornament at each side;</li>
 * <li>{@code launcher-logo.png}: the small logo of these elements, 131 x 45 pixels, the colour 0 transparent
 * ({@code original/unused/options.png}).</li>
 * </ul>
 * 
 * <p>
 * The pictures are written with the 16 colours of their palette in 8 bits, the colours of the Amiga (4 bits per
 * component) expanded to 8 bits.
 * </p>
 */
public final class MenuPictures
{
    /** Folder of the files in the resources of the game. */
    public static final String FOLDER = "menu";
    /** Number of pictures of the hero. */
    public static final int HEROES = 7;
    /** Number of colours of a picture. */
    public static final int COLORS = 16;
    /** First colour of the main menu palette that differs from the menu palette. */
    private static final int FIRST_TITLE_COLOR = 10;
    /** Colours 10 to 15 of the palette of the main menu, {@code 0xRGB} of 4 bits. */
    private static final int[] TITLE_COLORS =
    {
        0xCC9, 0x9A8, 0x698, 0x477, 0x256, 0x135
    };
    /** Folder of the source pictures, in the original material. */
    private static final String SOURCE = "programs/x_x_opt/";
    /** Folder of the elements that the original does not use, in the original material. */
    private static final String UNUSED = "unused/";
    /** The larger frame in {@code options_test.png}. */
    private static final Part FRAME = new Part(0, 22, 297, 200);
    /** The small logo in {@code options.png}. */
    private static final Part LOGO = new Part(12, 89, 131, 45);
    /** What the provenance says of the pictures of the menu screens. */
    private static final String FROM_PROGRAM = "Converted from original/programs/x_x_opt. All rights reserved by their"
                                               + " holders, published by decision of the repository owner";
    /** What the provenance says of the pictures of the launcher menu. */
    private static final String FROM_UNUSED = "Converted from original/unused, elements of the options screen that the"
                                              + " original does not use, given by the repository owner. All rights"
                                              + " reserved by their holders, published by decision of the repository"
                                              + " owner";
    /** Name of the picture of the frame. */
    private static final String BACKGROUND = "background";
    /** Extension of a picture. */
    private static final String PNG = ".png";
    /** Between a folder and a file. */
    private static final String SEPARATOR = "/";
    /** Bits of a component of the Amiga palette. */
    private static final int NIBBLE = 4;
    /** Bits of a byte. */
    private static final int BYTE = 8;
    /** Mask of a component of the Amiga palette. */
    private static final int MASK = 0xF;
    /** Factor from 4 to 8 bits. */
    private static final int EXPAND = 17;

    /**
     * Create the helper, never used.
     */
    private MenuPictures()
    {
        super();
    }

    /**
     * Get a colour of the Amiga palette as 8 bits per component.
     * 
     * @param rgb The colour, {@code 0xRGB} of 4 bits per component.
     * @return The colour, {@code 0xRRGGBB}.
     */
    public static int expand(int rgb)
    {
        final int red = (rgb >> NIBBLE * 2 & MASK) * EXPAND;
        final int green = (rgb >> NIBBLE & MASK) * EXPAND;
        final int blue = (rgb & MASK) * EXPAND;
        return red << BYTE * 2 | green << BYTE | blue;
    }

    /**
     * Convert the pictures.
     * 
     * @param original The original material.
     * @param output The output.
     * @throws IOException If a picture cannot be read or a file cannot be written.
     */
    public static void convert(Path original, Output output) throws IOException
    {
        final Map<String, String> names = new TreeMap<>();
        final IndexedPicture background = IndexedPicture.read(original.resolve(SOURCE + BACKGROUND + PNG));
        write(output, names, BACKGROUND, opaque(background, background.getPalette()));
        final int[] title = background.getPalette();
        for (int i = 0; i < TITLE_COLORS.length; i++)
        {
            title[FIRST_TITLE_COLOR + i] = expand(TITLE_COLORS[i]);
        }
        write(output, names, "background-title", opaque(background, title));
        for (final String name : new String[]
        {
            "emblem", "title"
        })
        {
            final IndexedPicture picture = IndexedPicture.read(original.resolve(SOURCE + name + PNG));
            write(output, names, name, opaque(picture, picture.getPalette()));
        }
        for (int i = 0; i < HEROES; i++)
        {
            final IndexedPicture hero = IndexedPicture.read(original.resolve(SOURCE + "hero_0" + i + PNG));
            write(output, names, "hero-" + i, copy(hero, hero.getPalette(), 0));
        }
        final IndexedPicture frame = IndexedPicture.read(original.resolve(UNUSED + "options_test.png"));
        names.put(writePart(output, "launcher-frame", frame, FRAME), FROM_UNUSED);
        final IndexedPicture elements = IndexedPicture.read(original.resolve(UNUSED + "options.png"));
        names.put(writePart(output, "launcher-logo", elements, LOGO), FROM_UNUSED);
        output.write(FOLDER + "/provenance.json", provenance(names));
    }

    /**
     * Write a part of a picture of the unused elements, the colour 0 transparent. Their palette holds each component
     * of the Amiga in the high half of a byte ({@code F0} for 15): it is written as the other pictures have it, the
     * 4 bits expanded to 8.
     * 
     * @param output The output.
     * @param name The name of the picture, without extension.
     * @param source The source picture.
     * @param part The part.
     * @return The name of the file written.
     * @throws IOException If the file cannot be written.
     */
    private static String writePart(Output output, String name, IndexedPicture source, Part part) throws IOException
    {
        final int[] palette = source.getPalette();
        final int[] colors = new int[COLORS];
        for (int i = 0; i < COLORS; i++)
        {
            final int red = palette[i] >> BYTE * 2 + NIBBLE & MASK;
            final int green = palette[i] >> BYTE + NIBBLE & MASK;
            final int blue = palette[i] >> NIBBLE & MASK;
            colors[i] = expand(red << NIBBLE * 2 | green << NIBBLE | blue);
        }
        final IndexedPicture picture = new IndexedPicture(part.width(), part.height(), colors, 0);
        picture.copy(source, part.x(), part.y(), part.width(), part.height(), 0, 0);
        output.write(FOLDER + SEPARATOR + name + PNG, picture.toPng());
        return name + PNG;
    }

    /**
     * Copy a picture with every colour drawn, the colour 0 included, and a palette of 16 colours.
     * 
     * @param source The source picture.
     * @param palette The palette to give, at least 16 colours.
     * @return The picture.
     */
    private static IndexedPicture opaque(IndexedPicture source, int[] palette)
    {
        return copy(source, palette, -1);
    }

    /**
     * Copy a picture with a palette of 16 colours.
     * 
     * @param source The source picture.
     * @param palette The palette to give, at least 16 colours.
     * @param transparent The transparent colour, {@code -1} for none.
     * @return The picture.
     */
    private static IndexedPicture copy(IndexedPicture source, int[] palette, int transparent)
    {
        final int[] colors = new int[COLORS];
        System.arraycopy(palette, 0, colors, 0, COLORS);
        final IndexedPicture picture = new IndexedPicture(source.getWidth(), source.getHeight(), colors, transparent);
        for (int y = 0; y < source.getHeight(); y++)
        {
            for (int x = 0; x < source.getWidth(); x++)
            {
                picture.set(x, y, source.get(x, y));
            }
        }
        return picture;
    }

    /**
     * Write a picture.
     * 
     * @param output The output.
     * @param names The names written with what the provenance says of them, to complete.
     * @param name The name of the picture, without extension.
     * @param picture The picture.
     * @throws IOException If the file cannot be written.
     */
    private static void write(Output output, Map<String, String> names, String name, IndexedPicture picture)
        throws IOException
    {
        output.write(FOLDER + SEPARATOR + name + PNG, picture.toPng());
        names.put(name + PNG, FROM_PROGRAM);
    }

    /**
     * Write the provenance of the files.
     * 
     * @param names The names of the files, in order, with what the provenance says of each.
     * @return The content of {@code provenance.json}.
     */
    private static byte[] provenance(Map<String, String> names)
    {
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name("format").value("game.provenance");
        writer.name("version").value(1);
        writer.name("files").beginObject();
        for (final Map.Entry<String, String> entry : names.entrySet())
        {
            writer.name(entry.getKey()).beginObject();
            writer.name("author").value("Thalion Software GmbH, 1993");
            writer.name("source").value("generated");
            writer.name("license").value("LicenseRef-Thalion-Lionheart");
            writer.name("tools").beginArray().value("lionheart-remake-convert").endArray();
            writer.name("comment").value(entry.getValue());
            writer.endObject();
        }
        writer.endObject();
        writer.endObject();
        return writer.toBytes();
    }

    /**
     * A part of a picture.
     * 
     * @param x The left of its pixels.
     * @param y The top of its pixels.
     * @param width The width of its pixels.
     * @param height The height of its pixels.
     */
    private record Part(int x, int y, int width, int height)
    {
        // Record
    }
}
