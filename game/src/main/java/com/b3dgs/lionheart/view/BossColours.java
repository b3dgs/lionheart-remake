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
package com.b3dgs.lionheart.view;

import com.b3dgs.lionengine.graphics.ColorMapping;

/**
 * The colours of a boss over its pictures: the boss writes the registers 0 to 7 every frame from its hit points and its
 * flash (docs/reference/specs/bosses.md, "Hardware"), and the body and the objects of its set are drawn with these
 * registers, so they all take the colours of the boss. The pictures are converted with the colours 1 to 7 of the
 * palette of the set, listed by the value {@code bodyColours} of the type file of the boss.
 */
public final class BossColours
{
    /** Bits of a channel of a 12-bit word. */
    private static final int NIBBLE = 4;
    /** Mask of a channel of a 12-bit word. */
    private static final int CHANNEL = 0xF;
    /** A channel of 4 bits to 8 bits. */
    private static final int WIDEN = 0x11;
    /** Opaque alpha. */
    private static final int OPAQUE = 0xFF00_0000;
    /** Bits of a byte. */
    private static final int BYTE = 8;

    /**
     * Convert a colour of 12 bits to an opaque colour of 32 bits.
     * 
     * @param rgb The colour, {@code 0xRGB}.
     * @return The colour, {@code 0xFFRRGGBB}.
     */
    public static int toArgb(int rgb)
    {
        final int red = (rgb >> (NIBBLE + NIBBLE) & CHANNEL) * WIDEN;
        final int green = (rgb >> NIBBLE & CHANNEL) * WIDEN;
        final int blue = (rgb & CHANNEL) * WIDEN;
        return OPAQUE | red << (BYTE + BYTE) | green << BYTE | blue;
    }

    /**
     * Get the mapping of the colours of the pictures to the colours of the boss.
     * 
     * @param keys The colours 1 to 7 of the pictures, 12-bit words {@code 0xRGB}.
     * @param colours The colours 0 to 7 of the boss, 12-bit words {@code 0xRGB}: the key {@code i} takes the colour
     *            {@code i + 1}.
     * @return The mapping.
     */
    public static ColorMapping getMapping(int[] keys, int[] colours)
    {
        ColorMapping mapping = ColorMapping.NONE;
        for (int i = 0; i < keys.length && i + 1 < colours.length; i++)
        {
            mapping = mapping.with(toArgb(keys[i]), toArgb(colours[i + 1]));
        }
        return mapping;
    }

    /**
     * Private constructor.
     */
    private BossColours()
    {
        throw new UnsupportedOperationException();
    }
}
