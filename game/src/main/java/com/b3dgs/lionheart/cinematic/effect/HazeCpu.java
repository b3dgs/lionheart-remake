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
 * The CPU version of the haze ({@code cinematics/effects/haze.frag}): a low fog lies on the floor of a hall seen from
 * a point, in two sheets, one on the floor and one a little above it. Each pixel under the line of the vanishing
 * point is a place of the floor, farther as it is nearer to that line; the fog is thick or thin by that place, so its
 * clouds come to the view and pass under it as the view travels, as the floor does. The clouds drift aside with the
 * time, lit by a light. The fog has one density for a block of 4 x 2 pixels, shown by the number of the pixels around
 * that are lit (an ordered dither of 4 x 4), as the shades of the pictures of the original; it fills the dark, and
 * fades over what the frame already lights.
 * 
 * <p>
 * Parameters: {@code travel} (the way of the view, in distances of the screen), {@code ground} (how far under the
 * vanishing point the floor is at the distance of the screen, pixels), {@code screen} (the distance of the screen,
 * pixels), {@code lightX}, {@code lightY} (the light from the vanishing point, pixels), {@code lightReach} (where its
 * light ends, pixels), {@code side}, {@code wall} (from the middle of the hall, pixels at the distance of the screen:
 * the pillars, past which the fog falls into the dark, and the walls, where there is none).
 * </p>
 */
final class HazeCpu extends CpuEffect
{
    /** The parameters of the effect. */
    static final List<FilterParameter> EXTRAS = List.of(new FilterParameter("travel",
                                                                            0.0F,
                                                                            0.0F,
                                                                            EffectFilter.FARTHEST),
                                                        new FilterParameter("ground",
                                                                            1.0F,
                                                                            1.0F,
                                                                            EffectFilter.FARTHEST),
                                                        new FilterParameter("screen",
                                                                            1.0F,
                                                                            1.0F,
                                                                            EffectFilter.FARTHEST),
                                                        new FilterParameter("lightX",
                                                                            0.0F,
                                                                            EffectFilter.OPPOSITE,
                                                                            EffectFilter.FARTHEST),
                                                        new FilterParameter("lightY",
                                                                            0.0F,
                                                                            EffectFilter.OPPOSITE,
                                                                            EffectFilter.FARTHEST),
                                                        new FilterParameter("lightReach",
                                                                            1.0F,
                                                                            1.0F,
                                                                            EffectFilter.FARTHEST),
                                                        new FilterParameter("side",
                                                                            EffectFilter.FARTHEST,
                                                                            0.0F,
                                                                            EffectFilter.FARTHEST),
                                                        new FilterParameter("wall",
                                                                            EffectFilter.FARTHEST,
                                                                            0.0F,
                                                                            EffectFilter.FARTHEST));
    /** Index of the horizontal place of the light. */
    private static final int LIGHT_X = 3;
    /** Index of the vertical place of the light. */
    private static final int LIGHT_Y = 4;
    /** Index of the reach of the light. */
    private static final int LIGHT_REACH = 5;
    /** Index of the pillars at the sides. */
    private static final int SIDE = 6;
    /** Index of the walls. */
    private static final int WALL = 7;
    /** Width of a block, pixels. */
    private static final int BLOCK_WIDTH = 4;
    /** Height of a block, pixels: the clouds lie flat, so they change faster from a line to the next. */
    private static final int BLOCK_HEIGHT = 2;
    /** Sheets of fog. */
    private static final int SHEETS = 2;
    /** Height of a sheet over the one under it, as a share of the height of the view over the floor. */
    private static final double LIFT = 0.3;
    /** Size of a cloud, in distances of the screen. */
    private static final double CLOUD = 0.45;
    /** Shift of the clouds of a sheet, horizontally. */
    private static final double SHIFT_X = 19.7;
    /** Shift of the clouds of a sheet, in depth. */
    private static final double SHIFT_Z = 7.9;
    /** Speed of the drift, clouds per second. */
    private static final double DRIFT = 0.09;
    /** Speed of the sway, radians per second. */
    private static final double SWAY_SPEED = 0.23;
    /** Size of the sway, clouds. */
    private static final double SWAY = 0.25;
    /** Factor of the smooth step between two corners of a cell. */
    private static final double SMOOTH = 3.0;
    /** Density of a cloud under which the air is clear. */
    private static final double CLEAR = 0.42;
    /** Lines under the vanishing point where the fog, too far, is not seen. */
    private static final double HIDDEN = 5.0;
    /** Lines over which the fog comes into sight. */
    private static final double RISE = 26.0;
    /** Light of the thickest fog. */
    private static final double THICK = 0.2;
    /** Light of the fog away from the light. */
    private static final double DARK = 0.5;
    /** Factor of the light of a pixel that hides the fog: what is lit stands before the fog, which fills the dark. */
    private static final double HIDE = 2.5;
    /** Levels of the dithered fog. */
    private static final double LEVELS = 48.0;
    /** Red of the fog. */
    private static final double RED = 0.7;
    /** Green of the fog. */
    private static final double GREEN = 0.6;
    /** Blue of the fog. */
    private static final double BLUE = 0.44;

