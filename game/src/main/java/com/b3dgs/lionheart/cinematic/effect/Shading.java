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
 * The arithmetic of a fragment shader on the CPU: what the CPU version of an effect shares with its shader, in single
 * precision as the shader computes it.
 */
final class Shading
{
    /** Highest value of a channel. */
    static final float BYTE = 255.0F;
    /** Middle of a pixel, and of a rounding. */
    static final float HALF = 0.5F;
    /** Opaque alpha. */
    private static final int OPAQUE = 0xFF000000;
    /** Shift of the red channel. */
    private static final int RED = 16;
    /** Shift of the green channel. */
    private static final int GREEN = 8;
    /** Mask of a channel. */
    private static final int CHANNEL = 0xFF;
    /** Scale of the hash. */
    private static final float HASH_SCALE = 0.1031F;
    /** Shift of the hash. */
    private static final float HASH_SHIFT = 33.33F;
    /** Factor of a row in the threshold of the dither of 2 x 2. */
    private static final float DITHER_ROW = 0.75F;
    /** Share of the threshold of 2 x 2 of the pairs of pixels in the dither of 4 x 4. */
    private static final float DITHER_COARSE = 0.25F;

    /**
     * Get the fractional part of a value, as {@code fract}.
     * 
     * @param value The value.
     * @return The value minus its floor, from 0 to 1.
     */
    static float fract(float value)
    {
        return value - (float) Math.floor(value);
    }

    /**
     * Keep a value between 0 and 1, as {@code clamp(value, 0.0, 1.0)}.
     * 
     * @param value The value.
     * @return The value, from 0 to 1.
     */
    static float clamp(float value)
    {
        return Math.clamp(value, 0.0F, 1.0F);
    }

    /**
     * Blend two values, as {@code mix}.
     * 
     * @param first The value at 0.
     * @param second The value at 1.
     * @param share The share of the second, from 0 to 1.
     * @return The blend.
     */
    static float mix(float first, float second, float share)
    {
        return first + (second - first) * share;
    }

    /**
     * Get the number of a place, the same in the shaders ({@code hash}): from 0 to 1, without a sine, so that single
     * precision gives the same number on every renderer.
     * 
     * @param x The horizontal place, a whole number.
     * @param y The vertical place, a whole number.
     * @return The number, from 0 to 1.
     */
    static float hash(float x, float y)
    {
        final float first = fract(x * HASH_SCALE);
        final float second = fract(y * HASH_SCALE);
        final float sum = first * (second + HASH_SHIFT) + second * (first + HASH_SHIFT) + first * (first + HASH_SHIFT);
        return fract((first + sum + second + sum) * (first + sum));
    }

    /**
     * Get the threshold of a place in the ordered dither of 2 x 2, as {@code bayer2} of the shaders.
     * 
     * @param x The column.
     * @param y The row.
     * @return The threshold, from 0 to 1.
     */
    private static float dither(float x, float y)
    {
        final float column = (float) Math.floor(x);
        final float row = (float) Math.floor(y);
        return fract(column / 2.0F + row * row * DITHER_ROW);
    }

    /**
     * Get the threshold of a pixel in the ordered dither of 4 x 4: a light of a few levels is rounded up where it is
     * over the threshold, so that it shades by the number of its pixels, as the pictures of the original do.
     * 
     * @param x The column of the pixel.
     * @param y The row of the pixel.
     * @return The threshold, from 0 to 1.
     */
    static float dither(int x, int y)
    {
        return dither(x * HALF, y * HALF) * DITHER_COARSE + dither((float) x, (float) y);
    }

    /**
     * Get the red of a pixel.
     * 
     * @param pixel The pixel, 0xAARRGGBB.
     * @return The red, from 0 to 1.
     */
    static float red(int pixel)
    {
        return (pixel >> RED & CHANNEL) / BYTE;
    }

    /**
     * Get the green of a pixel.
     * 
     * @param pixel The pixel, 0xAARRGGBB.
     * @return The green, from 0 to 1.
     */
    static float green(int pixel)
    {
        return (pixel >> GREEN & CHANNEL) / BYTE;
    }

    /**
     * Get the blue of a pixel.
     * 
     * @param pixel The pixel, 0xAARRGGBB.
     * @return The blue, from 0 to 1.
     */
    static float blue(int pixel)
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
    static int pack(float red, float green, float blue)
    {
        return OPAQUE | toByte(red) << RED | toByte(green) << GREEN | toByte(blue);
    }

    /**
     * Round a channel.
     * 
     * @param value The channel, any value.
     * @return The channel, from 0 to 255.
     */
    private static int toByte(float value)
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
