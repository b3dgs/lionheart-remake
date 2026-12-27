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
 * The CPU version of the wind ({@code cinematics/effects/wind.frag}): thin streaks of air leave the place of the
 * effect in a fan around a direction, each at its own speed and on its own curve, stretching as it goes, bright at its
 * head and fading along its tail, then start again.
 * 
 * <p>
 * Parameters: {@code dirX}, {@code dirY} (the direction of the wind, of length 1, y downwards), {@code fan} (half the
 * angle of the fan, radians), {@code reach} (how far a streak goes, pixels).
 * </p>
 * 
 * <p>
 * The shader tests every streak for a pixel. Here each streak is tested over the pixels around it only, as the shader
 * tests them.
 * </p>
 */
final class WindCpu extends CpuEffect
{
    /** The parameters of the effect. */
    static final List<FilterParameter> EXTRAS = List.of(new FilterParameter("dirX", 1.0F, -1.0F, 1.0F),
                                                        new FilterParameter("dirY", 0.0F, -1.0F, 1.0F),
                                                        new FilterParameter("fan", 0.0F, 0.0F, (float) Math.PI),
                                                        new FilterParameter("reach",
                                                                            1.0F,
                                                                            1.0F,
                                                                            EffectFilter.FARTHEST));
    /** Index of the reach. */
    private static final int REACH = 3;
    /** Streaks. */
    private static final int STREAKS = 24;
    /** Place of the first number of a streak. */
    private static final double FIRST = 1.0;
    /** Place of the second number of a streak. */
    private static final double SECOND = 2.0;
    /** Place of the third number of a streak. */
    private static final double THIRD = 3.0;
    /** Slowest streak, runs per second. */
    private static final double SPEED = 1.4;
    /** Runs per second the fastest streak gains. */
    private static final double FASTER = 1.8;
    /** Start of a run, in reaches. */
    private static final double START = 0.22;
    /** Way of a run, in reaches. */
    private static final double RUN = 0.78;
    /** Shortest streak, in reaches. */
    private static final double LENGTH = 0.16;
    /** Length the longest streak gains, in reaches. */
    private static final double LONGER = 0.3;
    /** Share of its length a streak has at its start. */
    private static final double STRETCH = 0.4;
    /** Width of the start of the streaks, in reaches. */
    private static final double WIDTH = 0.55;
    /** Most a streak leaves its line at the end of its way, in reaches, to either side. */
    private static final double CURL = 0.45;
    /** Half the thickness of a streak, pixels: no gap along a slanted one. */
    private static final double THICK = 0.7;
    /** Most of the colour of the air a pixel takes. */
    private static final double AIR = 0.8;
    /** Red of the air. */
    private static final double RED = 0.86;
    /** Green of the air. */
    private static final double GREEN = 0.9;
    /** Blue of the air. */
    private static final double BLUE = 0.96;

    /** The horizontal direction of the streak shaded. */
    private double dirX;
    /** The vertical direction of the streak shaded. */
    private double dirY;
    /** The head of the streak shaded, pixels from the place of the effect. */
    private double head;
    /** The length of the streak shaded, pixels. */
    private double span;
    /** The streak shaded aside of the place of the effect, pixels. */
    private double aside;
    /** The curve of the streak shaded: how far aside it goes at the end of its way, in reaches. */
    private double bend;
    /** How far the streaks go, pixels. */
    private double range;
    /** The light of the streak shaded. */
    private double light;

    /**
     * Create the effect.
     */
    WindCpu()
    {
        super(EXTRAS);
    }

    /**
     * Get the light the streak shaded gives a pixel, as the shader does.
     * 
     * @param dx The pixel from the place of the effect, horizontally.
     * @param dy The pixel from the place of the effect, vertically.
     * @return The light, 0 away from the streak.
     */
    private double streak(double dx, double dy)
    {
        final double way = dx * dirX + dy * dirY;
        final double along = (head - way) / span;
        final double side = dy * dirX - dx * dirY - aside - bend * way * way / range;
        double given = 0.0;
        if (along >= 0.0 && along <= 1.0 && Math.abs(side) <= THICK)
        {
            given = (1.0 - along) * light;
        }
        return given;
    }

    /**
     * Get how far aside of the place of the effect the streak shaded is at a point of its way.
     * 
     * @param way The way from the place of the effect, pixels.
     * @return The distance aside, pixels.
     */
    private double aside(double way)
    {
        return aside + bend * way * way / range;
    }

    /**
     * Add the streak shaded to the pixels around it: those of the box that holds its curve from its tail to its head.
     * 
     * @param sums The light of each pixel.
     */
    private void add(double[] sums)
    {
        final double tail = head - span;
        final double near = Math.min(aside(tail), aside(head));
        final double far = Math.max(aside(tail), aside(head));
        final double x1 = Math.min(tail * dirX, head * dirX) + Math.min(-near * dirY, -far * dirY);
        final double x2 = Math.max(tail * dirX, head * dirX) + Math.max(-near * dirY, -far * dirY);
        final double y1 = Math.min(tail * dirY, head * dirY) + Math.min(near * dirX, far * dirX);
        final double y2 = Math.max(tail * dirY, head * dirY) + Math.max(near * dirX, far * dirX);
        final int left = Math.clamp((long) Math.floor(getOriginX() + x1) - 2, 0, getWidth());
        final int right = Math.clamp((long) Math.ceil(getOriginX() + x2) + 2, 0, getWidth());
        final int top = Math.clamp((long) Math.floor(getOriginY() + y1) - 2, 0, getHeight());
        final int bottom = Math.clamp((long) Math.ceil(getOriginY() + y2) + 2, 0, getHeight());
        for (int y = top; y < bottom; y++)
        {
            final double dy = y + Shading.HALF - getOriginY();
            for (int x = left; x < right; x++)
            {
                sums[y * getWidth() + x] += streak(x + Shading.HALF - getOriginX(), dy);
            }
        }
    }

    /**
     * Place a streak at the time.
     * 
     * @param index The streak, from 0.
     */
    private void place(int index)
    {
        final double first = Shading.hash(index, FIRST);
        final double second = Shading.hash(index, SECOND);
        final double third = Shading.hash(index, THIRD);
        final double angle = (first - Shading.HALF) * 2.0 * value(2);
        final double cos = Math.cos(angle);
        final double sin = Math.sin(angle);
        dirX = value(0) * cos - value(1) * sin;
        dirY = value(0) * sin + value(1) * cos;
        final double run = Shading.fract(getClock() * (SPEED + FASTER * second) + third);
        head = (START + RUN * run) * value(REACH);
        span = (LENGTH + LONGER * second) * value(REACH) * (STRETCH + run);
        range = value(REACH);
        aside = (third - Shading.HALF) * WIDTH * range;
        bend = (first - Shading.HALF) * CURL;
        light = Math.sin(Math.PI * run);
    }

    @Override
    void shade()
    {
        final double[] sums = getSums();
        for (int i = 0; i < STREAKS; i++)
        {
            place(i);
            add(sums);
        }
        final int[] target = getTarget();
        for (int i = 0; i < sums.length; i++)
        {
            if (sums[i] > 0.0)
            {
                final double air = Math.min(sums[i], 1.0) * getStrength() * AIR;
                target[i] = Shading.pack(Values.lerp(Shading.red(target[i]), RED, air),
                                         Values.lerp(Shading.green(target[i]), GREEN, air),
                                         Values.lerp(Shading.blue(target[i]), BLUE, air));
                sums[i] = 0.0;
            }
        }
    }
}
