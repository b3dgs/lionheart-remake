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
package com.b3dgs.lionheart.actor.boss;

import com.b3dgs.lionheart.actor.Actors;

/**
 * The repeatable generator of the bosses ({@code get_random}, docs/reference/specs/bosses.md, "Constants and tables"):
 * p = seed x 53527, unsigned, 32 bits; the seed becomes the low 16 bits of p; the result is (p &gt;&gt; 8) and 32767.
 * The seed is {@value #SEED} at the start, one generator per play (the original has one per program).
 */
public final class BossRandom
{
    /** Seed at the start ({@code old_random}, bosses.md, "Shared"). */
    public static final int SEED = 17;
    /** Factor of the generator. */
    private static final long FACTOR = 53527L;
    /** Mask of 32 bits. */
    private static final long WORD = 0xFFFF_FFFFL;
    /** Mask of the low 16 bits. */
    private static final int HALF = 0xFFFF;
    /** Shift of the result. */
    private static final int SHIFT = 8;
    /** Mask of the result. */
    private static final int RESULT = 32767;

    /**
     * Get the generator of a play.
     * 
     * @param actors The actors of the play.
     * @return The generator, seeded with {@value #SEED} at the first call.
     */
    public static BossRandom get(Actors actors)
    {
        return actors.getShared(BossRandom.class, BossRandom::new);
    }

    /** The state, 16 bits. */
    private int state = SEED;

    /**
     * Create the generator.
     */
    public BossRandom()
    {
        super();
    }

    /**
     * Set the state.
     * 
     * @param state The state, 16 bits.
     */
    public void reseed(int state)
    {
        this.state = state & HALF;
    }

    /**
     * Get the next number.
     * 
     * @return The number, 0 to 32767.
     */
    public int next()
    {
        final long product = state * FACTOR & WORD;
        state = (int) (product & HALF);
        return (int) (product >>> SHIFT) & RESULT;
    }
}
