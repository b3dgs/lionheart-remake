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
package com.b3dgs.lionheart.theme;

import com.b3dgs.lionheart.core.Rgb12;

/**
 * The colours of the themes: 12 bits of the Amiga ({@code RGB}, one hexadecimal digit by component) or 24 bits
 * ({@code RRGGBB}), held as {@code 0xRRGGBB}.
 */
public final class ThemeColor
{
    /**
     * Number of colour registers of a palette of the original, the second half at half brightness
     * (docs/reference/formats/stage.md, "{@code .MAC}").
     */
    public static final int REGISTER_COUNT = 64;
    /**
     * Number of colours of a palette of the original, before the half brightness (docs/reference/formats/stage.md,
     * "{@code .MAC}").
     */
    public static final int COLORS = 32;
    /** Opaque alpha. */
    public static final int OPAQUE = 0xFF000000;
    /** Bits per component of the 4,096 colours of the Amiga. */
    public static final int AMIGA_DEPTH = 4;
    /** Bits per component of a colour without limit. */
    public static final int FULL_DEPTH = 8;
    /** Radix of the colours. */
    private static final int HEX = 16;
    /** Digits of a colour of 12 bits. */
    private static final int SHORT = 3;
    /** Digits of a colour of 24 bits. */
    private static final int LONG = 6;
    /** Mask of a digit. */
    private static final int DIGIT = 0xF;
    /** Mask of a component. */
    private static final int BYTE = 0xFF;
    /** Bits of a component. */
    private static final int BITS = 8;
    /** Bits of a digit. */
    private static final int DIGIT_BITS = 4;
    /** Refusal of a value that is not a colour. */
    private static final String NOT_COLOR = "Not a colour: ";
    /** Step of 4 bits, in 8 bits. */
    private static final int STEP = 17;
    /** Bit of the fade that subtracts the red, then green and blue on the next lower bits (copper.md, "Water"). */
    private static final int FADE_SIGN = 14;

    /**
     * Read a colour.
     * 
     * @param value Three hexadecimal digits {@code RGB}, or six {@code RRGGBB}.
     * @return The colour, {@code 0xRRGGBB}.
     * @throws IllegalArgumentException If the value is not a colour.
     */
    public static int parse(String value)
    {
        if (value.length() != SHORT && value.length() != LONG)
        {
            throw new IllegalArgumentException(NOT_COLOR + value);
        }
        int rgb = 0;
        for (int i = 0; i < value.length(); i++)
        {
            final int digit = Character.digit(value.charAt(i), HEX);
            if (digit < 0)
            {
                throw new IllegalArgumentException(NOT_COLOR + value);
            }
            if (value.length() == SHORT)
            {
                rgb = rgb << BITS | Rgb12.widen(digit);
            }
            else
            {
                rgb = rgb << DIGIT_BITS | digit;
            }
        }
        return rgb;
    }

    /**
     * Get the name of a colour of 12 bits, as {@link #parse(String)} reads it.
     * 
     * @param rgb The colour, {@code 0xRRGGBB} of 12 bits.
     * @return Three hexadecimal digits {@code RGB}, in lower case.
     */
    public static String name(int rgb)
    {
        final StringBuilder name = new StringBuilder(SHORT);
        for (int shift = 2 * BITS; shift >= 0; shift -= BITS)
        {
            name.append(Character.forDigit((rgb >> shift & BYTE) >> DIGIT_BITS, HEX));
        }
        return name.toString();
    }

    /**
     * Get the colour at half brightness of the Amiga (Extra Half-Brite): each digit of 4 bits shifted by one bit
     * (docs/reference/formats/stage.md, the 6 planes of world 2).
     * 
     * @param rgb The colour, {@code 0xRRGGBB} of 12 bits.
     * @return The colour at half brightness.
     */
    public static int halfBright(int rgb)
    {
        int half = 0;
        for (int shift = 2 * BITS; shift >= 0; shift -= BITS)
        {
            final int digit = (rgb >> shift & BYTE) >> DIGIT_BITS;
            half = half << BITS | Rgb12.widen(digit >> 1);
        }
        return half;
    }

