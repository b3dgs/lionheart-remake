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
 * The pictures of the fireflies, two registers of the tiles: a heart of one pixel or of a square of two, in a faint
 * glow, soft to its edge.
 */
final class FireflyPictures
{
    /** Number of sizes. */
    static final int SIZES = 2;
    /** Side of a cell, pixels. */
    static final int SIDE = 12;
    /** Number of registers: the glow, then the heart. */
    private static final int REGISTERS = 2;
    /** The side of the heart by size, pixels. */
    private static final int[] HEARTS = {1, 2};
    /** The radius of the glow by size, pixels. */
    private static final double[] GLOWS = {4.0, 5.5};
    /** The opacity of a glow in its middle, from 0 to 255. */
    private static final double GLOW = 150.0;
    /** The opacity of a heart. */
    private static final int HEART = 242;

    /**
     * Create the pictures, a cell by size.
     * 
     * @param theme The ambience of the theme: the registers of the glow and of the heart.
     * @return The pictures.
     */
    static TilePicture create(ThemeAmbience theme)
    {
        final byte[] registers = new byte[SIZES * SIDE * SIDE];
        final byte[] opacities = new byte[registers.length];
        for (int i = 0; i < registers.length; i++)
        {
            final int size = i % (SIZES * SIDE) / SIDE;
            final int side = HEARTS[size];
            // From the middle of the heart: the one of a pixel is right and under the middle of the cell
            final int x = i % SIDE - SIDE / 2 + side / 2;
            final int y = i / (SIZES * SIDE) - SIDE / 2 + side / 2;
            final double middle = (side - 1) / 2.0;
            final double far = Math.hypot(x - middle, y - middle) / GLOWS[size];
            final boolean heart = Math.clamp(x, 0, side - 1) == x && Math.clamp(y, 0, side - 1) == y;
            final double inside = Math.max(0.0, 1.0 - far * far);
            final int opacity = heart ? HEART : (int) Math.round(GLOW * inside * inside);
            if (opacity > 0)
            {
                registers[i] = (byte) theme.getRegister(heart ? 1 : 0, REGISTERS);
                opacities[i] = (byte) opacity;
            }
        }
        return new TilePicture(SIZES * SIDE, SIDE, registers, opacities);
    }

    /**
     * No instance.
     */
    private FireflyPictures()
    {
        throw new UnsupportedOperationException();
    }
}
