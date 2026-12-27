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
package com.b3dgs.lionheart.cinematic.effect;

/**
 * The arithmetic of a fragment shader on the CPU: what the CPU version of an effect shares with its shader. A shader
 * computes in single precision; here only the numbers of the places are rounded to it ({@link #hash(double, double)}),
 * the rest gives the same pixels with more digits.
 */
final class Shading
{
    /** Highest value of a channel. */
    static final double BYTE = 255.0;
    /** Middle of a pixel, and of a rounding. */
    static final double HALF = 0.5;
    /** Factor of the smooth step. */
    private static final double SMOOTH = 3.0;
    /** Opaque alpha. */
    private static final int OPAQUE = 0xFF000000;
    /** Shift of the red channel. */
    private static final int RED = 16;
    /** Shift of the green channel. */
    private static final int GREEN = 8;
    /** Mask of a channel. */
    private static final int CHANNEL = 0xFF;
    /** Scale of the hash, in single precision. */
    private static final double HASH_SCALE = 0.1031F;
    /** Shift of the hash, in single precision. */
    private static final double HASH_SHIFT = 33.33F;
    /** Count of the numbers of the lines: whole numbers whose products single precision holds. */
    private static final double NUMBERS = 289.0;
    /** Factor of the order of the numbers of the lines. */
    private static final double ORDER = 34.0;
    /** Factor of a row in the threshold of the dither of 2 x 2. */
    private static final double DITHER_ROW = 0.75;
    /** Share of the threshold of 2 x 2 of the pairs of pixels in the dither of 4 x 4. */
    private static final double DITHER_COARSE = 0.25;

    /**
     * Get the fractional part of a value, as {@code fract}.
     * 
     * @param value The value.
     * @return The value minus its floor, from 0 to 1.
     */
    static double fract(double value)
    {
        return value - Math.floor(value);
    }

    /**
     * Keep a value between 0 and 1, as {@code clamp(value, 0.0, 1.0)}.
     * 
     * @param value The value.
     * @return The value, from 0 to 1.
     */
    static double clamp(double value)
    {
        return Math.clamp(value, 0.0, 1.0);
    }

    /**
     * Blend two values, as {@code mix}.
     * 
     * @param first The value at 0.
     * @param second The value at 1.
     * @param share The share of the second, from 0 to 1.
     * @return The blend.
     */
    static double mix(double first, double second, double share)
    {
        return first + (second - first) * share;
    }

    /**
     * Get the height of a wave, as {@code 0.5 + 0.5 * sin(phase)}.
     * 
     * @param phase The phase, radians.
     * @return The height, from 0 to 1.
     */
    static double wave(double phase)
    {
        return HALF + HALF * Math.sin(phase);
    }

    /**
     * Get what is left of a light that ends smoothly between two places, as {@code fade} of the shaders.
     * 
     * @param away How far the place is.
     * @param from Where the light starts to fall.
     * @param to Where it is dark, 1 further than {@code from} at least.
     * @return The share of the light, from 1 to 0.
     */
    static double fade(double away, double from, double to)
    {
        final double left = clamp((to - away) / Math.max(to - from, 1.0));
        return left * left * (SMOOTH - 2.0 * left);
    }

    /**
     * Round a value to single precision, as the renderer stores the result of each operation of a shader.
     * 
     * @param value The value.
     * @return The nearest value of single precision.
     */
    private static double single(double value)
    {
        return (float) value;
    }

    /**
     * Get the number of a place, the same in the shaders ({@code hash}): from 0 to 1, without a sine. Each operation
     * is rounded to single precision, as a shader computes it, so that the same place gives the same number on every
     * renderer: the last product is large, and its fraction would differ with more digits.
     * 
     * @param x The horizontal place, a whole number.
     * @param y The vertical place, a whole number.
     * @return The number, from 0 to 1.
     */
    static double hash(double x, double y)
    {
        final double first = fract(single(single(x) * HASH_SCALE));
        final double second = fract(single(single(y) * HASH_SCALE));
        final double over = single(first + HASH_SHIFT);
        final double sum = single(single(single(first * single(second + HASH_SHIFT)) + single(second * over))
                                  + single(first * over));
        final double all = single(single(single(first + sum) + second) + sum);
        return fract(single(all * single(first + sum)));
    }

