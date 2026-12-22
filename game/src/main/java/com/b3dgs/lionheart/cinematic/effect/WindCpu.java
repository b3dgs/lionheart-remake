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
                                                        new FilterParameter("fan", 0.0F, 0.0F, WindCpu.HALF_TURN),
                                                        new FilterParameter("reach",
                                                                            1.0F,
                                                                            1.0F,
                                                                            EffectFilter.FARTHEST));
    /** Half a turn, radians. */
    private static final float HALF_TURN = 3.14159F;
    /** Index of the reach. */
    private static final int REACH = 3;
    /** Streaks. */
    private static final int STREAKS = 24;
    /** Place of the first number of a streak. */
    private static final float FIRST = 1.0F;
    /** Place of the second number of a streak. */
    private static final float SECOND = 2.0F;
    /** Place of the third number of a streak. */
    private static final float THIRD = 3.0F;
    /** Slowest streak, runs per second. */
    private static final float SPEED = 1.4F;
    /** Runs per second the fastest streak gains. */
    private static final float FASTER = 1.8F;
    /** Start of a run, in reaches. */
    private static final float START = 0.22F;
    /** Way of a run, in reaches. */
    private static final float RUN = 0.78F;
    /** Shortest streak, in reaches. */
    private static final float LENGTH = 0.16F;
    /** Length the longest streak gains, in reaches. */
    private static final float LONGER = 0.3F;
    /** Share of its length a streak has at its start. */
    private static final float STRETCH = 0.4F;
    /** Width of the start of the streaks, in reaches. */
    private static final float WIDTH = 0.55F;
    /** Most a streak leaves its line at the end of its way, in reaches, to either side. */
    private static final float CURL = 0.45F;
    /** Half the thickness of a streak, pixels: no gap along a slanted one. */
    private static final float THICK = 0.7F;
    /** Most of the colour of the air a pixel takes. */
    private static final float AIR = 0.8F;
    /** Red of the air. */
    private static final float RED = 0.86F;
    /** Green of the air. */
    private static final float GREEN = 0.9F;
    /** Blue of the air. */
    private static final float BLUE = 0.96F;

    /** The horizontal direction of the streak shaded. */
    private float dirX;
    /** The vertical direction of the streak shaded. */
    private float dirY;
    /** The head of the streak shaded, pixels from the place of the effect. */
    private float head;
    /** The length of the streak shaded, pixels. */
    private float length;
    /** The streak shaded aside of the place of the effect, pixels. */
    private float aside;
    /** The curve of the streak shaded: how far aside it goes at the end of its way, in reaches. */
    private float curl;
    /** How far the streaks go, pixels. */
    private float reach;
    /** The light of the streak shaded. */
    private float light;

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
    private float streak(float dx, float dy)
    {
        final float way = dx * dirX + dy * dirY;
        final float along = (head - way) / length;
        final float side = dy * dirX - dx * dirY - aside - curl * way * way / reach;
        float given = 0.0F;
        if (along >= 0.0F && along <= 1.0F && Math.abs(side) <= THICK)
        {
            given = (1.0F - along) * light;
        }
        return given;
    }

    /**
     * Get how far aside of the place of the effect the streak shaded is at a point of its way.
     * 
     * @param way The way from the place of the effect, pixels.
     * @return The distance aside, pixels.
     */
    private float aside(float way)
    {
        return aside + curl * way * way / reach;
    }

    /**
     * Add the streak shaded to the pixels around it: those of the box that holds its curve from its tail to its head.
     * 
     * @param sums The light of each pixel.
     */
    private void add(float[] sums)
    {
        final float tail = head - length;
        final float near = Math.min(aside(tail), aside(head));
        final float far = Math.max(aside(tail), aside(head));
        final float x1 = Math.min(tail * dirX, head * dirX) + Math.min(-near * dirY, -far * dirY);
        final float x2 = Math.max(tail * dirX, head * dirX) + Math.max(-near * dirY, -far * dirY);
        final float y1 = Math.min(tail * dirY, head * dirY) + Math.min(near * dirX, far * dirX);
        final float y2 = Math.max(tail * dirY, head * dirY) + Math.max(near * dirX, far * dirX);
        final int left = Math.clamp((long) Math.floor(getOriginX() + x1) - 2, 0, getWidth());
        final int right = Math.clamp((long) Math.ceil(getOriginX() + x2) + 2, 0, getWidth());
        final int top = Math.clamp((long) Math.floor(getOriginY() + y1) - 2, 0, getHeight());
        final int bottom = Math.clamp((long) Math.ceil(getOriginY() + y2) + 2, 0, getHeight());
        for (int y = top; y < bottom; y++)
        {
            final float dy = y + Shading.HALF - getOriginY();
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
        final float first = Shading.hash(index, FIRST);
        final float second = Shading.hash(index, SECOND);
        final float third = Shading.hash(index, THIRD);
        final float angle = (first - Shading.HALF) * 2.0F * value(2);
        final float cos = (float) Math.cos(angle);
        final float sin = (float) Math.sin(angle);
        dirX = value(0) * cos - value(1) * sin;
        dirY = value(0) * sin + value(1) * cos;
        final float run = Shading.fract(getClock() * (SPEED + FASTER * second) + third);
        head = (START + RUN * run) * value(REACH);
        length = (LENGTH + LONGER * second) * value(REACH) * (STRETCH + run);
        reach = value(REACH);
        aside = (third - Shading.HALF) * WIDTH * reach;
        curl = (first - Shading.HALF) * CURL;
        light = (float) Math.sin(HALF_TURN * run);
    }

    @Override
    void shade()
    {
        final float[] sums = getSums();
        for (int i = 0; i < STREAKS; i++)
        {
            place(i);
            add(sums);
        }
        final int[] target = getTarget();
        for (int i = 0; i < sums.length; i++)
        {
            if (sums[i] > 0.0F)
            {
                final float air = Math.min(sums[i], 1.0F) * getStrength() * AIR;
                target[i] = Shading.pack(Shading.mix(Shading.red(target[i]), RED, air),
                                         Shading.mix(Shading.green(target[i]), GREEN, air),
                                         Shading.mix(Shading.blue(target[i]), BLUE, air));
                sums[i] = 0.0F;
            }
        }
    }
}
