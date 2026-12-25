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
package com.b3dgs.lionheart.core;

/**
 * The colour of 12 bits of the Amiga ({@code RGB}, 4 bits by component) on the screen of the remake, 8 bits by
 * component: a component repeats its digit, 0xF to 0xFF. Of the screen of the remake, from no spec.
 */
public final class Rgb12
{
    /** A component of 4 bits times this is its component of 8 bits. */
    private static final int WIDEN = 0x11;
    /** Mask of a component of 4 bits. */
    private static final int CHANNEL = 0xF;
    /** Bits of a component of 4 bits. */
    private static final int BITS = 4;
    /** Bits of a component of 8 bits. */
    private static final int BYTE = 8;

    /**
     * Widen a component.
     * 
     * @param component The component, 0 to 15.
     * @return The component on 8 bits, 0 to 255.
     */
    public static int widen(int component)
    {
        return component * WIDEN;
    }

    /**
     * Narrow a component, rounded down.
     * 
     * @param component The component on 8 bits, 0 to 255.
     * @return The component, 0 to 15.
     */
    public static int narrow(int component)
    {
        return component / WIDEN;
    }

    /**
     * Widen a colour.
     * 
     * @param color The colour, {@code 0xRGB}; higher bits are ignored.
     * @return The colour, {@code 0xRRGGBB}.
     */
    public static int toRgb(int color)
    {
        final int red = widen(color >> BITS * 2 & CHANNEL);
        final int green = widen(color >> BITS & CHANNEL);
        final int blue = widen(color & CHANNEL);
        return red << BYTE * 2 | green << BYTE | blue;
    }

    /**
     * No instance.
     */
    private Rgb12()
    {
        throw new UnsupportedOperationException();
    }
}
