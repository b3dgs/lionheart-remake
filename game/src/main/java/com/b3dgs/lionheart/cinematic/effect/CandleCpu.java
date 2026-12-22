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
                                                                            0.5F,
                                                                            EffectFilter.FARTHEST),
                                                        new FilterParameter("flicker", 0.5F, 0.0F, 1.0F));
    /** Lowest part of the flame moved, under the wick, in heights of the flame. */
    private static final double BELOW = -0.1;
    /** Highest part of the flame moved, in heights of the flame. */
    private static final double ABOVE = 1.7;
    /** Half the width of the flame moved, in heights of the flame. */
    private static final double ASIDE = 0.9;
    /** Waves of the sway over the height of the flame. */
    private static final double SWAY_WAVES = 4.5;
    /** Speed of the sway. */
    private static final double SWAY_SPEED = 11.0;
    /** Size of the sway at the tip, in heights of the flame. */
    private static final double SWAY = 0.2;
    /** Height the flame gains or loses with its flicker. */
    private static final double STRETCH = 0.2;
    /** Red over blue that makes a pixel a warm one, as a factor. */
    private static final double WARM = 3.0;
    /** Light every pixel gains or loses with the flicker. */
    private static final double PULSE = 0.05;
    /** Light a warm pixel gains or loses with the flicker, besides. */
    private static final double PULSE_WARM = 0.2;
    /** Radius of the glow, in heights of the flame. */
    private static final double GLOW_RADIUS = 6.0;
    /** Radius the glow gains or loses with the flicker. */
    private static final double GLOW_BREATH = 0.12;
    /** Glow at rest. */
    private static final double GLOW = 0.5;
    /** Glow gained or lost with the flicker. */
    private static final double GLOW_PULSE = 0.15;
    /** Levels of the dithered glow. */
    private static final double GLOW_LEVELS = 12.0;
    /** Green of the glow. */
    private static final double GLOW_GREEN = 0.6;
    /** Blue of the glow. */
    private static final double GLOW_BLUE = 0.2;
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
    private int sample(int x, int y, double pulse)
    {
        final double size = value(0);
        final double localX = (x + Shading.HALF - getOriginX()) / size;
        final double h = (getOriginY() - y - Shading.HALF) / size;
        int column = x;
        int row = y;
        if (h > BELOW && h < ABOVE && Math.abs(localX) < ASIDE)
        {
            final double lift = Math.max(h, 0.0);
            final double sx = localX - Math.sin(lift * SWAY_WAVES - getClock() * SWAY_SPEED) * SWAY * lift;
            final double sy = lift / (1.0 + STRETCH * pulse) + Math.min(h, 0.0);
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
    private double glow(int x, int y, double pulse)
    {
        final double size = value(0);
        final double dx = x + Shading.HALF - getOriginX();
        final double dy = y + Shading.HALF - getOriginY() + Shading.HALF * size;
        final double reach = size * GLOW_RADIUS * (1.0 + GLOW_BREATH * pulse);
        double level = 0.0;
        if (Math.abs(dx) < reach && Math.abs(dy) < reach)
        {
            final double near = Math.max(0.0, 1.0 - Math.sqrt(dx * dx + dy * dy) / reach);
            final double glow = getStrength() * (GLOW + GLOW_PULSE * pulse) * near * near * near;
            level = Math.floor(glow * GLOW_LEVELS + Shading.dither(x, y)) / GLOW_LEVELS;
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
    private int light(int pixel, double glow, double pulse)
    {
        final double red = Shading.red(pixel);
        final double green = Shading.green(pixel);
        final double blue = Shading.blue(pixel);
        final double warm = Shading.clamp((red - blue) * WARM);
        final double light = 1.0 + getStrength() * pulse * (PULSE + PULSE_WARM * warm);
        return Shading.pack(red * light + glow, green * light + glow * GLOW_GREEN, blue * light + glow * GLOW_BLUE);
    }

    @Override
    void shade()
    {
        final double pulse = value(1) * 2.0 - 1.0;
        final int[] target = getTarget();
        for (int y = 0; y < getHeight(); y++)
        {
            for (int x = 0; x < getWidth(); x++)
            {
                final int pixel = sample(x, y, pulse);
                final double glow = glow(x, y, pulse);
                final boolean dark = glow <= 0.0 && (pixel & COLOR) == 0;
                target[y * getWidth() + x] = dark ? pixel : light(pixel, glow, pulse);
            }
        }
    }
}
