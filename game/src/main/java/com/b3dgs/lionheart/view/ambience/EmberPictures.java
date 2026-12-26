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
 * The pictures of the embers, in the registers of the tiles: a point by tone, drawn larger for a heart or a tail, and a
 * faint round glow by tone.
 */
final class EmberPictures
{
    /** Side of the cell of a glow, pixels: a heart of two in its middle. */
    static final int SIDE = 6;
    /** Pixels from the side of the cell of a glow to its heart. */
    static final int AROUND = 2;
    /** The radius of a glow, pixels. */
    private static final double RADIUS = 3.4;
    /** The opacity of a glow in its middle, from 0 to 255. */
    private static final double GLOW = 89.0;

    /**
     * Create the points, a pixel by tone, the darkest first.
     * 
     * @param theme The ambience of the theme.
     * @return The picture.
     */
    static TilePicture createDots(ThemeAmbience theme)
    {
        final int[] registers = new int[EmberField.TONES];
        for (int i = 0; i < registers.length; i++)
        {
            registers[i] = theme.getRegister(i, registers.length);
        }
        return TilePicture.dots(registers);
    }

    /**
     * Create the glows, a cell by tone, the darkest first.
     * 
     * @param theme The ambience of the theme.
     * @return The picture.
     */
    static TilePicture createGlows(ThemeAmbience theme)
    {
        final int width = EmberField.TONES * SIDE;
        final byte[] registers = new byte[width * SIDE];
        final byte[] opacities = new byte[registers.length];
        final double middle = (SIDE - 1) / 2.0;
        for (int i = 0; i < registers.length; i++)
        {
            // The whole line of the pixel in its picture
            final int row = i / width;
            final double far = Math.hypot(i % SIDE - middle, row - middle) / RADIUS;
            final int opacity = (int) Math.round(GLOW * Math.max(0.0, 1.0 - far * far));
            if (opacity > 0)
            {
                registers[i] = (byte) theme.getRegister(i % width / SIDE, EmberField.TONES);
                opacities[i] = (byte) opacity;
            }
        }
        return new TilePicture(width, SIDE, registers, opacities);
    }

    /**
     * No instance.
     */
    private EmberPictures()
    {
        throw new UnsupportedOperationException();
    }
}
