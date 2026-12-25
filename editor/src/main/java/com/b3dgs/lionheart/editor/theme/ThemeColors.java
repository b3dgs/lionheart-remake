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
package com.b3dgs.lionheart.editor.theme;

import java.util.Set;

/**
 * The colours of a theme file: where they are, how they are read, mixed and written.
 */
final class ThemeColors
{
    /** Members whose string is a colour. */
    static final Set<String> COLOR = Set.of("color", "first", "second");
    /** Members whose strings are colours. */
    static final Set<String> COLORS = Set.of("colors", "palette", "surface");
    /** Number of components of a colour. */
    static final int COMPONENTS = 3;
    /** Value of one step of 4 bits in 8 bits. */
    static final int NIBBLE = 17;
    /** Bits of a component. */
    static final int BYTE = 8;
    /** Mask of a component. */
    static final int COMPONENT = 0xFF;

    /** Hexadecimal digits of a colour of the Amiga. */
    private static final int AMIGA_DIGITS = 3;
    /** Hexadecimal digits of a colour out of the limits. */
    private static final int DIGITS = 6;
    /** Mask of a colour. */
    private static final int RGB = 0xFFFFFF;
    /** Radix of the colours. */
    private static final int HEX = 16;

    /**
     * Parse a colour: three hexadecimal digits of the Amiga, six, or six after {@code #}.
     * 
     * @param text The text.
     * @return The colour, {@code 0xRRGGBB}.
     */
    static int parse(String text)
    {
        final String digits = text.startsWith("#") ? text.substring(1) : text;
        if (digits.length() == AMIGA_DIGITS)
        {
            int rgb = 0;
            for (int i = 0; i < AMIGA_DIGITS; i++)
            {
                rgb = rgb << BYTE | Character.digit(digits.charAt(i), HEX) * NIBBLE;
            }
            return rgb;
        }
        return Integer.parseInt(digits, HEX) & RGB;
    }

    /**
     * Tell if a colour is one of the 4,096 of the Amiga, 4 bits per component.
     * 
     * @param rgb The colour, {@code 0xRRGGBB}.
     * @return {@code true} if it is.
     */
    static boolean isAmiga(int rgb)
    {
        for (int i = 0; i < COMPONENTS; i++)
        {
            if (getComponent(rgb, i) % NIBBLE != 0)
            {
                return false;
            }
        }
        return true;
    }

    /**
     * Write a colour: three hexadecimal digits for a colour of the Amiga, else six.
     * 
     * @param rgb The colour, {@code 0xRRGGBB}.
     * @return The text, as {@link #parse(String)} reads it.
     */
    static String format(int rgb)
    {
        if (!isAmiga(rgb))
        {
            return formatLong(rgb);
        }
        final StringBuilder text = new StringBuilder(AMIGA_DIGITS);
        for (int i = 0; i < COMPONENTS; i++)
        {
            text.append(Character.forDigit(getComponent(rgb, i) / NIBBLE, HEX));
        }
        return text.toString();
    }

    /**
     * Write a colour in six hexadecimal digits.
     * 
     * @param rgb The colour, {@code 0xRRGGBB}.
     * @return The text.
     */
    static String formatLong(int rgb)
    {
        final StringBuilder text = new StringBuilder(DIGITS);
        for (int i = DIGITS - 1; i >= 0; i--)
        {
            text.append(Character.forDigit(rgb >> i * Integer.BYTES & HEX - 1, HEX));
        }
        return text.toString();
    }

    /**
     * Get a component of a colour.
     * 
     * @param rgb The colour, {@code 0xRRGGBB}.
     * @param index The component: red, green, blue.
     * @return The component, from 0 to 255.
     */
    static int getComponent(int rgb, int index)
    {
        return rgb >> (COMPONENTS - 1 - index) * BYTE & COMPONENT;
    }

    /**
     * Mix two values of a component.
     * 
     * @param first The first value.
     * @param second The second value.
     * @param weight The weight of the second, from 0 to 1.
     * @return The value mixed.
     */
    static double mix(double first, double second, double weight)
    {
        return first + (second - first) * weight;
    }

    /**
     * No instance.
     */
    private ThemeColors()
    {
        throw new UnsupportedOperationException();
    }
}
