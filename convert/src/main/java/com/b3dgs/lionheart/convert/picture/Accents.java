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

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The accented letters and the inverted signs added to each font, drawn from the letter of the font and a mark of its
 * own style: acute, grave, circumflex, diaeresis, tilde above the letter, cedilla under it. The inverted <code>!</code>
 * and <code>?</code> are the signs turned upside down. Nothing is taken from the old remake: its fonts have another
 * style. The glyphs follow those of the original in the page, in extra rows.
 */
final class Accents
{
    /** Accented letters of the languages of the game. */
    static final String MARKED = "ÀÁÂÃÄÇÈÉÊËÌÍÎÏÑÒÓÔÕÖÙÚÛÜàáâãäçèéêëìíîïñòóôõöùúûü";
    /** Inverted signs of the languages of the game. */
    static final String INVERTED = "¡¿";
    /** Height of a mark above a letter, before scale. */
    private static final int MARK_HEIGHT = 2;
    /** Index of the field base x in a base glyph. */
    private static final int BASE_X = 0;
    /** Index of the field base y in a base glyph. */
    private static final int BASE_Y = 1;
    /** Index of the field width in a base glyph. */
    private static final int BASE_WIDTH = 2;
    /** Index of the field advance in a base glyph. */
    private static final int BASE_ADVANCE = 3;
    /** Palette index of the ink. */
    private static final int INK = 1;
    /** Row of a mark with a dot in the middle. */
    private static final String MIDDLE = ".#.";
    /** Row of a mark with a dot at each side. */
    private static final String SIDES = "#.#";
    /** Mark per combining character, rows of the mark from the top, <code>#</code> is ink. */
    private static final Map<Character, String[]> MARKS = Map.of((char) 0x0301,
                                                                    new String[]
                                                                    {
                                                                        "..#", MIDDLE
                                                                    },
                                                                    (char) 0x0300,
                                                                    new String[]
                                                                    {
                                                                        "#..", MIDDLE
                                                                    },
                                                                    (char) 0x0302,
                                                                    new String[]
                                                                    {
                                                                        MIDDLE, SIDES
                                                                    },
                                                                    (char) 0x0308,
                                                                    new String[]
                                                                    {
                                                                        "...", SIDES
                                                                    },
                                                                    (char) 0x0303,
                                                                    new String[]
                                                                    {
                                                                        ".#.#", "#.#."
                                                                    },
                                                                    (char) 0x0327,
                                                                    new String[]
                                                                    {
                                                                        ".#", "#."
                                                                    });
    /** Combining cedilla. */
    private static final char CEDILLA = (char) 0x0327;

    /**
     * Get the characters added to a font: those whose letter the font has.
     * 
     * @param name The name of the font.
     * @param letters The letters of the font.
     * @return The characters, in the order of their glyphs.
     */
    static List<Character> characters(String name, String letters)
    {
        final List<Character> characters = new ArrayList<>();
        for (final char c : (MARKED + INVERTED).toCharArray())
        {
            if (letters.indexOf(base(c)) >= 0)
            {
                characters.add(c);
            }
        }
        return characters;
    }

    /**
     * Get the height above the letter given to the marks.
     * 
     * @param name The name of the font.
     * @return The height in pixels.
     */
    static int above(String name)
    {
        return MARK_HEIGHT * scale(name) + gap(name);
    }

    /**
     * Get the height under the letter given to the cedilla.
     * 
     * @param name The name of the font.
     * @return The height in pixels.
     */
    static int below(String name)
    {
        return MARK_HEIGHT * scale(name);
    }

    /**
     * Get the height of a glyph of this class.
     * 
     * @param spec The font.
     * @param c The character.
     * @return The height in pixels.
     */
    static int height(Fonts.Spec spec, char c)
    {
        if (INVERTED.indexOf(c) >= 0)
        {
            return spec.glyphHeight();
        }
        return spec.glyphHeight() + above(spec.name()) + below(spec.name());
    }

    /**
     * Get the letter of an accented letter, or the sign turned upside down.
     * 
     * @param c The character.
     * @return The letter of the font it is made from.
     */
    static char base(char c)
    {
        final int index = INVERTED.indexOf(c);
        if (index >= 0)
        {
            return "!?".charAt(index);
        }
        return Normalizer.normalize(String.valueOf(c), Normalizer.Form.NFD).charAt(0);
    }

