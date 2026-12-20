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

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * The colours of the programs: 4 bits per component, red highest (specs/cinematics.md 1.1).
 */
public final class Palettes
{
    /** Most colours of a palette: 5 bit planes. */
    public static final int COLORS = 32;
    /** Highest value of a component. */
    public static final int MAX = 0xF;
    /** Bits of a component. */
    private static final int NIBBLE = 4;
    /** Shift of the red component in a colour of the screen. */
    private static final int RED = 16;
    /** Shift of the green component in a colour of the screen. */
    private static final int GREEN = 8;
    /** Factor from a component to a byte. */
    private static final int EXPAND = 17;
    /** Digits of a colour in hexadecimal. */
    private static final int DIGITS = 3;
    /** Base of the hexadecimal. */
    private static final int HEX = 16;
    /** Separator of the colours of a palette. */
    private static final Pattern SPACES = Pattern.compile(" +");

    /**
     * No instance.
     */
    private Palettes()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * Read a palette: colours of three hexadecimal digits, separated by spaces.
     * 
     * @param text The palette.
     * @return The colours.
     * @throws IllegalArgumentException If a colour is not three hexadecimal digits, or more than {@link #COLORS}.
     */
    public static int[] parse(String text)
    {
        final String[] words = SPACES.split(text.trim());
        if (words.length > COLORS)
        {
            throw new IllegalArgumentException(words.length + " colours, more than " + COLORS);
        }
        final int[] colors = new int[words.length];
        for (int i = 0; i < words.length; i++)
        {
            if (words[i].length() != DIGITS)
            {
                throw new IllegalArgumentException("Not a colour of 12 bits: " + words[i]);
            }
            colors[i] = Integer.parseInt(words[i].toLowerCase(Locale.ROOT), HEX);
        }
        return colors;
    }

    /**
     * Move each component of a colour by 1 toward the target (specs/cinematics.md 1.1).
     * 
     * @param color The colour.
     * @param target The target.
     * @return The colour after one step.
     */
    public static int step(int color, int target)
    {
        int result = 0;
        for (int shift = NIBBLE * 2; shift >= 0; shift -= NIBBLE)
        {
            final int component = color >> shift & MAX;
            final int goal = target >> shift & MAX;
            result |= (component + Integer.signum(goal - component)) << shift;
        }
        return result;
    }

    /**
     * Move the colours of a palette by one step toward a target.
     * 
     * @param colors The colours, changed.
     * @param target The target, from the first colour changed.
     * @param first The first colour changed.
     * @param count The number of colours changed.
     */
    public static void step(int[] colors, int[] target, int first, int count)
    {
        for (int i = 0; i < count; i++)
        {
            colors[first + i] = step(colors[first + i], target[i]);
        }
    }

    /**
     * Get the number of steps from a palette to another: the largest distance of a component.
     * 
     * @param from The first palette.
     * @param to The target.
     * @return The steps, for the colours of both.
     */
    public static int steps(int[] from, int[] to)
    {
        int steps = 0;
        for (int i = 0; i < Math.min(from.length, to.length); i++)
        {
            for (int shift = 0; shift <= NIBBLE * 2; shift += NIBBLE)
            {
                steps = Math.max(steps, Math.abs((from[i] >> shift & MAX) - (to[i] >> shift & MAX)));
            }
        }
        return steps;
    }

    /**
     * Get the colour of the screen of a colour of a program.
     * 
     * @param color The colour, 4 bits per component.
     * @return The colour, 0xRRGGBB.
     */
    public static int toRgb(int color)
    {
        final int red = (color >> NIBBLE * 2 & MAX) * EXPAND;
        final int green = (color >> NIBBLE & MAX) * EXPAND;
        final int blue = (color & MAX) * EXPAND;
        return red << RED | green << GREEN | blue;
    }
}
