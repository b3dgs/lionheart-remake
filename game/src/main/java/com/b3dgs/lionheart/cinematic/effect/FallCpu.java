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
 * The CPU version of the fall ({@code cinematics/effects/fall.frag}): the dust of a door shut for long, shaken off
 * as it opens. Motes of one or two pixels leave the lintel over the door and the seam between its halves, each after
 * its own delay, fall faster and faster while they sway, and fade.
 * 
 * <p>
 * Parameters: {@code age} (the time since the door moved, seconds), {@code width} (half the width of the lintel,
 * pixels), {@code height} (the height of the seam under the lintel, pixels). The place of the effect is the middle of
 * the lintel.
 * </p>
 * 
 * <p>
 * The shader tests every mote for a pixel. Here each mote is tested over the pixels around it only, as the shader
 * tests them.
 * </p>
 */
final class FallCpu extends CpuEffect
{
    /** The parameters of the effect. */
    static final List<FilterParameter> EXTRAS = List.of(new FilterParameter("age",
                                                                            0.0F,
                                                                            0.0F,
                                                                            EffectFilter.FARTHEST),
                                                        new FilterParameter("width",
                                                                            1.0F,
                                                                            1.0F,
                                                                            EffectFilter.FARTHEST),
                                                        new FilterParameter("height",
                                                                            1.0F,
                                                                            1.0F,
                                                                            EffectFilter.FARTHEST));
    /** Motes. */
    private static final int MOTES = 72;
    /** Place of the first number of a mote. */
    private static final double FIRST = 1.0;
    /** Place of the second number of a mote. */
    private static final double SECOND = 2.0;
    /** Place of the third number of a mote. */
    private static final double THIRD = 3.0;
    /** Place of the fourth number of a mote. */
    private static final double FOURTH = 4.0;
    /** Longest delay of a mote, seconds. */
    private static final double DELAY = 0.6;
    /** Share of the motes that leave the lintel, the others leaving the seam. */
    private static final double LINTEL = 0.6;
    /** Width of the seam, pixels. */
    private static final double SEAM = 6.0;
    /** Share of the height of the seam that motes leave. */
    private static final double SEAM_HEIGHT = 0.8;
    /** Speed of the sway, radians per second. */
    private static final double SWAY_SPEED = 3.0;
    /** A turn, radians. */
    private static final double TURN = 6.2832;
    /** Size the sway gains, pixels per second. */
    private static final double SWAY = 3.0;
    /** Slowest fall at the start, pixels per second. */
    private static final double SPEED = 8.0;
    /** Speed the fastest mote has more at the start, pixels per second. */
    private static final double FASTER = 26.0;
    /** Half the gain of speed of the fall, pixels per second per second. */
    private static final double GAIN = 30.0;
    /** Shortest life of a mote, seconds. */
    private static final double LIFE = 1.0;
    /** Life the longest living mote has more, seconds. */
    private static final double LONGER = 0.9;
    /** Factor of the fade in of a mote. */
    private static final double FADE_IN = 8.0;
    /** Second number over which a mote is of two pixels. */
    private static final double LARGE = 0.7;
    /** Red of the dust. */
    private static final double RED = 0.3;
    /** Green of the dust. */
    private static final double GREEN = 0.27;
    /** Blue of the dust. */
    private static final double BLUE = 0.2;

    /** The horizontal place of the mote shaded, from the place of the effect. */
    private double moteX;
    /** The vertical place of the mote shaded, from the place of the effect. */
    private double moteY;
    /** Half the size of the mote shaded, pixels. */
    private double size;
    /** The light of the mote shaded, 0 when it is not shown. */
    private double light;

    /**
     * Create the effect.
     */
    FallCpu()
    {
        super(EXTRAS);
    }

    /**
     * Place a mote at the time.
     * 
     * @param index The mote, from 0.
     */
    private void place(int index)
    {
        final double first = Shading.hash(index, FIRST);
        final double second = Shading.hash(index, SECOND);
        final double fourth = Shading.hash(index, FOURTH);
        final double time = value(0) - Shading.hash(index, THIRD) * DELAY;
        final double lintel = fourth <= LINTEL ? 1.0 : 0.0;
        light = 0.0;
        if (time > 0.0)
        {
            final double spread = Values.lerp(SEAM, 2.0 * value(1), lintel);
            final double sway = Math.sin(time * SWAY_SPEED + first * TURN);
            moteX = (first - Shading.HALF) * spread + sway * SWAY * time;
            moteY = (1.0 - lintel) * second * value(2) * SEAM_HEIGHT + time * (SPEED + FASTER * second)
                    + GAIN * time * time;
            size = Shading.HALF + (second >= LARGE ? Shading.HALF : 0.0);
            light = Math.min(time * FADE_IN, 1.0) * Shading.clamp(1.0 - time / (LIFE + LONGER * fourth));
        }
    }

    /**
     * Add the mote shaded to the pixels it covers.
     * 
     * @param sums The light of each pixel.
     */
    private void add(double[] sums)
    {
        final int left = Math.clamp((long) Math.floor(getOriginX() + moteX) - 2, 0, getWidth());
        final int right = Math.clamp((long) Math.floor(getOriginX() + moteX) + 2 + 1, 0, getWidth());
        final int top = Math.clamp((long) Math.floor(getOriginY() + moteY) - 2, 0, getHeight());
        final int bottom = Math.clamp((long) Math.floor(getOriginY() + moteY) + 2 + 1, 0, getHeight());
        for (int y = top; y < bottom; y++)
        {
            final double dy = y + Shading.HALF - getOriginY() - moteY;
            for (int x = left; x < right; x++)
            {
                final double dx = x + Shading.HALF - getOriginX() - moteX;
                if (Math.max(Math.abs(dx), Math.abs(dy)) <= size)
                {
                    sums[y * getWidth() + x] += light;
                }
            }
        }
    }

    @Override
    void shade()
    {
        final double[] sums = getSums();
        for (int i = 0; i < MOTES; i++)
        {
            place(i);
            if (light > 0.0)
            {
                add(sums);
            }
        }
        final int[] target = getTarget();
        for (int i = 0; i < sums.length; i++)
        {
            if (sums[i] > 0.0)
            {
                final double dust = Math.min(sums[i], 1.0) * getStrength();
                target[i] = Shading.pack(Shading.red(target[i]) + dust * RED,
                                         Shading.green(target[i]) + dust * GREEN,
                                         Shading.blue(target[i]) + dust * BLUE);
                sums[i] = 0.0;
            }
        }
    }
}
