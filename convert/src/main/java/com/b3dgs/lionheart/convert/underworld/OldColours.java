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
package com.b3dgs.lionheart.convert.underworld;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import com.b3dgs.lionheart.convert.picture.IndexedPicture;
import com.b3dgs.lionheart.theme.ThemeColor;

/**
 * The colours of the old remake in the colour registers of the game (docs/remake/underworld.md, "Colours"). A colour of
 * the old pictures has 4 bits by component with a low digit of 0 or of the same value; it becomes the colour of 12 bits
 * of its high digits. The tiles and the actors have {@value ThemeColor#COLORS} colours then, the registers of a theme.
 */
final class OldColours
{
    /** Bits of a component. */
    private static final int BITS = 8;
    /** Bits of a digit. */
    private static final int DIGIT_BITS = 4;
    /** Mask of a digit. */
    private static final int DIGIT = 0xF;
    /** A digit of 4 bits to a component of 8 bits. */
    private static final int NIBBLE = 17;
    /** Components of a colour. */
    private static final int COMPONENTS = 3;
    /** Bit of a fade that subtracts the red, then green and blue on the next lower bits ({@link ThemeColor#fade}). */
    private static final int FADE_SIGN = 14;

    /**
     * Get the colour of 12 bits of a colour of the old remake.
     * 
     * @param rgb The colour, {@code 0xRRGGBB}.
     * @return The colour, {@code 0xRRGGBB}, each component twice its high digit.
     */
    static int convert(int rgb)
    {
        int converted = 0;
        for (int i = COMPONENTS - 1; i >= 0; i--)
        {
            converted = converted << BITS | digit(rgb, i) * NIBBLE;
        }
        return converted;
    }

    /**
     * Get the colours of a palette.
     * 
     * @param palette The palette of a picture of the old remake.
     * @return The colours of 12 bits, by index.
     */
    static int[] convert(int[] palette)
    {
        final int[] converted = new int[palette.length];
        for (int i = 0; i < converted.length; i++)
        {
            converted[i] = convert(palette[i]);
        }
        return converted;
    }

    /**
     * Get the high digit of a component.
     * 
     * @param rgb The colour, {@code 0xRRGGBB}.
     * @param component The component, 0 for blue, 1 for green, 2 for red.
     * @return The digit.
     */
    private static int digit(int rgb, int component)
    {
        return rgb >> component * BITS + DIGIT_BITS & DIGIT;
    }

    /**
     * Get the palette of the registers: black, then the colours of the pictures, in the order of the pictures and of
     * the values of their colours.
     * 
     * @param pictures The pictures.
     * @return The {@value ThemeColor#COLORS} colours, {@code 0xRRGGBB}.
     * @throws IllegalArgumentException If the pictures have not {@value ThemeColor#COLORS} colours.
     */
    static int[] getPalette(List<IndexedPicture> pictures)
    {
        final Set<Integer> colors = new java.util.LinkedHashSet<>();
        colors.add(Integer.valueOf(0));
        for (final IndexedPicture picture : pictures)
        {
            colors.addAll(getColours(picture));
        }
        if (colors.size() != ThemeColor.COLORS)
        {
            throw new IllegalArgumentException(colors.size() + " colours, expected " + ThemeColor.COLORS);
        }
        return colors.stream().mapToInt(Integer::intValue).toArray();
    }

    /**
     * Get the colours that a picture shows.
     * 
     * @param picture The picture.
     * @return The colours of 12 bits, ascending.
     */
    private static Set<Integer> getColours(IndexedPicture picture)
    {
        final Set<Integer> colors = new TreeSet<>();
        final int[] palette = picture.getPalette();
        for (int y = 0; y < picture.getHeight(); y++)
        {
            for (int x = 0; x < picture.getWidth(); x++)
            {
                if (!picture.isTransparent(x, y))
                {
                    colors.add(Integer.valueOf(convert(palette[picture.get(x, y)])));
                }
            }
        }
        return colors;
    }

    /**
     * Get the fade of the water that comes closest to the pairs of colours of the old remake: for each component, the
     * step of the least sum of the squares of the differences, the smallest step for the same sum.
     * 
     * @param water The pairs: the colours above the water in the first row, under it in the second one.
     * @return The fade, a word ({@link ThemeColor#fade(int, int)}).
     */
    static int getFade(IndexedPicture water)
    {
        int fade = 0;
        for (int i = 0; i < COMPONENTS; i++)
        {
            final int component = COMPONENTS - 1 - i;
            final int best = getStep(water, component);
            fade |= Math.abs(best) << component * DIGIT_BITS;
            if (best < 0)
            {
                fade |= 1 << FADE_SIGN - i;
            }
        }
        return fade;
    }

    /**
     * Get the step of a component that comes closest to the pairs of colours.
     * 
     * @param water The pairs.
     * @param component The component, 0 for blue, 1 for green, 2 for red.
     * @return The step, digits of 4 bits.
     */
    private static int getStep(IndexedPicture water, int component)
    {
        int best = 0;
        long least = getError(water, component, 0);
        for (int i = 2; i <= 2 * DIGIT + 1; i++)
        {
            final int step = i % 2 == 0 ? i / 2 : -(i / 2);
            final long error = getError(water, component, step);
            if (error < least)
            {
                least = error;
                best = step;
            }
        }
        return best;
    }

    /**
     * Get the sum of the squares of the differences of a step of a component.
     * 
     * @param water The pairs.
     * @param component The component, 0 for blue, 1 for green, 2 for red.
     * @param step The step, digits of 4 bits.
     * @return The sum.
     */
    private static long getError(IndexedPicture water, int component, int step)
    {
        final int[] palette = water.getPalette();
        long error = 0;
        for (int x = 0; x < water.getWidth(); x++)
        {
            final int faded = Math.clamp((long) digit(palette[water.get(x, 0)], component) + step, 0, DIGIT) * NIBBLE;
            final int wet = palette[water.get(x, 1)] >> component * BITS & (1 << BITS) - 1;
            error += (long) (faded - wet) * (faded - wet);
        }
        return error;
    }

    /**
     * Get the colour under the water of a colour of the old remake, rounded to 12 bits.
     * 
     * @param water The pairs.
     * @param dry The colour above the water, {@code 0xRRGGBB}.
     * @return The colour under it.
     * @throws IllegalArgumentException If no pair has the colour.
     */
    static int getWet(IndexedPicture water, int dry)
    {
        final int[] palette = water.getPalette();
        for (int x = 0; x < water.getWidth(); x++)
        {
            if (palette[water.get(x, 0)] == dry)
            {
                final int wet = palette[water.get(x, 1)];
                int rounded = 0;
                for (int i = COMPONENTS - 1; i >= 0; i--)
                {
                    final int component = wet >> i * BITS & (1 << BITS) - 1;
                    rounded = rounded << BITS | (int) Math.round((double) component / NIBBLE) * NIBBLE;
                }
                return rounded;
            }
        }
        throw new IllegalArgumentException("No pair of " + Integer.toHexString(dry));
    }

    /**
     * Create the helper, never used.
     */
    private OldColours()
    {
        throw new UnsupportedOperationException();
    }
}
