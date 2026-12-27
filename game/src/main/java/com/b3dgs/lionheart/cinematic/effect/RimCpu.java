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

import com.b3dgs.lionengine.Values;
import com.b3dgs.lionengine.render.FilterParameter;

/**
 * The CPU version of the rim ({@code cinematics/effects/rim.frag}): the lit border of the clouds, found by its colours,
 * the top one of its ramp and those next to it, glows. Crests of light run along it while it breathes, it dims between
 * them, and it lights the pixels beside it. The place of the effect is that of the picture, so that the crests go with
 * it as it scrolls.
 * 
 * <p>
 * Parameters: {@code red}, {@code green}, {@code blue} (the top colour of the border, each from 0 to 1): a pixel is of
 * the border by its red over its blue, as a share of that of this colour, and the pixels beside it go to this colour.
 * </p>
 */
final class RimCpu extends CpuEffect
{
    /** The parameters of the effect. */
    static final List<FilterParameter> EXTRAS = List.of(new FilterParameter("red", 1.0F, 0.0F, 1.0F),
                                                        new FilterParameter("green", 0.5F, 0.0F, 1.0F),
                                                        new FilterParameter("blue", 0.0F, 0.0F, 1.0F));
    /** Index of the blue. */
    private static final int BLUE = 2;
    /** Reach of the light beside the border, pixels. */
    private static final int REACH = 3;
    /** Side of the square of the light beside the border, pixels. */
    private static final int SIDE = 2 * REACH + 1;
    /** Square of the distance where the light beside the border ends, pixels. */
    private static final double END = 11.0;
    /** Least red over blue of the top colour. */
    private static final double LEAST = 0.1;
    /** Share of the red over blue of the top colour from which a pixel is of the border. */
    private static final double FLOOR = 0.4;
    /** Factor of what is over it. */
    private static final double RAMP = 3.0;
    /** Waves of the crests by column. */
    private static final double PHASE_X = 0.055;
    /** Waves of the crests by line: they climb to the right, as the borders do. */
    private static final double PHASE_Y = 0.04;
    /** Waves of the bends of the crests by column. */
    private static final double BEND_X = 0.021;
    /** Waves of the bends of the crests by line. */
    private static final double BEND_Y = 0.05;
    /** Size of the bends of the crests. */
    private static final double BEND = 1.2;
    /** Speed of the crests. */
    private static final double SPEED = 3.0;
    /** Waves of the breath by column. */
    private static final double BREATH_X = 0.012;
    /** Speed of the breath. */
    private static final double BREATH_SPEED = 1.3;
    /** Share of the crests in the light. */
    private static final double CREST = 0.75;
    /** Share of the breath in the light. */
    private static final double BREATH = 0.25;
    /** How much the border dims without light. */
    private static final double DIM = 0.35;
    /** Share of the red the border loses as it dims: it stays warm. */
    private static final double KEEP_RED = 0.6;
    /** How far the border goes to its highest colour. */
    private static final double GAIN = 0.85;
    /** Red of the highest colour. */
    private static final double HIGH_RED = 1.0;
    /** Green of the highest colour. */
    private static final double HIGH_GREEN = 0.88;
    /** Blue of the highest colour. */
    private static final double HIGH_BLUE = 0.56;
    /** Share of a pixel of the border in the light beside it. */
    private static final double HALO = 0.09;
    /** How far a pixel beside the border goes to the top colour. */
    private static final double GLOW = 0.6;
    /** What a pixel of the border gives to those around it, line by line, 0 for itself. */
    private static final double[] KERNEL = kernel();

    /**
     * Compute what a pixel of the border gives to those around it.
     * 
     * @return The shares, line by line.
     */
    private static double[] kernel()
    {
        final double[] shares = new double[SIDE * SIDE];
        for (int i = 0; i < shares.length; i++)
        {
            final int dx = i % SIDE - REACH;
            final int dy = i / SIDE - REACH;
            final int away = dx * dx + dy * dy;
            shares[i] = away == 0 ? 0.0 : Math.max(1.0 - away / END, 0.0);
        }
        return shares;
    }

