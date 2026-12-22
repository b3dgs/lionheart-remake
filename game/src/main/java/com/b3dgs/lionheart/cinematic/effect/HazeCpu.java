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
 * light ends, pixels).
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
                                                                            -EffectFilter.FARTHEST,
                                                                            EffectFilter.FARTHEST),
                                                        new FilterParameter("lightY",
                                                                            0.0F,
                                                                            -EffectFilter.FARTHEST,
                                                                            EffectFilter.FARTHEST),
                                                        new FilterParameter("lightReach",
                                                                            1.0F,
                                                                            1.0F,
                                                                            EffectFilter.FARTHEST));
    /** Index of the horizontal place of the light. */
    private static final int LIGHT_X = 3;
    /** Index of the vertical place of the light. */
    private static final int LIGHT_Y = 4;
    /** Index of the reach of the light. */
    private static final int LIGHT_REACH = 5;
    /** Width of a block, pixels. */
    private static final int BLOCK_WIDTH = 4;
    /** Height of a block, pixels: the clouds lie flat, so they change faster from a line to the next. */
    private static final int BLOCK_HEIGHT = 2;
    /** Sheets of fog. */
    private static final int SHEETS = 2;
    /** Height of a sheet over the one under it, as a share of the height of the view over the floor. */
    private static final float LIFT = 0.3F;
    /** Size of a cloud, in distances of the screen. */
    private static final float CLOUD = 0.45F;
    /** Shift of the clouds of a sheet, horizontally. */
    private static final float SHIFT_X = 19.7F;
    /** Shift of the clouds of a sheet, in depth. */
    private static final float SHIFT_Z = 7.9F;
    /** Speed of the drift, clouds per second. */
    private static final float DRIFT = 0.09F;
    /** Speed of the sway, radians per second. */
    private static final float SWAY_SPEED = 0.23F;
    /** Size of the sway, clouds. */
    private static final float SWAY = 0.25F;
    /** Factor of the smooth step between two corners of a cell. */
    private static final float SMOOTH = 3.0F;
    /** Density of a cloud under which the air is clear. */
    private static final float CLEAR = 0.42F;
    /** Lines under the vanishing point where the fog, too far, is not seen. */
    private static final float HIDDEN = 5.0F;
    /** Lines over which the fog comes into sight. */
    private static final float RISE = 26.0F;
    /** Light of the thickest fog. */
    private static final float THICK = 0.2F;
    /** Light of the fog away from the light. */
    private static final float DARK = 0.5F;
    /** Factor of the light of a pixel that hides the fog: what is lit stands before the fog, which fills the dark. */
    private static final float HIDE = 2.5F;
    /** Levels of the dithered fog. */
    private static final float LEVELS = 48.0F;
    /** Red of the fog. */
    private static final float RED = 0.7F;
    /** Green of the fog. */
    private static final float GREEN = 0.6F;
    /** Blue of the fog. */
    private static final float BLUE = 0.44F;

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
    private static float cloud(float x, float y)
    {
        final float cellX = (float) Math.floor(x);
        final float cellY = (float) Math.floor(y);
        final float inX = x - cellX;
        final float inY = y - cellY;
        final float shareX = inX * inX * (SMOOTH - 2.0F * inX);
        final float shareY = inY * inY * (SMOOTH - 2.0F * inY);
        final float low = Shading.mix(Shading.hash(cellX, cellY), Shading.hash(cellX + 1.0F, cellY), shareX);
        final float high = Shading.mix(Shading.hash(cellX, cellY + 1.0F),
                                       Shading.hash(cellX + 1.0F, cellY + 1.0F),
                                       shareX);
        return Shading.mix(low, high, shareY);
    }

    /**
     * Get the fog of the sheets at a place of the frame under the vanishing point.
     * 
     * @param dx The place from the vanishing point, horizontally.
     * @param dy The place under the vanishing point, more than 0.
     * @return The fog, 0 in clear air.
     */
    private float haze(float dx, float dy)
    {
        float haze = 0.0F;
        for (int i = 0; i < SHEETS; i++)
        {
            final float far = value(1) * (1.0F - i * LIFT) / dy;
            final float x = dx * far / value(2) / CLOUD + i * SHIFT_X + getClock() * DRIFT;
            final float sway = (float) Math.sin(getClock() * SWAY_SPEED + i) * SWAY;
            final float z = (far + value(0)) / CLOUD + i * SHIFT_Z + sway;
            haze += Math.max(cloud(x, z) - CLEAR, 0.0F);
        }
        return haze * Shading.clamp((dy - HIDDEN) / RISE);
    }

    /**
     * Light the pixels of a block that the dither gives the fog.
     * 
     * @param left The first column of the block.
     * @param top The first row of the block.
     * @param light The light of the fog of the block.
     */
    private void light(int left, int top, float light)
    {
        final int[] target = getTarget();
        for (int y = top; y < Math.min(top + BLOCK_HEIGHT, getHeight()); y++)
        {
            for (int x = left; x < Math.min(left + BLOCK_WIDTH, getWidth()); x++)
            {
                final int index = y * getWidth() + x;
                final float red = Shading.red(target[index]);
                final float green = Shading.green(target[index]);
                final float blue = Shading.blue(target[index]);
                final float dark = Shading.clamp(1.0F - Math.max(red, Math.max(green, blue)) * HIDE);
                final float level = (float) Math.floor(light * dark * LEVELS + Shading.dither(x, y)) / LEVELS;
                if (level > 0.0F)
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
    private void shade(int top, float dy)
    {
        for (int left = 0; left < getWidth(); left += BLOCK_WIDTH)
        {
            final float dx = left + BLOCK_WIDTH / 2.0F - getOriginX();
            final float haze = haze(dx, dy);
            if (haze > 0.0F)
            {
                final float awayX = dx - value(LIGHT_X);
                final float awayY = dy - value(LIGHT_Y);
                final float away = (float) Math.sqrt(awayX * awayX + awayY * awayY);
                final float near = Shading.clamp(1.0F - away / value(LIGHT_REACH));
                light(left, top, getStrength() * haze * THICK * (DARK + (1.0F - DARK) * near));
            }
        }
    }

    @Override
    void shade()
    {
        for (int top = 0; top < getHeight(); top += BLOCK_HEIGHT)
        {
            final float dy = top + BLOCK_HEIGHT / 2.0F - getOriginY();
            if (dy > 0.0F)
            {
                shade(top, dy);
            }
        }
    }
}
