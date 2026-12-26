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

import com.b3dgs.lionheart.theme.ThemeAmbience;

/**
 * The pictures of the drops of a ceiling and of their splashes, four tones of the tiles: the blue of the water, two
 * lights that come through it and a gleam. A drop swells from a point, hangs by a neck, falls round, then stretched by
 * its speed; the splash of a heavy one is a crown, the one of a point two dots.
 */
final class DropPictures
{
    /** Number of sizes of a drop, from a point to a heavy one. */
    static final int SIZES = 4;
    /** Width of a cell of the drops, pixels, odd. */
    static final int WIDTH = 5;
    /** Height of a cell of the drops, pixels. */
    static final int HEIGHT = 10;
    /** Number of pictures of a drop that swells, the smaller sizes having the first ones only. */
    static final int SWELLING = 6;
    /** Width of a cell of the splashes, pixels, odd. */
    static final int SPLASH_WIDTH = 23;
    /** Height of a cell of the splashes, pixels. */
    static final int SPLASH_HEIGHT = 12;
    /** Number of pictures of a splash. */
    static final int SPLASHES = 8;
    /** Number of tones. */
    private static final int TONES = 4;
    /** A transparent pixel. */
    private static final char NONE = '.';
    /** Number of cells of the drops. */
    private static final int CELLS = SWELLING + 2 * SIZES;
    /** The last picture of each size when it swells. */
    private static final int[] LAST = {1, 2, 3, SWELLING - 1};
    /** The lines of each picture of a drop that swells. */
    private static final int[] LENGTHS = {1, 2, 2, 3, 4, 7};
    /**
     * The drops: those that swell, from their top; those that fall slowly by size, then fast, to their last line. A
     * digit is a tone, from 1, the water, to {@value #TONES}, the gleam.
     */
    private static final String DROPS = """
        ..3.. ..1.. .131. .121. 12121 ..2.. ..... ..... ..... ..... ..... ..... ..... ..1..
        ..... ..4.. ..4.. .413. .411. ..1.. ..... ..... ..... ..... ..... ..... ..... ..1..
        ..... ..... ..... ..3.. .413. .121. ..... ..... ..... ..1.. ..... ..... ..... ..2..
        ..... ..... ..... ..... ..3.. .411. ..... ..... ..... ..2.. ..... ..... ..1.. ..3..
        ..... ..... ..... ..... ..... 14113 ..... ..... ..... .131. ..... ..... ..1.. .131.
        ..... ..... ..... ..... ..... 11133 ..... ..... ..1.. .411. ..... ..... ..2.. .411.
        ..... ..... ..... ..... ..... .132. ..... ..... ..2.. 14112 ..... ..1.. .121. .411.
        ..... ..... ..... ..... ..... ..... ..... ..2.. .411. 13113 ..1.. ..2.. .411. 14113
        ..... ..... ..... ..... ..... ..... ..2.. .41.. .413. 11133 ..2.. .41.. .413. 11133
        ..... ..... ..... ..... ..... ..... ..4.. .13.. .132. .132. ..4.. .13.. .132. .132.
        """;
    /** The speeds of the drops of a splash by size, columns to a side and lines upwards by picture. */
    private static final double[][][] CROWNS =
    {
        {{0.6, 1.0}, {-0.6, 1.0}},
        {{0.8, 1.6}, {-0.7, 1.5}},
        {{0.7, 2.2}, {-0.6, 2.0}, {1.2, 1.3}, {-1.2, 1.5}},
        {{0.1, 2.9}, {0.7, 2.3}, {-0.8, 2.4}, {1.1, 1.8}, {-1.2, 1.6}, {1.5, 0.9}, {-1.5, 1.0}}
    };
    /** How much the drops of a splash fall faster by picture. */
    private static final double GRAVITY = 0.45;

    /**
     * Create the pictures of the drops, a cell by picture in one line.
     * 
     * @param theme The ambience of the theme: the registers of the tones.
     * @return The pictures.
     */
    static TilePicture createDrops(ThemeAmbience theme)
    {
        final byte[] registers = new byte[CELLS * WIDTH * HEIGHT];
        for (int i = 0; i < registers.length; i++)
        {
            final int column = i % (CELLS * WIDTH);
            final int line = i / (CELLS * WIDTH);
            final char pixel = DROPS.charAt(line * CELLS * (WIDTH + 1) + column / WIDTH * (WIDTH + 1) + column % WIDTH);
            registers[i] = (byte) (pixel == NONE ? 0 : theme.getRegister(pixel - '1', TONES));
        }
        return TilePicture.solid(CELLS * WIDTH, HEIGHT, registers);
    }

