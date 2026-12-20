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
package com.b3dgs.lionheart.cinematic;

/**
 * The 32 colours of the screen of a cinematic, 12 bits each, black at first: the palette of the hardware, which
 * every scene changes by steps (specs/cinematics.md 1.1).
 */
public final class ScreenColors
{
    /** The colours. */
    private final int[] colors = new int[Palettes.COLORS];

    /**
     * Create the colours, black.
     */
    public ScreenColors()
    {
        super();
    }

    /**
     * Get a colour.
     * 
     * @param index The index, from 0 to 31.
     * @return The colour, 12 bits.
     */
    public int get(int index)
    {
        return colors[index];
    }

    /**
     * Get the colours.
     * 
     * @return The colours, a copy.
     */
    public int[] get()
    {
        return colors.clone();
    }

    /**
     * Set colours.
     * 
     * @param target The colours, from the first changed.
     * @param first The first colour changed.
     * @param count The number of colours changed.
     */
    public void set(int[] target, int first, int count)
    {
        System.arraycopy(target, 0, colors, first, count);
    }

    /**
     * Move colours by one step toward a target.
     * 
     * @param target The colours, from the first changed.
     * @param first The first colour changed.
     * @param count The number of colours changed.
     */
    public void step(int[] target, int first, int count)
    {
        Palettes.step(colors, target, first, count);
    }
}
