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

import java.util.List;

import com.b3dgs.lionengine.render.FilterParameter;

/**
 * The CPU version of the rays ({@code cinematics/effects/rays.frag}): around the place of the light, inside an oval
 * lying along the rays, the lit pixels of the frame grow brighter and dimmer by waves that travel along the rays, each
 * ray on its own time. Only the pixels the picture already lights are changed, so the light moves on its own lines.
 * 
 * <p>
 * Parameters: {@code dirX}, {@code dirY} (the direction of the rays, of length 1, y downwards), {@code reach} (half the
 * oval along the rays, pixels), {@code spread} (half the oval across them), {@code tone} (0 for a warm light, whose
 * lit pixels are found by their red over their blue; 1 for a pale one, the grey rays that cross the clouds, found by
 * their brightness and by a red equal to their green, which the purple sky has not). The rest is left as it is.
 * </p>
 */
final class RaysCpu extends CpuEffect
{
    /** The parameters of the effect. */
    static final List<FilterParameter> EXTRAS = List.of(new FilterParameter("dirX", 1.0F, -1.0F, 1.0F),
                                                        new FilterParameter("dirY", 0.0F, -1.0F, 1.0F),
                                                        new FilterParameter("reach",
                                                                            1.0F,
                                                                            1.0F,
                                                                            EffectFilter.FARTHEST),
                                                        new FilterParameter("spread",
                                                                            1.0F,
                                                                            1.0F,
                                                                            EffectFilter.FARTHEST),
                                                        new FilterParameter("tone", 0.0F, 0.0F, 1.0F));
    /** Index of the reach. */
    private static final int REACH = 2;
    /** Index of the spread. */
    private static final int SPREAD = 3;
    /** Index of the tone. */
    private static final int TONE = 4;
    /** Green under which a pixel is no pale light. */
    private static final double PALE_FLOOR = 0.3;
    /** Factor of the green of a pale light. */
    private static final double PALE = 3.0;
    /** Factor of the red away from the green that makes a pixel no pale light: the sky is purple, the rays grey. */
    private static final double GREY = 8.0;
    /** Red added by a pale light. */
    private static final double PALE_RED = 0.14;
    /** Green added by a pale light. */
    private static final double PALE_GREEN = 0.14;
    /** Blue added by a pale light. */
    private static final double PALE_BLUE = 0.18;
    /** Red over blue that makes a pixel a warm light, as a factor. */
    private static final double WARM = 3.0;
    /** Waves along the rays, over the reach. */
    private static final double ALONG_WAVES = 9.0;
    /** Speed of the waves along the rays. */
    private static final double ALONG_SPEED = 2.6;
    /** Waves across the rays that shift those along them. */
    private static final double SHIFT_WAVES = 13.0;
    /** Speed of the shift. */
    private static final double SHIFT_SPEED = 0.9;
    /** Size of the shift. */
    private static final double SHIFT = 1.7;
    /** Waves across the rays, over the spread. */
    private static final double ACROSS_WAVES = 23.0;
    /** Speed of the waves across the rays. */
    private static final double ACROSS_SPEED = 1.7;
    /** Slant of the waves across the rays. */
    private static final double ACROSS_SLANT = 5.0;
    /** Share of the waves along the rays in the light. */
    private static final double ALONG_SHARE = 0.3;
    /** Share of the waves across the rays in the light. */
    private static final double ACROSS_SHARE = 0.2;
    /** Light under which a pixel dims. */
    private static final double DIM = 0.35;
    /** Most light a pixel gains, as a share of its own. */
    private static final double GAIN = 0.9;
    /** Red added by the light. */
    private static final double TINT_RED = 0.3;
    /** Green added by the light. */
    private static final double TINT_GREEN = 0.16;
    /** Blue added by the light. */
    private static final double TINT_BLUE = 0.04;

    /**
     * Create the effect.
     */
    RaysCpu()
    {
        super(EXTRAS);
    }

    /**
     * Shade a pixel.
     * 
     * @param pixel The pixel.
     * @param dx The pixel from the place of the light, horizontally.
     * @param dy The pixel from the place of the light, vertically.
     * @return The pixel shaded.
     */
    private int shade(int pixel, double dx, double dy)
    {
        final double u = (dx * value(0) + dy * value(1)) / value(REACH);
        final double v = (dy * value(0) - dx * value(1)) / value(SPREAD);
        final double fall = 1.0 - (u * u + v * v);
        final double red = Shading.red(pixel);
        final double green = Shading.green(pixel);
        final double blue = Shading.blue(pixel);
        final double tone = value(TONE);
        final double warm = Shading.clamp((red - blue) * WARM);
        final double grey = Shading.clamp(1.0 - Math.abs(red - green) * GREY);
        final double pale = Shading.clamp((green - PALE_FLOOR) * PALE) * grey;
        final double lit = Shading.mix(warm, pale, tone);
        final int shaded;
        if (fall > 0.0 && lit > 0.0)
        {
            final double shift = Math.sin(v * SHIFT_WAVES + getClock() * SHIFT_SPEED) * SHIFT;
            final double along = Math.sin(Math.abs(u) * ALONG_WAVES - getClock() * ALONG_SPEED + shift);
            final double across = Math.sin(v * ACROSS_WAVES - getClock() * ACROSS_SPEED + u * ACROSS_SLANT);
            final double shimmer = Shading.HALF + ALONG_SHARE * along + ACROSS_SHARE * across;
            final double gain = getStrength() * fall * lit * (shimmer - DIM) * GAIN;
            final double more = Math.max(gain, 0.0);
            shaded = Shading.pack(red * (1.0 + gain) + more * Shading.mix(TINT_RED, PALE_RED, tone),
                                  green * (1.0 + gain) + more * Shading.mix(TINT_GREEN, PALE_GREEN, tone),
                                  blue * (1.0 + gain) + more * Shading.mix(TINT_BLUE, PALE_BLUE, tone));
        }
        else
        {
            shaded = pixel;
        }
        return shaded;
    }

    @Override
    void shade()
    {
        final double reach = Math.max(value(REACH), value(SPREAD));
        final int left = getLeft(reach);
        final int right = getRight(reach);
        final int[] source = getSource();
        final int[] target = getTarget();
        for (int y = getTop(reach); y < getBottom(reach); y++)
        {
            final double dy = y + Shading.HALF - getOriginY();
            for (int x = left; x < right; x++)
            {
                final int index = y * getWidth() + x;
                target[index] = shade(source[index], x + Shading.HALF - getOriginX(), dy);
            }
        }
    }
}
