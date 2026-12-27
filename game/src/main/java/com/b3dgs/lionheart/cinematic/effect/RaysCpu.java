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
 * The CPU version of the rays ({@code cinematics/effects/rays.frag}): around the place of the light, inside an oval
 * lying along the rays, shafts of light brighten in turn, and a light runs along them. The pixels the picture already
 * lights go to the colour of the light, never over it, and dim between two shafts, so the light moves on its own
 * lines; the shafts of a pale light also show, fainter, on what they cross.
 * 
 * <p>
 * Parameters: {@code dirX}, {@code dirY} (the direction of the rays, of length 1, y downwards), {@code reach} (half the
 * oval along the rays, pixels), {@code spread} (half the oval across them), {@code tone} (0 for a warm light, whose
 * lit pixels are found by their red over their blue; 1 for a pale one, the grey rays that cross the clouds, found by
 * their green and by a red equal to it and not over their blue, which the purple sky has not). A warm light leaves the
 * other pixels as they are; a pale one leaves the black and the warm ones.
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
    /** Red over blue under which a pixel is no warm light. */
    private static final double WARM_FLOOR = 0.1;
    /** Factor of the red over the blue of a warm light. */
    private static final double WARM = 2.5;
    /** Green under which a pixel is no pale light. */
    private static final double PALE_FLOOR = 0.15;
    /** Factor of the green of a pale light. */
    private static final double PALE = 2.5;
    /** Factor of the red away from the green, or over the blue, that makes a pixel no pale light: the sky is purple. */
    private static final double GREY = 8.0;
    /** Factor of what is left of the light towards the edge of the oval, full from its middle. */
    private static final double EDGE = 2.0;
    /** Waves of the shafts across the rays, over the spread. */
    private static final double BEAM_WAVES = 9.0;
    /** Speed of the shafts across the rays. */
    private static final double BEAM_SPEED = 1.5;
    /** Waves across the rays that move the shafts. */
    private static final double SWAY_WAVES = 4.0;
    /** Speed of the waves that move the shafts. */
    private static final double SWAY_SPEED = 0.7;
    /** Size of the waves that move the shafts. */
    private static final double SWAY = 1.4;
    /** Waves along the rays, over the reach. */
    private static final double FLOW_WAVES = 6.0;
    /** Speed of the waves along the rays. */
    private static final double FLOW_SPEED = 3.8;
    /** Waves across the rays that shift those along them. */
    private static final double SHIFT_WAVES = 13.0;
    /** Speed of the shift. */
    private static final double SHIFT_SPEED = 0.9;
    /** Size of the shift. */
    private static final double SHIFT = 1.7;
    /** Share of a shaft that is lit all along. */
    private static final double STILL = 0.4;
    /** Share of a shaft that runs along it. */
    private static final double FLOW = 0.6;
    /** Light under which a pixel dims. */
    private static final double DIM = 0.2;
    /** Factor of the highest channel of a pixel a pale shaft shows on. */
    private static final double SEEN = 4.0;
    /** What is taken from it: nothing shows on the black. */
    private static final double SEEN_FLOOR = 0.4;
    /** How far a pixel a pale shaft crosses goes to its colour. */
    private static final double VEIL = 0.22;
    /** Share of the red a warm pixel loses as it dims: it stays warm. */
    private static final double KEEP_RED = 0.6;
    /** Channels of the colour of a warm light. */
    private static final double[] WARM_LIGHT = {1.0, 0.84, 0.46};
    /** Channels of the colour of a pale light. */
    private static final double[] PALE_LIGHT = {0.78, 0.8, 1.0};

    /**
     * Create the effect.
     */
    RaysCpu()
    {
        super(EXTRAS);
    }

    /**
     * Move a channel of a pixel to that of the light.
     * 
     * @param channel The channel of the pixel.
     * @param index The index of the channel, from the red.
     * @param gain How far it goes.
     * @return The channel lit.
     */
    private double light(double channel, int index, double gain)
    {
        return Values.lerp(channel, Values.lerp(WARM_LIGHT[index], PALE_LIGHT[index], value(TONE)), gain);
    }

    /**
     * Shade a pixel.
     * 
     * @param pixel The pixel.
     * @param u The place along the rays, 1 at the reach.
     * @param v The place across the rays, 1 at the spread.
     * @param fall The strength of the light there.
     * @return The pixel shaded.
     */
    private int shade(int pixel, double u, double v, double fall)
    {
        final double red = Shading.red(pixel);
        final double green = Shading.green(pixel);
        final double blue = Shading.blue(pixel);
        final double tone = value(TONE);
        final double warm = Shading.clamp((red - blue - WARM_FLOOR) * WARM);
        final double pale = Shading.clamp((green - PALE_FLOOR) * PALE)
                            * Shading.clamp(1.0 - Math.abs(red - green) * GREY)
                            * Shading.clamp(1.0 - (red - blue) * GREY);
        final double lit = Values.lerp(warm, pale, tone);
        final double bright = Math.max(red, Math.max(green, blue));
        final double seen = Shading.clamp(bright * SEEN - SEEN_FLOOR) * (1.0 - warm) * tone;
        final int shaded;
        if (lit > 0.0 || seen > 0.0)
        {
            final double sway = Math.sin(v * SWAY_WAVES + getClock() * SWAY_SPEED) * SWAY;
            final double shift = Math.sin(v * SHIFT_WAVES + getClock() * SHIFT_SPEED) * SHIFT;
            final double beam = Shading.wave(v * BEAM_WAVES - getClock() * BEAM_SPEED + sway);
            final double flow = Shading.wave(Math.abs(u) * FLOW_WAVES - getClock() * FLOW_SPEED + shift);
            final double shimmer = beam * (STILL + FLOW * flow);
            final double gain = fall * (lit * Math.max(shimmer - DIM, 0.0) + seen * beam * shimmer * VEIL);
            final double loss = fall * lit * Math.max(DIM - shimmer, 0.0);
            shaded = Shading.pack(light(red, 0, gain) * (1.0 - loss * Values.lerp(KEEP_RED, 1.0, tone)),
                                  light(green, 1, gain) * (1.0 - loss),
                                  light(blue, 2, gain) * (1.0 - loss));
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
        final int[] target = getTarget();
        for (int y = getTop(reach); y < getBottom(reach); y++)
        {
            final double dy = y + Shading.HALF - getOriginY();
            for (int x = left; x < right; x++)
            {
                final double dx = x + Shading.HALF - getOriginX();
                final double u = (dx * value(0) + dy * value(1)) / value(REACH);
                final double v = (dy * value(0) - dx * value(1)) / value(SPREAD);
                final double fall = 1.0 - (u * u + v * v);
                if (fall > 0.0)
                {
                    final int index = y * getWidth() + x;
                    target[index] = shade(target[index], u, v, Shading.clamp(fall * EDGE) * getStrength());
                }
            }
        }
    }
}
