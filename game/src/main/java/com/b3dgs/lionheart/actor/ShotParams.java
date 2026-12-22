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
package com.b3dgs.lionheart.actor;

/**
 * The record of a shot as its makers write it (docs/reference/specs/objects-swamp-tower.md, "Type 19: shot"): the
 * parameters, words, and the low bit of the flags that several packages give.
 */
public final class ShotParams
{
    /** Bit of the record: a stroke can destroy it. */
    public static final int DESTRUCTIBLE = 1;
    /** Bits of a word. */
    private static final int WORD = 16;
    /** Mask of a word. */
    private static final int WORD_MASK = 0xFFFF;

    /**
     * Get the parameters of the record of a shot.
     * 
     * @param speedX The stored speed x, 16.16, positive to the left.
     * @param speedY The stored speed y, 16.16, positive upwards.
     * @param strength The homing strength, 0 for none.
     * @param limit The highest speed in hundredths, used only when homing.
     * @return The parameters, words.
     */
    public static int[] of(int speedX, int speedY, int strength, int limit)
    {
        return new int[]
        {
            speedX >> WORD, speedX & WORD_MASK, speedY >> WORD, speedY & WORD_MASK, strength, limit
        };
    }

    /**
     * Private constructor.
     */
    private ShotParams()
    {
        throw new UnsupportedOperationException();
    }
}
