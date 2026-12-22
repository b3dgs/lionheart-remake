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
 * oval along the rays, pixels), {@code spread} (half the oval across them). A lit pixel is a warm one, found by its
 * red over its blue: the sky and the clouds around the light are left as they are.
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
                                                                            EffectFilter.FARTHEST));
    /** Index of the reach. */
    private static final int REACH = 2;
    /** Index of the spread. */
    private static final int SPREAD = 3;
    /** Red over blue that makes a pixel a warm light, as a factor. */
    private static final float WARM = 3.0F;
    /** Waves along the rays, over the reach. */
    private static final float ALONG_WAVES = 9.0F;
    /** Speed of the waves along the rays. */
    private static final float ALONG_SPEED = 2.6F;
    /** Waves across the rays that shift those along them. */
    private static final float SHIFT_WAVES = 13.0F;
    /** Speed of the shift. */
    private static final float SHIFT_SPEED = 0.9F;
    /** Size of the shift. */
    private static final float SHIFT = 1.7F;
    /** Waves across the rays, over the spread. */
    private static final float ACROSS_WAVES = 23.0F;
    /** Speed of the waves across the rays. */
    private static final float ACROSS_SPEED = 1.7F;
    /** Slant of the waves across the rays. */
    private static final float ACROSS_SLANT = 5.0F;
    /** Share of the waves along the rays in the light. */
    private static final float ALONG_SHARE = 0.3F;
    /** Share of the waves across the rays in the light. */
    private static final float ACROSS_SHARE = 0.2F;
    /** Light under which a pixel dims. */
    private static final float DIM = 0.35F;
    /** Most light a pixel gains, as a share of its own. */
    private static final float GAIN = 0.9F;
    /** Red added by the light. */
    private static final float TINT_RED = 0.3F;
    /** Green added by the light. */
    private static final float TINT_GREEN = 0.16F;
    /** Blue added by the light. */
    private static final float TINT_BLUE = 0.04F;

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
    private int shade(int pixel, float dx, float dy)
    {
        final float u = (dx * value(0) + dy * value(1)) / value(REACH);
        final float v = (dy * value(0) - dx * value(1)) / value(SPREAD);
        final float fall = 1.0F - (u * u + v * v);
        final float red = Shading.red(pixel);
        final float blue = Shading.blue(pixel);
        final float warm = Shading.clamp((red - blue) * WARM);
        final int shaded;
        if (fall > 0.0F && warm > 0.0F)
        {
            final float green = Shading.green(pixel);
            final float shift = (float) Math.sin(v * SHIFT_WAVES + getClock() * SHIFT_SPEED) * SHIFT;
            final float along = (float) Math.sin(Math.abs(u) * ALONG_WAVES - getClock() * ALONG_SPEED + shift);
            final float across = (float) Math.sin(v * ACROSS_WAVES - getClock() * ACROSS_SPEED + u * ACROSS_SLANT);
            final float shimmer = Shading.HALF + ALONG_SHARE * along + ACROSS_SHARE * across;
            final float gain = getStrength() * fall * warm * (shimmer - DIM) * GAIN;
            final float more = Math.max(gain, 0.0F);
            shaded = Shading.pack(red * (1.0F + gain) + more * TINT_RED,
                                  green * (1.0F + gain) + more * TINT_GREEN,
                                  blue * (1.0F + gain) + more * TINT_BLUE);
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
        final float reach = Math.max(value(REACH), value(SPREAD));
        final int left = getLeft(reach);
        final int right = getRight(reach);
        final int[] source = getSource();
        final int[] target = getTarget();
        for (int y = getTop(reach); y < getBottom(reach); y++)
        {
            final float dy = y + Shading.HALF - getOriginY();
            for (int x = left; x < right; x++)
            {
                final int index = y * getWidth() + x;
                target[index] = shade(source[index], x + Shading.HALF - getOriginX(), dy);
            }
        }
    }
}
