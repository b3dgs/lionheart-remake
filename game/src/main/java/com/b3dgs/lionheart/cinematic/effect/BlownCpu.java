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
 * The CPU version of the dust blown from the ground ({@code cinematics/effects/blown.frag}): a gust raises small
 * clouds, motes of dust and crumbs of earth from the ground under it and carries them to the left, fast then slower.
 * The clouds spread and thin out, drawn by an ordered dither as the shades of the pictures of the original; the dust
 * goes up, the earth falls back.
 * 
 * <p>
 * Parameters: {@code age} (the time since the gust started, seconds), {@code lasts} (the time until the last grain is
 * gone, seconds), {@code amount} (the share of the grains raised, from 0 to 1, which go farther as they are more),
 * {@code width} (half the width of the ground they leave, pixels). The place of the effect is the middle of the far
 * edge of that ground.
 * </p>
 * 
 * <p>
 * The shader tests every grain for a pixel. Here each grain is tested over the pixels around it only, as the shader
 * tests them.
 * </p>
 */
final class BlownCpu extends CpuEffect
{
    /** The parameters of the effect. */
    static final List<FilterParameter> EXTRAS = List.of(new FilterParameter("age",
                                                                            0.0F,
                                                                            0.0F,
                                                                            EffectFilter.FARTHEST),
                                                        new FilterParameter("lasts",
                                                                            1.0F,
                                                                            0.1F,
                                                                            EffectFilter.FARTHEST),
                                                        new FilterParameter("amount", 1.0F, 0.0F, 1.0F),
                                                        new FilterParameter("width",
                                                                            1.0F,
                                                                            1.0F,
                                                                            EffectFilter.FARTHEST));
    /** Index of the half width of the ground. */
    private static final int WIDTH = 3;
    /** Clouds. */
    private static final int CLOUDS = 14;
    /** Number of the first cloud among the grains. */
    private static final int CLOUD = 200;
    /** Motes and crumbs. */
    private static final int MOTES = 110;
    /** Place of the number of a grain for its place aside. */
    private static final double ASIDE = 1.0;
    /** Place of the number of a grain for its way. */
    private static final double WAY = 2.0;
    /** Place of the number of a grain for its delay. */
    private static final double DELAY = 3.0;
    /** Place of the number of a grain for its life. */
    private static final double LIFE = 4.0;
    /** Place of the number of a grain for its place in depth. */
    private static final double DEPTH = 5.0;
    /** Place of the number of a grain for its height. */
    private static final double HEIGHT = 6.0;
    /** Place of the number of a grain for its kind. */
    private static final double KIND = 7.0;
    /** Share of the time over which the grains leave the ground. */
    private static final double RAISED = 0.3;
    /** Shortest life of a grain, in shares of the time. */
    private static final double SHORTEST = 0.35;
    /** Life the longest living grain has more, in shares of the time. */
    private static final double LONGER = 0.25;
    /** Farthest way of a grain, pixels. */
    private static final double FARTHEST = 110.0;
    /** Share of the farthest way that every grain makes. */
    private static final double NEAREST = 0.3;
    /** Share of the way kept by the lightest gust. */
    private static final double LIGHTEST = 0.4;
    /** Depth of the ground on the screen, pixels. */
    private static final double GROUND = 18.0;
    /** Highest rise of a cloud, pixels. */
    private static final double CLOUD_LIFT = 26.0;
    /** Smallest radius of a cloud, pixels. */
    private static final double CLOUD_SIZE = 5.0;
    /** Radius a cloud gains, pixels. */
    private static final double CLOUD_GROWTH = 15.0;
    /** How flat a cloud is. */
    private static final double FLAT = 1.8;
    /** Factor of the fade in of a cloud. */
    private static final double CLOUD_IN = 6.0;
    /** Most of its colour a pixel of a cloud takes. */
    private static final double CLOUD_COVER = 0.6;
    /** Highest rise of a mote, pixels. */
    private static final double LIFT = 48.0;
    /** Share of the highest rise of the lowest mote. */
    private static final double LOWEST = 0.25;
    /** Share of the crumbs of earth. */
    private static final double EARTH = 0.3;
    /** Factor of the arc of a crumb. */
    private static final double ARC = 2.4;
    /** Factor of the fade in of a mote. */
    private static final double FADE_IN = 8.0;
    /** Factor of the fade out of a mote. */
    private static final double FADE_OUT = 2.5;
    /** Most of its colour a pixel of a mote takes. */
    private static final double COVER = 0.85;
    /** Colour of a cloud. */
    private static final double[] CLOUD_COLOR = {0.6, 0.47, 0.34};
    /** Colour of the dust. */
    private static final double[] DUST_COLOR = {0.76, 0.62, 0.45};
    /** Colour of the earth. */
    private static final double[] EARTH_COLOR = {0.4, 0.28, 0.18};

