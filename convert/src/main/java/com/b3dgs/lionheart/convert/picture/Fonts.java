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
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.b3dgs.lionheart.convert.Output;
import com.b3dgs.lionheart.convert.Provenance;

/**
 * The fonts of the original to the folder {@code panel/fonts/}: for each, a page {@code font-<name>.png} (the ink in
 * white, the rest transparent, so that a tint colours it) and its description {@code font-<name>.fnt}, a BMFont text
 * file that {@code FontLoader} reads. The description is also the list of the glyphs: one line {@code char id=<code>}
 * for each character the font draws, its code the Unicode code point.
 * 
 * <ul>
 * <li>{@code panel}: the font of the messages of the program ({@code original/sprites/font.png}): 64 glyphs, the
 * characters of 32 to 95 (capitals, digits, signs), 6 pixels wide, 5 lines;</li>
 * <li>{@code loading}: {@code picture_font}, the font of the texts over the pictures and of the cinematics
 * ({@code original/pictures/picture_font.png}): 76 glyphs of 11 lines, A to Z, a to z, 0 to 9 and
 * {@code , . : ? ! / ( ) + & - < > '}, each with its own advance, the space 6 pixels without a glyph;</li>
 * <li>{@code large}: the large font of the menu and the cinematics ({@code original/programs/font.png}): the same
 * 76 characters, 22 lines, the space 10 pixels without a glyph.</li>
 * </ul>
 * 
 * <p>
 * The backquote of the original, drawn as the apostrophe, is not listed. A character without a glyph is not drawn.
 * </p>
 */
public final class Fonts
{
    /** Folder of the files. */
    public static final String FOLDER = "panel/fonts";
    /** The characters of the large fonts, in the order of their glyphs. */
    public static final String LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz"
                                          + "0123456789,.:?!/()+&-<>'";
    /** The characters of the font of the panel, in the order of its glyphs: the codes 32 to 95. */
    public static final String PANEL_LETTERS =
        " !\"#$%&'()*+,-./0123456789:;<=>?@ABCDEFGHIJKLMNOPQRSTUVWXYZ[\\]^_";
    /** Advances of the font of the loading texts, by glyph. */
    private static final String LOADING_ADVANCES = "11 9 9 10 8 8 10 10 5 6 10 8 13 11 10 9 10 9 7 9 10 11 16 9"
                                                   + " 11 8 8 8 6 8 7 6 8 9 5 5 9 5 13 9 7 8 8 8 6 6 9 9 13 7 8 7 8 5"
                                                   + " 7 7 9 7 7 7 7 7 6 6 6 7 6 6 5 5 4 12 4 5 5 6";
    /** Advances of the large font, by glyph. */
    private static final String LARGE_ADVANCES = "21 17 16 19 16 15 17 19 8 10 17 15 24 19 19 16 19 16 12 16 19 21"
                                                 + " 26 16 20 13 13 14 11 14 11 9 13 16 8 8 15 8 24 16 12 14 14 11 9 9"
                                                 + " 15 15 16 12 15 11 14 10 12 12 15 12 13 12 12 13 8 8 8 13 10 11 8 8"
                                                 + " 9 21 7 6 6 6";
    /** Advances of the font of the panel. */
    private static final String PANEL_ADVANCES = "6";
    /** Ink index of the pictures of the original. */
    private static final int INK = 1;
    /** Colour of the ink in the pages. */
    private static final int WHITE = 0xFFFFFF;
    /** Index of the field of the name. */
    private static final int NAME = 0;
    /** Index of the field of the source file. */
    private static final int SOURCE = 1;
    /** Index of the field of the width of a cell. */
    private static final int CELL_WIDTH = 2;
    /** Index of the field of the height of a cell. */
    private static final int CELL_HEIGHT = 3;
    /** Index of the field of the lines of a glyph. */
    private static final int GLYPH_HEIGHT = 4;
    /** Index of the field of the columns of the source. */
    private static final int SOURCE_COLUMNS = 5;
    /** Index of the field of the columns of the page. */
    private static final int PAGE_COLUMNS = 6;
    /** Index of the field of the height of a line. */
    private static final int LINE_HEIGHT = 7;
    /** Index of the field of the advance of the space. */
    private static final int SPACE = 8;
    /** Name of the font of the panel. */
    private static final String PANEL = "panel";
    /** Name of the font of the loading texts. */
    private static final String LOADING = "loading";
    /** Extension of a page. */
    private static final String PNG = ".png";
    /** Extension of a description. */
    private static final String FNT = ".fnt";
    /** Separator of a path. */
    private static final String SLASH = "/";
    /** Separator of the values of a list. */
    private static final String BLANK = " ";
    /** End of the line of a character. */
    private static final String END = " page=0\n";
    /** The fonts: name, source, cell width, cell height, glyph lines, columns of the source, columns of the page. */
    private static final String[] FONTS_SPEC =
    {
        PANEL + ";sprites/font.png;8;5;5;64;16;7;0", LOADING + ";pictures/picture_font.png;16;11;11;76;19;12;6",
        "large;programs/font.png;34;24;22;10;10;23;10",
    };

