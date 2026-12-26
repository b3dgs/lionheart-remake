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
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

import com.b3dgs.lionheart.convert.Output;
import com.b3dgs.lionheart.convert.Provenance;
import com.b3dgs.lionheart.convert.picture.IndexedPicture;
import com.b3dgs.lionheart.core.Rgb12;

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
 * <li>{@code launcher-frame.png}: the frame of the launcher menu, 620 x 420 pixels, the colour 0 transparent, built
 * from the frame of the picture {@code programs/x_3_ext/hall.png} of the ending ({@link LauncherFrame}),
 * in the gold of {@code background.png} ({@link MenuGold});</li>
 * <li>{@code launcher-title.png}: the logo of the introduction for the launcher menu, 192 x 64 pixels, the colour 0
 * transparent, in the same gold.</li>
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
    /** Picture of the ending whose frame is the one of the launcher menu, in the original material. */
    private static final String HALL = "programs/x_3_ext/hall.png";
    /** Logo of the introduction, the one of the launcher menu, in the original material. */
    private static final String INTRO_TITLE = "programs/x_1_int/title.png";
    /** Name of the logo of the main menu. */
    private static final String TITLE = "title";
    /** What the provenance says of the rights on every picture. */
    private static final String RIGHTS = " All rights reserved by their holders, published by decision of the"
                                         + " repository owner";
    /** What the provenance says of the colours of the pictures of the launcher menu. */
    private static final String IN_GOLD = ", in the gold of the frame of original/programs/x_x_opt.";
    /** What the provenance says of the pictures of the menu screens. */
    private static final String FROM_PROGRAM = "Converted from original/programs/x_x_opt." + RIGHTS;
    /** What the provenance says of the frame of the launcher menu. */
    private static final String FROM_ENDING = "Built from the frame of the picture original/programs/x_3_ext/hall.png,"
                                              + " chosen by the repository owner" + IN_GOLD + RIGHTS;
    /** What the provenance says of the logo of the launcher menu. */
    private static final String FROM_INTRO = "Converted from original/programs/x_1_int/title.png, chosen by the owner"
                                             + IN_GOLD + RIGHTS;
    /** Name of the frame of the launcher menu. */
    private static final String LAUNCHER_FRAME = "launcher-frame";
    /** Name of the logo of the launcher menu. */
    private static final String LAUNCHER_TITLE = "launcher-title";
    /** Name of the picture of the frame. */
    private static final String BACKGROUND = "background";
    /** Extension of a picture. */
    private static final String PNG = ".png";
    /** Between a folder and a file. */
    private static final String SEPARATOR = "/";

    /**
     * Create the helper, never used.
     */
    private MenuPictures()
    {
        super();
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
            title[FIRST_TITLE_COLOR + i] = Rgb12.toRgb(TITLE_COLORS[i]);
        }
        write(output, names, "background-title", opaque(background, title));
        for (final String name : new String[]
        {
            "emblem", TITLE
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
        final int[] gold = background.getPalette();
        final IndexedPicture frame = LauncherFrame.create(IndexedPicture.read(original.resolve(HALL)));
        write(output, names, LAUNCHER_FRAME, copy(frame, MenuGold.paintFrame(frame.getPalette(), gold), 0));
        names.put(LAUNCHER_FRAME + PNG, FROM_ENDING);
        final IndexedPicture logo = IndexedPicture.read(original.resolve(INTRO_TITLE));
        write(output, names, LAUNCHER_TITLE, copy(logo, MenuGold.paintLogo(logo.getPalette(), gold), 0));
        names.put(LAUNCHER_TITLE + PNG, FROM_INTRO);
        output.write(FOLDER + "/provenance.json", provenance(names));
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
     * @param transparent The transparent colour, which the one of the source takes (the colour 16 in the logo of the
     *            introduction), {@code -1} for none.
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
                final boolean hole = transparent >= 0 && source.isTransparent(x, y);
                picture.set(x, y, hole ? transparent : source.get(x, y));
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
        final Map<String, Provenance.Origin> files = new LinkedHashMap<>();
        for (final Map.Entry<String, String> entry : names.entrySet())
        {
            files.put(entry.getKey(),
                      new Provenance.Origin(Provenance.THALION, Provenance.THALION_LICENSE, entry.getValue()));
        }
        return Provenance.bytes(files);
    }
}