    /** The part of its life the grain shaded has lived. */
    private double time;
    /** The way the grain shaded made, from 0 to 1. */
    private double made;
    /** The horizontal place of the grain shaded in the frame. */
    private double grainX;
    /** The vertical place of the grain shaded in the frame, on the ground. */
    private double grainY;

    /**
     * Create the effect.
     */
    BlownCpu()
    {
        super(EXTRAS);
    }

    /**
     * Place a grain at the time.
     * 
     * @param grain The grain.
     * @return {@code true} if it is in the air.
     */
    private boolean place(int grain)
    {
        final double life = (SHORTEST + LONGER * Shading.hash(grain, LIFE)) * value(1);
        time = (value(0) - Shading.hash(grain, DELAY) * RAISED * value(1)) / life;
        made = time * (2.0 - time);
        final double most = FARTHEST * (LIGHTEST + (1.0 - LIGHTEST) * value(2));
        grainX = getOriginX() + (Shading.hash(grain, ASIDE) - Shading.HALF) * 2.0 * value(WIDTH)
                 - (NEAREST + (1.0 - NEAREST) * Shading.hash(grain, WAY)) * most * made;
        grainY = getOriginY() + GROUND * Shading.hash(grain, DEPTH);
        return time > 0.0 && time < 1.0;
    }

    /**
     * Give a pixel a part of a colour.
     * 
     * @param index The pixel.
     * @param color The colour.
     * @param part The part, from 0 to 1.
     */
    private void cover(int index, double[] color, double part)
    {
        final int pixel = getTarget()[index];
        getTarget()[index] = Shading.pack(Values.lerp(Shading.red(pixel), color[0], part),
                                          Values.lerp(Shading.green(pixel), color[1], part),
                                          Values.lerp(Shading.blue(pixel), color[2], part));
    }

    /**
     * Draw the grain placed as a cloud.
     * 
     * @param grain The grain.
     */
    private void drawCloud(int grain)
    {
        final double centreY = grainY - CLOUD_LIFT * made * Shading.hash(grain, HEIGHT);
        final double size = CLOUD_SIZE + CLOUD_GROWTH * made;
        final double shown = Math.min(time * CLOUD_IN, 1.0) * (1.0 - time * time);
        final int left = Math.clamp((long) Math.floor(grainX - size), 0, getWidth());
        final int right = Math.clamp((long) Math.ceil(grainX + size), 0, getWidth());
        final int top = Math.clamp((long) Math.floor(centreY - size / FLAT), 0, getHeight());
        final int bottom = Math.clamp((long) Math.ceil(centreY + size / FLAT), 0, getHeight());
        for (int y = top; y < bottom; y++)
        {
            final double dy = (y + Shading.HALF - centreY) * FLAT;
            for (int x = left; x < right; x++)
            {
                final double away = Math.hypot(x + Shading.HALF - grainX, dy) / size;
                if (Shading.clamp(1.0 - away) * shown > Shading.dither(x, y))
                {
                    cover(y * getWidth() + x, CLOUD_COLOR, getStrength() * CLOUD_COVER);
                }
            }
        }
    }

    /**
     * Draw the grain placed as a mote of dust or a crumb of earth.
     * 
     * @param grain The grain.
     */
    private void drawMote(int grain)
    {
        final boolean earth = Shading.hash(grain, KIND) < EARTH;
        final double lift = LIFT * (LOWEST + (1.0 - LOWEST) * Shading.hash(grain, HEIGHT));
        final double centreY = grainY - lift * (earth ? ARC * time * (1.0 - time) : made);
        final double size = earth ? 1.0 : Shading.HALF;
        final double shown = Math.min(time * FADE_IN, 1.0) * Math.min((1.0 - time) * FADE_OUT, 1.0);
        final int left = Math.clamp((long) Math.floor(grainX) - 1, 0, getWidth());
        final int right = Math.clamp((long) Math.floor(grainX) + 2, 0, getWidth());
        final int top = Math.clamp((long) Math.floor(centreY) - 1, 0, getHeight());
        final int bottom = Math.clamp((long) Math.floor(centreY) + 2, 0, getHeight());
        for (int y = top; y < bottom; y++)
        {
            final double dy = Math.abs(y + Shading.HALF - centreY);
            for (int x = left; x < right; x++)
            {
                if (Math.max(Math.abs(x + Shading.HALF - grainX), dy) <= size)
                {
                    cover(y * getWidth() + x, earth ? EARTH_COLOR : DUST_COLOR, shown * getStrength() * COVER);
                }
            }
        }
    }

    @Override
    void shade()
    {
        for (int i = 0; i < CLOUDS && i + Shading.HALF < value(2) * CLOUDS; i++)
        {
            if (place(CLOUD + i))
            {
                drawCloud(CLOUD + i);
            }
        }
        for (int i = 0; i < MOTES && i + Shading.HALF < value(2) * MOTES; i++)
        {
            if (place(i))
            {
                drawMote(i);
            }
        }
    }
}