    /**
     * Create the helper, never used.
     */
    private Fonts()
    {
        super();
    }

    /**
     * Get the fonts.
     * 
     * @return The fonts to convert.
     */
    static List<Spec> specs()
    {
        final List<Spec> specs = new ArrayList<>();
        for (final String font : FONTS_SPEC)
        {
            final String[] f = font.split(";");
            specs.add(new Spec(f[NAME],
                               f[SOURCE],
                               Integer.parseInt(f[CELL_WIDTH]),
                               Integer.parseInt(f[CELL_HEIGHT]),
                               Integer.parseInt(f[GLYPH_HEIGHT]),
                               Integer.parseInt(f[SOURCE_COLUMNS]),
                               Integer.parseInt(f[PAGE_COLUMNS]),
                               Integer.parseInt(f[LINE_HEIGHT]),
                               Integer.parseInt(f[SPACE])));
        }
        return specs;
    }

    /**
     * Get the characters of a font.
     * 
     * @param name The name of the font.
     * @return The characters in the order of the glyphs.
     */
    static String letters(String name)
    {
        if (PANEL.equals(name))
        {
            return PANEL_LETTERS;
        }
        return LETTERS;
    }

    /**
     * Get the advances of a font.
     * 
     * @param name The name of the font.
     * @param count The number of glyphs.
     * @return The advance of each glyph in pixels.
     */
    static int[] advances(String name, int count)
    {
        final int[] advances = new int[count];
        if (PANEL.equals(name))
        {
            Arrays.fill(advances, Integer.parseInt(PANEL_ADVANCES));
        }
        else
        {
            final String[] values = split(name);
            for (int i = 0; i < count; i++)
            {
                advances[i] = Integer.parseInt(values[i]);
            }
        }
        return advances;
    }

    /**
     * Get the advances of a proportional font as text.
     * 
     * @param name The name of the font.
     * @return The advances, in the order of the glyphs.
     */
    private static String[] split(String name)
    {
        if (LOADING.equals(name))
        {
            return LOADING_ADVANCES.split(BLANK);
        }
        return LARGE_ADVANCES.split(BLANK);
    }

    /**
     * Convert the fonts.
     * 
     * @param original The folder {@code original}.
     * @param output The output.
     * @throws IOException If a file cannot be read or written.
     */
    public static void convert(Path original, Output output) throws IOException
    {
        final List<String> names = new ArrayList<>();
        for (final Spec spec : specs())
        {
            final IndexedPicture source = IndexedPicture.read(original.resolve(spec.source()));
            final String letters = letters(spec.name());
            final int[] advances = advances(spec.name(), letters.length());
            final int rows = (letters.length() + spec.pageColumns() - 1) / spec.pageColumns();
            final List<Character> accents = Accents.characters(letters);
            final int accentRows = (accents.size() + spec.pageColumns() - 1) / spec.pageColumns();
            final int accentHeight = spec.glyphHeight() + Accents.above(spec.name()) + Accents.below(spec.name());
            final IndexedPicture page = new IndexedPicture(spec.pageColumns() * spec.cellWidth(),
                                                           rows * spec.glyphHeight() + accentRows * accentHeight,
                                                           new int[]
                                                           {
                                                               0, WHITE
                                                           },
                                                           0);
            final StringBuilder chars = new StringBuilder();
            final Map<Character, int[]> bases = new HashMap<>();
            for (int glyph = 0; glyph < advances.length; glyph++)
            {
                glyph(spec, source, page, glyph, letters.charAt(glyph), advances[glyph], chars, bases);
            }
            Accents.draw(spec, page, bases, accents, rows * spec.glyphHeight(), chars);
            final String file = "font-" + spec.name();
            output.write(FOLDER + SLASH + file + PNG, page.toPng());
            final String description = description(spec, page, letters.length() + accents.size(), chars);
            output.write(FOLDER + SLASH + file + FNT, description.getBytes(StandardCharsets.UTF_8));
            names.add(file + PNG);
            names.add(file + FNT);
        }
        output.write(FOLDER + "/provenance.json", Provenance.bytes(names, Provenance.Origin.ORIGINAL));
    }