    /**
     * Get a palette of {@value #REGISTER_COUNT} registers: the {@value #COLORS} colours, then the same at half
     * brightness.
     * 
     * @param colors The colours, at most {@value #COLORS}.
     * @return The registers, {@code 0xRRGGBB}.
     */
    public static int[] registers(int[] colors)
    {
        final int[] registers = new int[REGISTER_COUNT];
        for (int i = 0; i < COLORS && i < colors.length; i++)
        {
            registers[i] = colors[i];
            registers[i + COLORS] = halfBright(colors[i]);
        }
        return registers;
    }

    /**
     * Change a colour by a fade of the water: its three low digits are added to red, green and blue, or subtracted
     * when the bit 14, 13 or 12 is set, each digit kept between 0 and 15 (docs/reference/formats/copper.md, "Water").
     * 
     * @param rgb The colour, {@code 0xRRGGBB} of 12 bits.
     * @param fade The fade, a word.
     * @return The colour changed.
     */
    public static int fade(int rgb, int fade)
    {
        int faded = 0;
        for (int i = 0; i < SHORT; i++)
        {
            final int shift = (SHORT - 1 - i) * BITS;
            final int digit = (rgb >> shift & BYTE) >> DIGIT_BITS;
            final int step = fade >> (SHORT - 1 - i) * DIGIT_BITS & DIGIT;
            final boolean minus = (fade >> FADE_SIGN - i & 1) != 0;
            final int value = Math.clamp(minus ? digit - step : digit + step, 0, DIGIT);
            faded = faded << BITS | Rgb12.widen(value);
        }
        return faded;
    }

    /**
     * Mix two colours, each component rounded.
     * 
     * @param from The first colour, {@code 0xRRGGBB}.
     * @param to The second colour, {@code 0xRRGGBB}.
     * @param weight The part of the second one, from 0 to 1.
     * @return The colour.
     */
    public static int mix(int from, int to, double weight)
    {
        int mixed = 0;
        for (int shift = 2 * BITS; shift >= 0; shift -= BITS)
        {
            final int first = from >> shift & BYTE;
            final int second = to >> shift & BYTE;
            mixed = mixed << BITS | (int) Math.round(first + (second - first) * weight);
        }
        return mixed;
    }

    /**
     * Mix the colours of a table with those of another one, each component rounded.
     * 
     * @param colors The first colours, {@code 0xRRGGBB}, changed.
     * @param others The second colours, {@code 0xRRGGBB}.
     * @param from The first one changed.
     * @param to The one after the last changed.
     * @param weight The part of the second ones, from 0 to 1.
     */
    public static void mix(int[] colors, int[] others, int from, int to, double weight)
    {
        for (int i = from; i < to; i++)
        {
            if (colors[i] != others[i])
            {
                colors[i] = mix(colors[i], others[i], weight);
            }
        }
    }

    /**
     * Get the nearest colour of a depth.
     * 
     * @param rgb The colour, {@code 0xRRGGBB}.
     * @param depth The bits per component, {@value #AMIGA_DEPTH} or {@value #FULL_DEPTH}.
     * @return The colour, each component a multiple of 17 with {@value #AMIGA_DEPTH} bits, else the colour itself.
     */
    public static int round(int rgb, int depth)
    {
        if (depth != AMIGA_DEPTH)
        {
            return rgb;
        }
        int rounded = 0;
        for (int shift = 2 * BITS; shift >= 0; shift -= BITS)
        {
            final int digit = ((rgb >> shift & BYTE) + STEP / 2) / STEP;
            rounded = rounded << BITS | Rgb12.widen(digit);
        }
        return rounded;
    }

    /**
     * No instance.
     */
    private ThemeColor()
    {
        throw new UnsupportedOperationException();
    }
}
