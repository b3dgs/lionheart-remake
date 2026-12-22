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
 * The CPU version of the candle ({@code cinematics/effects/candle.frag}): the flame above the place of the wick
 * dances, each of its lines pushed aside by a wave that climbs it, and grows and shrinks with its flicker; the warm
 * pixels of the whole frame, lit by it, follow the flicker; a glow of a few dithered levels is added around it.
 * 
 * <p>
 * Parameters: {@code size} (the height of the flame, pixels: the frame is changed around the wick in that unit),
 * {@code flicker} (the light of the flame at the time, from 0 to 1, 0.5 at rest).
 * </p>
 */
final class CandleCpu extends CpuEffect
{
    /** The parameters of the effect. */
    static final List<FilterParameter> EXTRAS = List.of(new FilterParameter("size",
                                                                            1.0F,
                                                                            Shading.HALF,
                                                                            EffectFilter.FARTHEST),
                                                        new FilterParameter("flicker", Shading.HALF, 0.0F, 1.0F));
    /** Lowest part of the flame moved, under the wick, in heights of the flame. */
    private static final float BELOW = -0.1F;
    /** Highest part of the flame moved, in heights of the flame. */
    private static final float ABOVE = 1.7F;
    /** Half the width of the flame moved, in heights of the flame. */
    private static final float ASIDE = 0.9F;
    /** Waves of the sway over the height of the flame. */
    private static final float SWAY_WAVES = 4.5F;
    /** Speed of the sway. */
    private static final float SWAY_SPEED = 11.0F;
    /** Size of the sway at the tip, in heights of the flame. */
    private static final float SWAY = 0.2F;
    /** Height the flame gains or loses with its flicker. */
    private static final float STRETCH = 0.2F;
    /** Red over blue that makes a pixel a warm one, as a factor. */
    private static final float WARM = 3.0F;
    /** Light every pixel gains or loses with the flicker. */
    private static final float PULSE = 0.05F;
    /** Light a warm pixel gains or loses with the flicker, besides. */
    private static final float PULSE_WARM = 0.2F;
    /** Radius of the glow, in heights of the flame. */
    private static final float GLOW_RADIUS = 6.0F;
    /** Radius the glow gains or loses with the flicker. */
    private static final float GLOW_BREATH = 0.12F;
    /** Glow at rest. */
    private static final float GLOW = 0.5F;
    /** Glow gained or lost with the flicker. */
    private static final float GLOW_PULSE = 0.15F;
    /** Levels of the dithered glow. */
    private static final float GLOW_LEVELS = 12.0F;
    /** Green of the glow. */
    private static final float GLOW_GREEN = 0.6F;
    /** Blue of the glow. */
    private static final float GLOW_BLUE = 0.2F;
    /** Mask of the colour of a pixel: a black pixel out of the glow stays as it is, whatever the flicker. */
    private static final int COLOR = 0xFFFFFF;

    /**
     * Create the effect.
     */
    CandleCpu()
    {
        super(EXTRAS);
    }

    /**
     * Get the pixel shown at a place: the one of the frame, or inside the flame the one that the sway and the
     * flicker bring there.
     * 
     * @param x The column.
     * @param y The row.
     * @param pulse The flicker, from -1 to 1.
     * @return The pixel.
     */
    private int sample(int x, int y, float pulse)
    {
        final float size = value(0);
        final float localX = (x + Shading.HALF - getOriginX()) / size;
        final float h = (getOriginY() - y - Shading.HALF) / size;
        int column = x;
        int row = y;
        if (h > BELOW && h < ABOVE && Math.abs(localX) < ASIDE)
        {
            final float lift = Math.max(h, 0.0F);
            final float sx = localX - (float) Math.sin(lift * SWAY_WAVES - getClock() * SWAY_SPEED) * SWAY * lift;
            final float sy = lift / (1.0F + STRETCH * pulse) + Math.min(h, 0.0F);
            column = Math.clamp((long) Math.floor(getOriginX() + sx * size), 0, getWidth() - 1);
            row = Math.clamp((long) Math.floor(getOriginY() - sy * size), 0, getHeight() - 1);
        }
        return getSource()[row * getWidth() + column];
    }

    /**
     * Get the glow at a place.
     * 
     * @param x The column.
     * @param y The row.
     * @param pulse The flicker, from -1 to 1.
     * @return The glow, from 0 to 1, of a few levels; 0 out of its reach.
     */
    private float glow(int x, int y, float pulse)
    {
        final float size = value(0);
        final float dx = x + Shading.HALF - getOriginX();
        final float dy = y + Shading.HALF - getOriginY() + Shading.HALF * size;
        final float reach = size * GLOW_RADIUS * (1.0F + GLOW_BREATH * pulse);
        float level = 0.0F;
        if (Math.abs(dx) < reach && Math.abs(dy) < reach)
        {
            final float near = Math.max(0.0F, 1.0F - (float) Math.sqrt(dx * dx + dy * dy) / reach);
            final float glow = getStrength() * (GLOW + GLOW_PULSE * pulse) * near * near * near;
            level = (float) Math.floor(glow * GLOW_LEVELS + Shading.dither(x, y)) / GLOW_LEVELS;
        }
        return level;
    }

    /**
     * Light a pixel: by the flicker, more if it is warm, then by the glow.
     * 
     * @param pixel The pixel.
     * @param glow The glow at its place.
     * @param pulse The flicker, from -1 to 1.
     * @return The pixel lit.
     */
    private int light(int pixel, float glow, float pulse)
    {
        final float red = Shading.red(pixel);
        final float green = Shading.green(pixel);
        final float blue = Shading.blue(pixel);
        final float warm = Shading.clamp((red - blue) * WARM);
        final float light = 1.0F + getStrength() * pulse * (PULSE + PULSE_WARM * warm);
        return Shading.pack(red * light + glow, green * light + glow * GLOW_GREEN, blue * light + glow * GLOW_BLUE);
    }

    @Override
    void shade()
    {
        final float pulse = value(1) * 2.0F - 1.0F;
        final int[] target = getTarget();
        for (int y = 0; y < getHeight(); y++)
        {
            for (int x = 0; x < getWidth(); x++)
            {
                final int pixel = sample(x, y, pulse);
                final float glow = glow(x, y, pulse);
                final boolean dark = glow <= 0.0F && (pixel & COLOR) == 0;
                target[y * getWidth() + x] = dark ? pixel : light(pixel, glow, pulse);
            }
        }
    }
}