    /**
     * Get the number of characters that have no glyph at the start of the characters of a font.
     * 
     * @param spec The font.
     * @return 1 when the space has no glyph, else 0.
     */
    private static int space(Spec spec)
    {
        return Math.min(1, spec.space());
    }

    /**
     * Copy a glyph into the page and describe it.
     * 
     * @param spec The font.
     * @param source The file of the original.
     * @param page The page.
     * @param glyph The number of the glyph.
     * @param letter The character.
     * @param advance The advance.
     * @param chars The lines of the characters, completed.
     * @param bases The base of each letter: x, y, width and advance, completed.
     */
    private static void glyph(Spec spec,
                              IndexedPicture source,
                              IndexedPicture page,
                              int glyph,
                              char letter,
                              int advance,
                              StringBuilder chars,
                              Map<Character, int[]> bases)
    {
        final int sx = glyph % spec.sourceColumns() * spec.cellWidth();
        final int sy = glyph / spec.sourceColumns() * spec.cellHeight();
        final int dx = glyph % spec.pageColumns() * spec.cellWidth();
        final int dy = glyph / spec.pageColumns() * spec.glyphHeight();
        int right = 0;
        for (int y = 0; y < spec.glyphHeight(); y++)
        {
            for (int x = 0; x < spec.cellWidth(); x++)
            {
                if (source.get(sx + x, sy + y) == INK)
                {
                    page.set(dx + x, dy + y, 1);
                    right = Math.max(right, x + 1);
                }
            }
        }
        for (int y = spec.glyphHeight(); y < spec.cellHeight(); y++)
        {
            for (int x = 0; x < spec.cellWidth(); x++)
            {
                if (source.get(sx + x, sy + y) == INK)
                {
                    throw new IllegalStateException("Ink under the glyph " + glyph + " of " + spec.name());
                }
            }
        }
        final int width = Math.max(1, Math.clamp(advance, right, Math.max(right, spec.cellWidth())));
        bases.put(letter, new int[]
        {
            dx, dy, width, advance
        });
        chars.append("char id=").append((int) letter).append(" x=").append(dx).append(" y=").append(dy)
             .append(" width=").append(width).append(" height=").append(spec.glyphHeight())
             .append(" xoffset=0 yoffset=0 xadvance=").append(advance).append(END);
    }

    /**
     * Write the description of a font.
     * 
     * @param spec The font.
     * @param page The page.
     * @param count The number of characters with a glyph.
     * @param chars The lines of the characters with a glyph.
     * @return The text of the file.
     */
    private static String description(Spec spec, IndexedPicture page, int count, StringBuilder chars)
    {
        final StringBuilder text = new StringBuilder();
        text.append("info face=\"lionheart-").append(spec.name()).append("\" size=").append(spec.glyphHeight())
            .append('\n');
        text.append("common lineHeight=").append(spec.lineHeight()).append(" base=").append(spec.glyphHeight())
            .append(" scaleW=").append(page.getWidth()).append(" scaleH=").append(page.getHeight())
            .append(" pages=1\n");
        text.append("page id=0 file=\"font-").append(spec.name()).append(PNG).append("\"\n");
        text.append("chars count=").append(count + space(spec)).append('\n');
        if (space(spec) > 0)
        {
            text.append("char id=32 x=0 y=0 width=0 height=0 xoffset=0 yoffset=0 xadvance=").append(spec.space())
                .append(END);
        }
        return text.append(chars).toString();
    }

    /**
     * A font to convert.
     * 
     * @param name The name.
     * @param source The file of the original.
     * @param cellWidth The width of a cell of the source.
     * @param cellHeight The height of a cell of the source.
     * @param glyphHeight The lines of a glyph, at the top of its cell.
     * @param sourceColumns The cells by row in the source.
     * @param pageColumns The glyphs by row in the page.
     * @param lineHeight The distance between two lines of text.
     * @param space The advance of the space when it has no glyph, 0 when it is a glyph.
     */
    record Spec(String name,
                String source,
                int cellWidth,
                int cellHeight,
                int glyphHeight,
                int sourceColumns,
                int pageColumns,
                int lineHeight,
                int space)
    {
    }
}
