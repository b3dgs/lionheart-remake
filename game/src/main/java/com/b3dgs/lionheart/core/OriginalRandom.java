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
 * The generator of the original: p = seed x 53527 ($D117), unsigned, 32 bits; the seed becomes the low 16 bits of p;
 * the result is (p &gt;&gt; 8) and 32767 (docs/reference/specs/game-loop.md, "All uses"). The bosses use it
 * (docs/reference/specs/bosses.md, "Constants and tables"), the programs of the cinematics too
 * (docs/reference/specs/cinematics.md, "1.2 Random numbers"), each with its own seed. The same seed gives the same
 * numbers at each run.
 */
public final class OriginalRandom
{
    /** Factor of the seed. */
    private static final long FACTOR = 0xD117L;
    /** Mask of 32 bits. */
    private static final long LONG_WORD = 0xFFFF_FFFFL;
    /** Mask of a word. */
    private static final int WORD = 0xFFFF;
    /** Shift of the result. */
    private static final int SHIFT = 8;
    /** Mask of the result. */
    private static final int RESULT = 0x7FFF;

    /** The seed, a word. */
    private int seed;

    /**
     * Create the generator.
     * 
     * @param seed The first seed, its low 16 bits.
     */
    public OriginalRandom(int seed)
    {
        super();

        reseed(seed);
    }

    /**
     * Set the seed.
     * 
     * @param seed The seed, its low 16 bits.
     */
    public void reseed(int seed)
    {
        this.seed = seed & WORD;
    }

    /**
     * Get the next number.
     * 
     * @return The number, from 0 to $7FFF.
     */
    public int next()
    {
        final long product = seed * FACTOR & LONG_WORD;
        seed = (int) (product & WORD);
        return (int) (product >>> SHIFT) & RESULT;
    }
}