    /**
     * Create the effect.
     */
    HazeCpu()
    {
        super(EXTRAS);
    }

    /**
     * Get the density of the clouds at a place: the numbers of the four corners of its cell, blended smoothly.
     * 
     * @param x The horizontal place, clouds.
     * @param y The place in depth, clouds.
     * @return The density, from 0 to 1.
     */
    private static double cloud(double x, double y)
    {
        final double cellX = Math.floor(x);
        final double cellY = Math.floor(y);
        final double inX = x - cellX;
        final double inY = y - cellY;
        final double shareX = inX * inX * (SMOOTH - 2.0 * inX);
        final double shareY = inY * inY * (SMOOTH - 2.0 * inY);
        final double low = Values.lerp(Shading.hash(cellX, cellY), Shading.hash(cellX + 1.0, cellY), shareX);
        final double high = Values.lerp(Shading.hash(cellX, cellY + 1.0),
                                       Shading.hash(cellX + 1.0, cellY + 1.0),
                                       shareX);
        return Values.lerp(low, high, shareY);
    }

    /**
     * Get the fog of the sheets at a place of the frame under the vanishing point.
     * 
     * @param dx The place from the vanishing point, horizontally.
     * @param dy The place under the vanishing point, more than 0.
     * @return The fog, 0 in clear air.
     */
    private double haze(double dx, double dy)
    {
        double haze = 0.0;
        for (int i = 0; i < SHEETS; i++)
        {
            final double far = value(1) * (1.0 - i * LIFT) / dy;
            final double x = dx * far / value(2) / CLOUD + i * SHIFT_X + getClock() * DRIFT;
            final double sway = Math.sin(getClock() * SWAY_SPEED + i) * SWAY;
            final double z = (far + value(0)) / CLOUD + i * SHIFT_Z + sway;
            haze += Math.max(cloud(x, z) - CLEAR, 0.0);
        }
        final double open = Shading.fade(Math.abs(dx) * value(1) / dy, value(SIDE), value(WALL));
        return haze * Shading.clamp((dy - HIDDEN) / RISE) * open;
    }

    /**
     * Light the pixels of a block that the dither gives the fog.
     * 
     * @param left The first column of the block.
     * @param top The first row of the block.
     * @param light The light of the fog of the block.
     */
    private void light(int left, int top, double light)
    {
        final int[] target = getTarget();
        for (int y = top; y < Math.min(top + BLOCK_HEIGHT, getHeight()); y++)
        {
            for (int x = left; x < Math.min(left + BLOCK_WIDTH, getWidth()); x++)
            {
                final int index = y * getWidth() + x;
                final double red = Shading.red(target[index]);
                final double green = Shading.green(target[index]);
                final double blue = Shading.blue(target[index]);
                final double dark = Shading.clamp(1.0 - Math.max(red, Math.max(green, blue)) * HIDE);
                final double level = Math.floor(light * dark * LEVELS + Shading.dither(x, y)) / LEVELS;
                if (level > 0.0)
                {
                    target[index] = Shading.pack(red + level * RED, green + level * GREEN, blue + level * BLUE);
                }
            }
        }
    }

    /**
     * Shade a row of blocks under the vanishing point.
     * 
     * @param top The first row of the blocks.
     * @param dy The middle of the blocks under the vanishing point, more than 0.
     */
    private void shade(int top, double dy)
    {
        for (int left = 0; left < getWidth(); left += BLOCK_WIDTH)
        {
            final double dx = left + BLOCK_WIDTH / 2.0 - getOriginX();
            final double haze = haze(dx, dy);
            if (haze > 0.0)
            {
                final double awayX = dx - value(LIGHT_X);
                final double awayY = dy - value(LIGHT_Y);
                final double away = Math.sqrt(awayX * awayX + awayY * awayY);
                final double near = Shading.clamp(1.0 - away / value(LIGHT_REACH));
                light(left, top, getStrength() * haze * THICK * (DARK + (1.0 - DARK) * near));
            }
        }
    }

    @Override
    void shade()
    {
        for (int top = 0; top < getHeight(); top += BLOCK_HEIGHT)
        {
            final double dy = top + BLOCK_HEIGHT / 2.0 - getOriginY();
            if (dy > 0.0)
            {
                shade(top, dy);
            }
        }
    }
}