    /**
     * Create the pictures of the splashes, a line of cells by size.
     * 
     * @param theme The ambience of the theme: the registers of the tones.
     * @return The pictures.
     */
    static TilePicture createSplashes(ThemeAmbience theme)
    {
        final byte[] registers = new byte[SPLASHES * SPLASH_WIDTH * SIZES * SPLASH_HEIGHT];
        for (int i = 0; i < SIZES * SPLASHES; i++)
        {
            final int size = i / SPLASHES;
            final int picture = i % SPLASHES;
            // What runs away on the ground, light, then dark
            final int side = (int) Math.round(size * 0.5 + picture * (0.4 + size * 0.2));
            if (picture < SPLASHES / 2 + size)
            {
                final int tone = Math.max(0, TONES - 1 - picture);
                set(registers, i, side, 0, theme.getRegister(tone, TONES));
                set(registers, i, -side, 0, theme.getRegister(tone, TONES));
                set(registers, i, side - 1, 0, theme.getRegister(0, TONES));
                set(registers, i, 1 - side, 0, theme.getRegister(0, TONES));
            }
            setCrown(theme, registers, i, size, picture);
        }
        return TilePicture.solid(SPLASHES * SPLASH_WIDTH, SIZES * SPLASH_HEIGHT, registers);
    }

    /**
     * Set the drops that a splash throws up.
     * 
     * @param theme The ambience of the theme: the registers of the tones.
     * @param registers The register of each pixel, changed.
     * @param cell The index of the cell.
     * @param size The size of the splash.
     * @param picture The index of the picture of the splash.
     */
    private static void setCrown(ThemeAmbience theme, byte[] registers, int cell, int size, int picture)
    {
        for (int j = 0; j < CROWNS[size].length; j++)
        {
            final double[] speed = CROWNS[size][j];
            final int column = (int) Math.round(speed[0] * (picture + 0.5));
            final int line = (int) Math.round(speed[1] * picture - GRAVITY * picture * picture / 2.0);
            final int tone = Math.max(1, TONES - 1 - j % 3 / 2 - picture / 3);
            if (line > 0)
            {
                set(registers, cell, column, line, theme.getRegister(tone, TONES));
                if (size == SIZES - 1 && picture < 2)
                {
                    set(registers, cell, column, line - 1, theme.getRegister(1, TONES));
                }
            }
        }
    }

    /**
     * Set a pixel of a splash.
     * 
     * @param registers The register of each pixel, changed.
     * @param cell The index of the cell.
     * @param column The column from the middle.
     * @param line The line from the ground, upwards.
     * @param register The register.
     */
    private static void set(byte[] registers, int cell, int column, int line, int register)
    {
        final int x = cell % SPLASHES * SPLASH_WIDTH + SPLASH_WIDTH / 2 + column;
        final int y = (cell / SPLASHES + 1) * SPLASH_HEIGHT - 1 - line;
        registers[y * SPLASHES * SPLASH_WIDTH + x] = (byte) register;
    }

    /**
     * Get the picture of a drop that swells.
     * 
     * @param size The size of the drop, less than {@link #SIZES}.
     * @param part How much it swelled, from 0 to 1.
     * @return The index of the cell.
     */
    static int getSwelling(int size, double part)
    {
        return Math.min(LAST[size], (int) (part * (LAST[size] + 1)));
    }

    /**
     * Get the picture of a drop that falls.
     * 
     * @param size The size of the drop, less than {@link #SIZES}.
     * @param fast {@code true} for one stretched by its speed.
     * @return The index of the cell.
     */
    static int getFalling(int size, boolean fast)
    {
        return SWELLING + (fast ? SIZES : 0) + size;
    }

    /**
     * Get the height of a drop that is about to fall.
     * 
     * @param size The size of the drop, less than {@link #SIZES}.
     * @return The height, pixels.
     */
    static int getLength(int size)
    {
        return LENGTHS[LAST[size]];
    }

    /**
     * No instance.
     */
    private DropPictures()
    {
        throw new UnsupportedOperationException();
    }
}
