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
 * The opacity of the clouds of a fog that lies on the ground: the thickest near it, thinner and thinner upwards and to
 * both sides, and clear before each edge. Random values on a grid, joined smoothly, then finer and weaker ones, give it
 * its shape. No detail is small: a pixel is about as thick as the ones beside it, so a cloud that moves by a pixel
 * changes the picture by next to nothing.
 */
final class FogBanks
{
    /** Number of clouds. */
    static final int COUNT = 3;
    /** Width of a cloud, pixels. */
    static final int WIDTH = 224;
    /** Height of a cloud, pixels. */
    static final int HEIGHT = 80;
    /** Lines from the top of a cloud to the ground it lies on. */
    static final int GROUND = 66;
    /** Line where a cloud is the thickest. */
    private static final double THICKEST = 54.0;
    /** Columns of the first grid. */
    private static final int COLUMNS = 4;
    /** Lines of the first grid. */
    private static final int LINES = 2;
    /** Number of grids, each one twice as fine and half as strong as the one before. */
    private static final int GRIDS = 3;
    /** Part of the shape that comes from the random values. */
    private static final double ROUGH = 0.75;
    /** Mean of the grids where a cloud is the thinnest. */
    private static final double THIN = 0.25;
    /** Mean of the grids where it is the thickest. */
    private static final double THICK = 0.7;
    /** Opaque. */
    private static final int OPAQUE = 0xFF;

    /**
     * Create the opacity of the pixels of a cloud.
     * 
     * @param random The source of the values.
     * @return The opacity of each pixel by line, from 0 to 255 in a byte.
     */
    static byte[] create(RandomSource random)
    {
        final double[] sums = new double[WIDTH * HEIGHT];
        double weight = 1.0 / 2.0;
        double whole = 0.0;
        for (int grid = 0; grid < GRIDS; grid++)
        {
            add(sums, WIDTH, COLUMNS << grid, LINES << grid, weight, random);
            whole += weight;
            weight /= 2.0;
        }
        final byte[] pixels = new byte[sums.length];
        for (int i = 0; i < pixels.length; i++)
        {
            final double part = Math.clamp((sums[i] / whole - THIN) / (THICK - THIN), 0.0, 1.0);
            final double rough = 1.0 - ROUGH + ROUGH * Easing.SMOOTHSTEP.apply(part);
            final double thick = getThickness(i % WIDTH, i / WIDTH) * rough;
            pixels[i] = (byte) Math.round(OPAQUE * Math.min(1.0, thick));
        }
        return pixels;
    }

    /**
     * Get the opacity of a pixel of a cloud without its random values.
     * 
     * @param column The column.
     * @param line The line.
     * @return The opacity, 1 in the middle of its thickest line, 0 at the edges.
     */
    private static double getThickness(int column, int line)
    {
        final double aside = Math.abs(column + 0.5 - WIDTH / 2.0) / (WIDTH / 2.0);
        final double below = line + 0.5 - THICKEST;
        final double away = Math.abs(below) / (below < 0.0 ? THICKEST : HEIGHT - THICKEST);
        return Easing.SMOOTHSTEP.apply(1.0 - aside) * Easing.SMOOTHSTEP.apply(1.0 - away);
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
