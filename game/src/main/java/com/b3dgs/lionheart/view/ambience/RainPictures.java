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

/**
 * The pictures of the drops of a rain and of their splashes, of one register: a drop is the thickest at its head and
 * goes away towards its tail, longer in a stronger rain and leant by the wind.
 */
final class RainPictures
{
    /** Width of a cell, pixels. */
    static final int CELL = 16;
    /** Largest lean of a drop on the longest one, pixels on each side. */
    static final int LEAN = 6;
    /** The lengths of the drops, pixels. */
    private static final int[] LENGTHS = {4, 6, 8, 11, 14};
    /** Number of lengths of a drop. */
    static final int LENGTH_COUNT = LENGTHS.length;
    /** The longest drop, the height of a cell. */
    static final int HEIGHT = 14;
    /** Width of the picture. */
    static final int WIDTH = (2 * LEAN + 1) * CELL;
    /** Index of the opacity of a dot. */
    private static final int OPACITY = 3;
    /** Widest splash on each side of its middle, pixels. */
    static final int SPLASH_SIDE = 5;
    /** Highest splash, pixels. */
    static final int SPLASH_HEIGHT = 5;
    /** Opacity of the end of the tail of a drop. */
    private static final double TAIL = 0.15;
    /** The dots of the pictures of the splash of a small drop: picture, column, line upwards, opacity in hundredths. */
    private static final int[][] SMALL =
    {
        {0, -1, 0, 70}, {0, 0, 0, 100}, {0, 1, 0, 70}, {0, 0, 1, 60},
        {1, -2, 1, 100}, {1, 0, 0, 40}, {1, 2, 1, 100},
        {2, -3, 2, 70}, {2, 3, 1, 70},
        {3, -4, 0, 35}, {3, 4, 0, 35}
    };
    /** The dots of the pictures of the splash of a large drop. */
    private static final int[][] LARGE =
    {
        {0, -2, 0, 70}, {0, -1, 0, 100}, {0, 0, 0, 100}, {0, 1, 0, 100}, {0, 2, 0, 70}, {0, 0, 1, 100}, {0, 0, 2, 60},
        {1, -3, 1, 100}, {1, -2, 0, 70}, {1, 0, 0, 50}, {1, 0, 3, 80}, {1, 2, 0, 70}, {1, 3, 1, 100}, {1, 3, 2, 60},
        {2, -4, 3, 90}, {2, 0, 4, 60}, {2, 4, 2, 90},
        {3, -5, 2, 50}, {3, 5, 1, 50}
    };

    /**
     * Create the picture: a line of cells by length of the drops, a cell by lean, then the splashes of the small drops
     * and those of the large ones.
     * 
     * @param register The register.
     * @return The picture.
     */
    static TilePicture create(int register)
    {
        final byte[] opacities = new byte[WIDTH * (LENGTH_COUNT + 2) * HEIGHT];
        for (int i = 0; i < LENGTH_COUNT * (2 * LEAN + 1); i++)
        {
            final int row = i / (2 * LEAN + 1);
            final int cell = i % (2 * LEAN + 1);
            for (int up = 0; up < LENGTHS[row]; up++)
            {
                final int column = CELL / 2 - (int) Math.round((double) (cell - LEAN) * up / HEIGHT);
                final double opacity = TilePicture.OPAQUE * (1.0 - (1.0 - TAIL) * up / (LENGTHS[row] - 1));
                final int line = (row + 1) * HEIGHT - 1 - up;
                opacities[line * WIDTH + cell * CELL + column] = (byte) Math.round(opacity);
            }
        }
        draw(opacities, LENGTH_COUNT, SMALL);
        draw(opacities, LENGTH_COUNT + 1, LARGE);
        return TilePicture.shaded(WIDTH, (LENGTH_COUNT + 2) * HEIGHT, register, opacities);
    }

    /**
     * Get the length of the drops of a line of cells.
     * 
     * @param row The line of cells, less than {@link #LENGTH_COUNT}.
     * @return The length, pixels.
     */
    static int getLength(int row)
    {
        return LENGTHS[row];
    }

    /**
     * Draw the pictures of a splash.
     * 
     * @param opacities The opacity of each pixel, changed.
     * @param row The line of cells.
     * @param dots The dots.
     */
    private static void draw(byte[] opacities, int row, int[][] dots)
    {
        for (final int[] dot : dots)
        {
            final int line = (row + 1) * HEIGHT - 1 - dot[2];
            final int column = dot[0] * CELL + CELL / 2 + dot[1];
            opacities[line * WIDTH + column] = (byte) (TilePicture.OPAQUE * dot[OPACITY] / 100);
        }
    }

    /**
     * No instance.
     */
    private RainPictures()
    {
        throw new UnsupportedOperationException();
    }
}
