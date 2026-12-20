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
 * The random numbers of the programs of the cinematics (specs/cinematics.md 1.2, {@code x_1_int 0265E},
 * {@code x_1_ext 01832}): product = seed x $D117, unsigned on 32 bits; the new seed is the low word of the product;
 * the result is (product &gt;&gt; 8) and $7FFF. The same seed gives the same numbers at each run.
 */
final class ProgramRandom
{
    /** Factor of the seed. */
    private static final long FACTOR = 0xD117L;
    /** Mask of 32 bits. */
    private static final long LONG_WORD = 0xFFFF_FFFFL;
    /** Mask of a word. */
    private static final long WORD = 0xFFFFL;
    /** Shift of the result. */
    private static final int SHIFT = 8;
    /** Mask of the result. */
    private static final long RESULT = 0x7FFFL;

    /** The seed, a word. */
    private long seed;

    /**
     * Create the generator.
     * 
     * @param seed The first seed, a word.
     */
    ProgramRandom(int seed)
    {
        super();

        this.seed = seed & WORD;
    }

    /**
     * Get the next number.
     * 
     * @return The number, from 0 to $7FFF.
     */
    int next()
    {
        final long product = seed * FACTOR & LONG_WORD;
        seed = product & WORD;
        return (int) (product >> SHIFT & RESULT);
    }
}