    /**
     * Light a channel of a pixel beside the border.
     * 
     * @param channel The channel.
     * @param top The channel of the top colour.
     * @param glow How far it goes.
     * @return The channel lit, as it is when it is over that of the top colour.
     */
    private static double glow(double channel, double top, double glow)
    {
        return channel + Math.max(top - channel, 0.0) * glow;
    }

    /**
     * Create the effect.
     */
    RimCpu()
    {
        super(EXTRAS);
    }

    /**
     * Get how much of the border a pixel is.
     * 
     * @param pixel The pixel.
     * @return The share, 1 for the top colours of the ramp, 0 from its dark ones.
     */
    private double border(int pixel)
    {
        final double warm = Shading.red(pixel) - Shading.blue(pixel);
        final double top = Math.max(value(0) - value(BLUE), LEAST);
        return warm > 0.0 ? Shading.clamp((warm / top - FLOOR) * RAMP) : 0.0;
    }

    /**
     * Add what a pixel of the border gives to those around it, in the frame.
     * 
     * @param halo The light of each pixel.
     * @param x The column of the pixel.
     * @param y The row of the pixel.
     * @param rim How much of the border it is.
     */
    private void spread(double[] halo, int x, int y, double rim)
    {
        final int right = Math.min(x + REACH, getWidth() - 1);
        final int bottom = Math.min(y + REACH, getHeight() - 1);
        for (int row = Math.max(y - REACH, 0); row <= bottom; row++)
        {
            for (int column = Math.max(x - REACH, 0); column <= right; column++)
            {
                final double share = KERNEL[(row - y + REACH) * SIDE + column - x + REACH];
                halo[row * getWidth() + column] += rim * share;
            }
        }
    }

    /**
     * Get the light of the border at a place.
     * 
     * @param dx The place from that of the picture, horizontally.
     * @param dy The place from that of the picture, vertically.
     * @return The light, from 0 to 1.
     */
    private double light(double dx, double dy)
    {
        final double phase = dx * PHASE_X - dy * PHASE_Y + Math.sin(dx * BEND_X + dy * BEND_Y) * BEND;
        final double crest = Shading.wave(phase - getClock() * SPEED);
        return CREST * crest * crest * crest + BREATH * Shading.wave(dx * BREATH_X + getClock() * BREATH_SPEED);
    }

    /**
     * Shade a pixel of the border or beside it.
     * 
     * @param pixel The pixel.
     * @param halo The light the border gives it.
     * @param light The light of the border there.
     * @return The pixel shaded.
     */
    private int shade(int pixel, double halo, double light)
    {
        final double rim = border(pixel);
        final double loss = getStrength() * DIM * rim * (1.0 - light);
        final double gain = getStrength() * GAIN * rim * light;
        final double glow = getStrength() * GLOW * Shading.clamp(halo * HALO) * (1.0 - rim) * light;
        final double red = Values.lerp(Shading.red(pixel) * (1.0 - loss * KEEP_RED), HIGH_RED, gain);
        final double green = Values.lerp(Shading.green(pixel) * (1.0 - loss), HIGH_GREEN, gain);
        final double blue = Values.lerp(Shading.blue(pixel) * (1.0 - loss), HIGH_BLUE, gain);
        return Shading.pack(glow(red, value(0), glow), glow(green, value(1), glow), glow(blue, value(BLUE), glow));
    }

    @Override
    void shade()
    {
        final int[] source = getSource();
        final int[] target = getTarget();
        final double[] halo = getSums();
        for (int i = 0; i < halo.length; i++)
        {
            final double rim = border(source[i]);
            if (rim > 0.0)
            {
                spread(halo, i % getWidth(), i / getWidth(), rim);
            }
        }
        for (int i = 0; i < halo.length; i++)
        {
            if (halo[i] > 0.0 || border(source[i]) > 0.0)
            {
                final double dx = i % getWidth() + Shading.HALF - getOriginX();
                final int line = i / getWidth();
                final double dy = line + Shading.HALF - getOriginY();
                target[i] = shade(source[i], halo[i], light(dx, dy));
                halo[i] = 0.0;
            }
        }
    }
}
