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
 * The single table of the sine of the play, the table {@code sinus} of the original (docs/reference/specs/
 * objects-swamp-tower.md, "Root and sine"): {@code 16384 x sin(2 pi i / 512)}, cut towards 0.
 * 
 * <p>
 * It is computed with {@link StrictMath}, so every platform plays the same entries.
 */
public final class Sine
{
    /** Entries of a turn. */
    public static final int TURN = 512;
    /** Entries of a quarter of a turn: the cosine of {@code a} is the sine of {@code a + 128}. */
    public static final int QUARTER = TURN / 4;
    /** Value of one in the table. */
    public static final int ONE = 16_384;
    /** The table. */
    private static final int[] TABLE = new int[TURN];

    static
    {
        for (int i = 0; i < TURN; i++)
        {
            TABLE[i] = (int) (ONE * StrictMath.sin(2.0 * StrictMath.PI * i / TURN));
        }
    }

    /**
     * Get an entry of the table.
     * 
     * @param index The entry, any value: taken modulo {@value #TURN}.
     * @return The sine, {@value #ONE} for one.
     */
    public static int get(int index)
    {
        return TABLE[Math.floorMod(index, TURN)];
    }

    /**
     * Private constructor.
     */
    private Sine()
    {
        throw new UnsupportedOperationException();
    }
}