    /**
     * Get the rest of the division of a whole number by the count of the numbers of the lines, as {@code wrap}.
     * 
     * @param value The whole number.
     * @return The rest, 0 or more.
     */
    private static double wrap(double value)
    {
        return value - Math.floor((value + HALF) / NUMBERS) * NUMBERS;
    }

    /**
     * Get another place for each number of the lines, as {@code permute}.
     * 
     * @param value The number, whole.
     * @return Its place, whole.
     */
    private static double permute(double value)
    {
        return wrap((value * ORDER + 1.0) * value);
    }

    /**
     * Get a number that is the same to the last digit on every renderer, as {@code number} of the shaders: each step
     * is a whole number that single precision holds. {@link #hash(double, double)} differs by some thousandths, which
     * would put a line of one pixel on the row beside.
     * 
     * @param line The place of the number, a whole number from 0 to 288.
     * @param count The turn, a whole number.
     * @return The number, from 0 to 1.
     */
    static double number(double line, double count)
    {
        return permute(wrap(permute(line) + wrap(count))) / NUMBERS;
    }

    /**
     * Get the threshold of a place in the ordered dither of 2 x 2, as {@code bayer2} of the shaders.
     * 
     * @param x The column.
     * @param y The row.
     * @return The threshold, from 0 to 1.
     */
    private static double bayer(double x, double y)
    {
        final double column = Math.floor(x);
        final double row = Math.floor(y);
        return fract(column / 2.0 + row * row * DITHER_ROW);
    }

    /**
     * Get the threshold of a pixel in the ordered dither of 4 x 4: a light of a few levels is rounded up where it is
     * over the threshold, so that it shades by the number of its pixels, as the pictures of the original do.
     * 
     * @param x The column of the pixel.
     * @param y The row of the pixel.
     * @return The threshold, from 0 to 1.
     */
    static double dither(int x, int y)
    {
        return bayer(x * HALF, y * HALF) * DITHER_COARSE + bayer(x, y);
    }

    /**
     * Get the red of a pixel.
     * 
     * @param pixel The pixel, 0xAARRGGBB.
     * @return The red, from 0 to 1.
     */
    static double red(int pixel)
    {
        return (pixel >> RED & CHANNEL) / BYTE;
    }

    /**
     * Get the green of a pixel.
     * 
     * @param pixel The pixel, 0xAARRGGBB.
     * @return The green, from 0 to 1.
     */
    static double green(int pixel)
    {
        return (pixel >> GREEN & CHANNEL) / BYTE;
    }

    /**
     * Get the blue of a pixel.
     * 
     * @param pixel The pixel, 0xAARRGGBB.
     * @return The blue, from 0 to 1.
     */
    static double blue(int pixel)
    {
        return (pixel & CHANNEL) / BYTE;
    }

    /**
     * Make an opaque pixel, each channel kept between 0 and 1 and rounded, as the renderer stores a fragment.
     * 
     * @param red The red.
     * @param green The green.
     * @param blue The blue.
     * @return The pixel, 0xAARRGGBB.
     */
    static int pack(double red, double green, double blue)
    {
        return OPAQUE | toByte(red) << RED | toByte(green) << GREEN | toByte(blue);
    }

    /**
     * Round a channel.
     * 
     * @param value The channel, any value.
     * @return The channel, from 0 to 255.
     */
    private static int toByte(double value)
    {
        return (int) (clamp(value) * BYTE + HALF);
    }

    /**
     * No instance.
     */
    private Shading()
    {
        throw new UnsupportedOperationException();
    }
}