    /**
     * Draw the glyphs in the page, from its row, and describe them.
     * 
     * @param spec The font.
     * @param page The page, written.
     * @param bases The glyphs of the letters of the font: x, y, width and advance, by letter.
     * @param characters The characters to draw.
     * @param top The first free row of the page.
     * @param chars The description of the characters, completed.
     */
    static void draw(Fonts.Spec spec,
                     IndexedPicture page,
                     Map<Character, int[]> bases,
                     List<Character> characters,
                     int top,
                     StringBuilder chars)
    {
        final int rowHeight = spec.glyphHeight() + above(spec.name()) + below(spec.name());
        for (int i = 0; i < characters.size(); i++)
        {
            final char c = characters.get(i);
            final int x = i % spec.pageColumns() * spec.cellWidth();
            final int y = top + i / spec.pageColumns() * rowHeight;
            final int[] base = bases.get(base(c));
            final int height = height(spec, c);
            final int yoffset;
            if (INVERTED.indexOf(c) >= 0)
            {
                for (int py = 0; py < height; py++)
                {
                    page.copy(page, base[BASE_X], base[BASE_Y] + height - 1 - py, spec.cellWidth(), 1, x, y + py);
                }
                yoffset = 0;
            }
            else
            {
                drawAccented(spec, page, base, c, x, y);
                yoffset = -above(spec.name());
            }
            chars.append("char id=").append((int) c).append(" x=").append(x).append(" y=").append(y)
                 .append(" width=").append(base[BASE_WIDTH]).append(" height=").append(height)
                 .append(" xoffset=0 yoffset=").append(yoffset).append(" xadvance=").append(base[BASE_ADVANCE])
                 .append(" page=0\n");
        }
    }

    /**
     * Draw an accented letter: the letter, then its mark.
     * 
     * @param spec The font.
     * @param page The page.
     * @param base The glyph of the letter.
     * @param c The accented letter.
     * @param x The left of the glyph.
     * @param y The top of the glyph.
     */
    private static void drawAccented(Fonts.Spec spec, IndexedPicture page, int[] base, char c, int x, int y)
    {
        final String name = spec.name();
        final int above = above(name);
        page.copy(page, base[BASE_X], base[BASE_Y], spec.cellWidth(), spec.glyphHeight(), x, y + above);
        final IndexedPicture.Bounds bounds = bounds(page, x, y + above, spec);
        final int first = bounds.minY() - (y + above);
        final int center = (bounds.minX() + bounds.maxX() + 1) / 2 - x;
        final char mark = Normalizer.normalize(String.valueOf(c), Normalizer.Form.NFD).charAt(1);
        final String[] rows = MARKS.get(mark);
        final int scale = scale(name);
        final int width = rows[0].length() * scale;
        final int left = Math.max(0, Math.min(spec.cellWidth() - width, center - width / 2));
        final int markTop;
        if (mark == CEDILLA)
        {
            markTop = above + spec.glyphHeight();
        }
        else
        {
            markTop = Math.max(0, above + first - gap(name) - rows.length * scale);
        }
        for (int row = 0; row < rows.length * scale; row++)
        {
            drawRow(page, rows[row / scale], scale, x + left, y + markTop + row);
        }
    }

    /**
     * Get the bounds of the ink of a letter.
     * 
     * @param page The page.
     * @param x The left of the glyph.
     * @param y The top of the letter.
     * @param spec The font.
     * @return The bounds, in the page.
     */
    private static IndexedPicture.Bounds bounds(IndexedPicture page, int x, int y, Fonts.Spec spec)
    {
        final IndexedPicture letter = new IndexedPicture(spec.cellWidth(), spec.glyphHeight(), page.getPalette(), 0);
        letter.copy(page, x, y, spec.cellWidth(), spec.glyphHeight(), 0, 0);
        final IndexedPicture.Bounds bounds = letter.bounds();
        return new IndexedPicture.Bounds(x + bounds.minX(), x + bounds.maxX(), y + bounds.minY(), y + bounds.maxY());
    }

    /**
     * Draw a row of a mark.
     * 
     * @param page The page.
     * @param row The pixels of the row, <code>#</code> is ink.
     * @param scale The size of a pixel.
     * @param x The left of the mark.
     * @param y The row in the page.
     */
    private static void drawRow(IndexedPicture page, String row, int scale, int x, int y)
    {
        for (int column = 0; column < row.length() * scale; column++)
        {
            if (row.charAt(column / scale) == '#')
            {
                page.set(x + column, y, INK);
            }
        }
    }

    /**
     * Get the scale of the marks of a font.
     * 
     * @param name The name of the font.
     * @return The scale, one for the small fonts.
     */
    private static int scale(String name)
    {
        return "large".equals(name) ? 2 : 1;
    }

    /**
     * Get the empty rows between a mark and the letter.
     * 
     * @param name The name of the font.
     * @return The rows, none in the font of the panel.
     */
    private static int gap(String name)
    {
        return "panel".equals(name) ? 0 : 1;
    }

    /**
     * Not instantiable.
     */
    private Accents()
    {
        throw new UnsupportedOperationException();
    }
}
