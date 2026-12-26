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
 * The pictures of the wisps, three registers of the tiles: the glow of a wisp of each tone, soft to its edge, and its
 * heart, the lightest one, that takes the tone of the glow under it.
 */
final class WispPictures
{
    /** Number of tones of the wisps. */
    static final int TONES = 2;
    /** Number of sizes. */
    static final int SIZES = 2;
    /** Side of a cell, pixels, odd. */
    static final int SIDE = 35;
    /** Number of registers: the tones, then the heart. */
    private static final int REGISTERS = TONES + 1;
    /** The radius of the glow by size, pixels. */
    private static final double[] GLOWS = {13.0, 17.0};
    /** The radius of the flame in it by size. */
    private static final double[] FLAMES = {7.5, 10.0};
    /** The radius of the heart in the flame by size. */
    private static final double[] HEARTS = {2.4, 3.1};
    /** The opacity of a glow beside the flame, from 0 to 255. */
    private static final double GLOW = 100.0;
    /** The opacity of the middle of a flame. */
    private static final double FLAME = 250.0;
    /** How much longer a flame is over its middle than under it. */
    private static final double LONGER = 1.5;

    /**
     * Create the pictures: a line of cells by tone, then one for the hearts, a cell by size.
     * 
     * @param theme The ambience of the theme: the registers of the tones.
     * @return The pictures.
     */
    static TilePicture create(ThemeAmbience theme)
    {
        final byte[] registers = new byte[SIZES * SIDE * REGISTERS * SIDE];
        final byte[] opacities = new byte[registers.length];
        for (int i = 0; i < registers.length; i++)
        {
            final int column = i % (SIZES * SIDE);
            final int line = i / (SIZES * SIDE);
            final int size = column / SIDE;
            final int x = column % SIDE - SIDE / 2;
            final int y = line % SIDE - SIDE / 2;
            final double flame = Math.hypot(x, y < 0 ? y / LONGER : y);
            final int tone = line / SIDE;
            final double shade = tone == TONES ? FLAME * soften(flame / HEARTS[size])
                                                      : Math.max(GLOW * soften(Math.hypot(x, y) / GLOWS[size]),
                                                                 FLAME * soften(flame / FLAMES[size]));
            final int opacity = (int) Math.round(shade);
            if (opacity > 0)
            {
                registers[i] = (byte) theme.getRegister(tone, REGISTERS);
                opacities[i] = (byte) opacity;
            }
        }
        return new TilePicture(SIZES * SIDE, REGISTERS * SIDE, registers, opacities);
    }

    /**
     * Get the light at a distance of the middle of a glow.
     * 
     * @param far The distance, 1 at the edge.
     * @return The light, from 1 in the middle to 0 at the edge and out of it, without a corner.
     */
    private static double soften(double far)
    {
        final double inside = Math.max(0.0, 1.0 - far * far);
        return inside * inside;
    }

    /**
     * No instance.
     */
    private WispPictures()
    {
        throw new UnsupportedOperationException();
    }
}
