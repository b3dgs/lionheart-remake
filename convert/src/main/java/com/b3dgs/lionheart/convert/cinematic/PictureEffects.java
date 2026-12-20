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

import com.b3dgs.lionheart.convert.picture.IndexedPicture;

/**
 * The changes that the programs make to a picture before they show it, made once by the converter.
 * <ul>
 * <li>{@code +over=<file>:<x>:<y>}: another picture of the program, of the same palette, drawn at (x, y): the
 * {@code glow} of the amulet over the {@code hall} (specs/cinematics.md 11.1).</li>
 * <li>{@code +dark}: each pixel takes the palette entry nearest to half its colour, half of a component c being (c + 1)
 * &gt;&gt; 1, the distance the sum of the three squared differences, the first entry winning a tie
 * ({@code darkenScreen 032D8}, {@code findNearest 03792}, specs/cinematics.md 11.3).</li>
 * <li>{@code +lines}: a picture whose colours change at each line (extro 2, a palette per line, section 10): each line
 * keeps its own colours, at most {@value #LINE_COLORS}, numbered from 0 in the order of the palette of the
 * original.</li>
 * </ul>
 */
final class PictureEffects
{
    /** Option of the darkening. */
    static final String DARK = "dark";
    /** Option of the colours per line. */
    static final String LINES = "lines";
    /** Option of a picture drawn over. */
    static final String OVER = "over=";
    /** Colours of a line at most: 3 planes. */
    static final int LINE_COLORS = 8;

    /** Separator of the values of an option. */
    private static final String SEPARATOR = ":";
    /** Bits of a component. */
    private static final int NIBBLE = 4;
    /** Mask of a component. */
    private static final int MASK = 0xF;
    /** Value of the column in an option. */
    private static final int X = 1;
    /** Value of the row in an option. */
    private static final int Y = 2;

    /**
     * No instance.
     */
    private PictureEffects()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * Draw the pictures over and darken, as the options ask.
     *
     * @param program The folder of the program.
     * @param options The options of the picture.
     * @param picture The picture, changed.
     * @param palette The colours of the original, 12 bits each.
     * @throws IOException If a picture drawn over cannot be read.
     */
    static void apply(Path program, List<String> options, IndexedPicture picture, int[] palette) throws IOException
    {
        for (final String option : options)
        {
            if (option.startsWith(OVER))
            {
                final String[] values = option.substring(OVER.length()).split(SEPARATOR);
                final IndexedPicture over = IndexedPicture.read(program.resolve(values[0] + ".png"));
                draw(over, picture, Integer.parseInt(values[X]), Integer.parseInt(values[Y]), palette.length);
            }
        }
        if (options.contains(DARK))
        {
            applyDark(picture, palette);
        }
    }

    /**
     * Replace each colour of a picture by the nearest to its half.
     *
     * @param picture The picture, its indexes changed.
     * @param palette The colours, 12 bits each.
     */
    private static void applyDark(IndexedPicture picture, int[] palette)
    {
        final int[] nearest = darken(palette);
        for (int y = 0; y < picture.getHeight(); y++)
        {
            for (int x = 0; x < picture.getWidth(); x++)
            {
                final int index = picture.get(x, y);
                if (index < palette.length)
                {
                    picture.set(x, y, nearest[index]);
                }
            }
        }
    }

    /**
     * Draw a picture over another, its transparent pixels left out.
     *
     * @param over The picture drawn.
     * @param picture The picture drawn on.
     * @param left The column of the picture drawn.
     * @param top The row of the picture drawn.
     * @param colors The colours of the palette.
     */
    private static void draw(IndexedPicture over, IndexedPicture picture, int left, int top, int colors)
    {
        for (int y = 0; y < over.getHeight(); y++)
        {
            for (int x = 0; x < over.getWidth(); x++)
            {
                final int index = over.get(x, y);
                if (index < colors && !over.isTransparent(x, y))
                {
                    picture.set(left + x, top + y, index);
                }
            }
        }
    }

    /**
     * Get the entry nearest to half the colour of each entry of a palette.
     *
     * @param palette The colours, 12 bits each.
     * @return The nearest entry of each entry.
     */
    static int[] darken(int[] palette)
    {
        final int[] nearest = new int[palette.length];
        for (int i = 0; i < palette.length; i++)
        {
            int half = 0;
            for (int shift = NIBBLE * 2; shift >= 0; shift -= NIBBLE)
            {
                half |= ((palette[i] >> shift & MASK) + 1 >> 1) << shift;
            }
            int best = Integer.MAX_VALUE;
            for (int j = 0; j < palette.length; j++)
            {
                final int distance = distance(palette[j], half);
                if (distance < best)
                {
                    best = distance;
                    nearest[i] = j;
                }
            }
        }
        return nearest;
    }

    /**
     * Get the distance of two colours: the sum of the three squared differences of their components.
     * 
     * @param first The first colour, 12 bits.
     * @param second The second colour, 12 bits.
     * @return The distance.
     */
    private static int distance(int first, int second)
    {
        int distance = 0;
        for (int shift = NIBBLE * 2; shift >= 0; shift -= NIBBLE)
        {
            final int difference = (first >> shift & MASK) - (second >> shift & MASK);
            distance += difference * difference;
        }
        return distance;
    }

    /**
     * Number the colours of each line from 0, in the order of the palette.
     *
     * @param picture The picture, its indexes changed to those of its line.
     * @param palette The colours of the original, 12 bits each.
     * @return The colours of each line, {@value #LINE_COLORS} each, black when unused.
     * @throws IllegalArgumentException If a line has more colours than {@value #LINE_COLORS}.
     */
    static int[][] numberLines(IndexedPicture picture, int[] palette)
    {
        final int[][] lines = new int[picture.getHeight()][LINE_COLORS];
        for (int y = 0; y < picture.getHeight(); y++)
        {
            numberLine(picture, palette, y, lines[y]);
        }
        return lines;
    }

    /**
     * Number the colours of a line from 0, in the order of the palette.
     *
     * @param picture The picture, the indexes of the line changed to those of its line.
     * @param palette The colours of the original, 12 bits each.
     * @param y The line.
     * @param line The colours of the line, {@value #LINE_COLORS}, black when unused.
     * @throws IllegalArgumentException If the line has more colours than {@value #LINE_COLORS}.
     */
    private static void numberLine(IndexedPicture picture, int[] palette, int y, int[] line)
    {
        final List<Integer> used = new ArrayList<>();
        for (int x = 0; x < picture.getWidth(); x++)
        {
            final Integer index = Integer.valueOf(picture.get(x, y));
            if (index.intValue() < palette.length && !used.contains(index))
            {
                used.add(index);
            }
        }
        if (used.size() > LINE_COLORS)
        {
            throw new IllegalArgumentException("Line " + y + " has " + used.size() + " colours");
        }
        used.sort(null);
        for (int i = 0; i < used.size(); i++)
        {
            line[i] = palette[used.get(i).intValue()];
        }
        for (int x = 0; x < picture.getWidth(); x++)
        {
            final int index = picture.get(x, y);
            if (index < palette.length)
            {
                picture.set(x, y, used.indexOf(Integer.valueOf(index)));
            }
        }
    }
}
