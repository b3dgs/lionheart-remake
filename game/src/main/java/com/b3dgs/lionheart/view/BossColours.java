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

import com.b3dgs.lionheart.core.Rgb12;

/**
 * The colours of a boss over its pictures: the boss writes the registers 0 to 7 every frame from its hit points and its
 * flash (docs/reference/specs/bosses.md, "Hardware"), and the body and the objects of its set are drawn with these
 * registers, so they all take the colours of the boss. The pictures are converted with the colours 1 to 7 of the
 * palette of the set, listed by the value {@code bodyColours} of the type file of the boss.
 */
public final class BossColours
{
    /** Opaque alpha. */
    private static final int OPAQUE = 0xFF00_0000;

    /**
     * Convert a colour of 12 bits to an opaque colour of 32 bits.
     * 
     * @param rgb The colour, {@code 0xRGB}.
     * @return The colour, {@code 0xFFRRGGBB}.
     */
    public static int toArgb(int rgb)
    {
        return OPAQUE | Rgb12.toRgb(rgb);
    }

    /**
     * Private constructor.
     */
    private BossColours()
    {
        throw new UnsupportedOperationException();
    }
}
