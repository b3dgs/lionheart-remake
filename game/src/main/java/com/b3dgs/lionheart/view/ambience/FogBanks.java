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
package com.b3dgs.lionheart.view.ambience;

import com.b3dgs.lionengine.Easing;
import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionheart.core.Scale;

/**
 * The picture of the banks of a fog, which goes on from an edge to the opposite one: random values on a grid, joined
 * smoothly, then finer and weaker ones over them.
 */
final class FogBanks
{
    /** Number of grids, each one twice as fine and half as strong as the one before. */
    private static final int GRIDS = 4;
    /** Sum of the values where the fog starts. */
    private static final double CLEAR = 0.36;
    /** Sum of the values where it is the thickest. */
    private static final double THICK = 0.78;
    /** Opaque. */
    private static final int OPAQUE = 0xFF;
    /** Shift of the opacity of a pixel. */
    private static final int ALPHA = 24;
    /** White, without its opacity. */
    private static final int WHITE = 0xFFFFFF;

    /**
     * Create the picture: white, the fog in its opacity.
     * 
     * @param width The width, pixels.
     * @param height The height, pixels.
     * @param columns The columns of the first grid.
     * @param lines The lines of the first grid.
     * @param random The source of the values.
     * @return The pixels, ARGB.
     */
    static int[] create(int width, int height, int columns, int lines, RandomSource random)
    {
        final double[] sums = new double[width * height];
        double weight = 1.0 / 2.0;
        for (int grid = 0; grid < GRIDS; grid++)
        {
            add(sums, width, columns << grid, lines << grid, weight, random);
            weight /= 2.0;
        }
        final int[] pixels = new int[sums.length];
        for (int i = 0; i < pixels.length; i++)
        {
            final double part = Easing.SMOOTHSTEP.apply(Math.clamp((sums[i] - CLEAR) / (THICK - CLEAR), 0.0, 1.0));
            pixels[i] = (int) Math.round(OPAQUE * part) << ALPHA | WHITE;
        }
        return pixels;
    }

    /**
     * Add the values of a grid.
     * 
     * @param sums The sums by pixel, changed.
     * @param width The width of the picture.
     * @param columns The columns of the grid.
     * @param lines The lines of the grid.
     * @param weight The weight of the values.
     * @param random The source of the values.
     */
    private static void add(double[] sums, int width, int columns, int lines, double weight, RandomSource random)
    {
        final double[] values = new double[columns * lines];
        for (int i = 0; i < values.length; i++)
        {
            values[i] = random.nextDouble();
        }
        final int height = sums.length / width;
        for (int y = 0; y < height; y++)
        {
            final double line = (double) y * lines / height;
            final int upper = (int) line;
            final int lower = (upper + 1) % lines;
            final double down = Easing.SMOOTHSTEP.apply(line - upper);
            for (int x = 0; x < width; x++)
            {
                final double column = (double) x * columns / width;
                final int left = (int) column;
                final int right = (left + 1) % columns;
                final double aside = Easing.SMOOTHSTEP.apply(column - left);
                final double above = Scale.interpolate(values[upper * columns + left],
                                                       values[upper * columns + right],
                                                       aside);
                final double below = Scale.interpolate(values[lower * columns + left],
                                                       values[lower * columns + right],
                                                       aside);
                sums[y * width + x] += weight * Scale.interpolate(above, below, down);
            }
        }
    }

    /**
     * No instance.
     */
    private FogBanks()
    {
        throw new UnsupportedOperationException();
    }
}
