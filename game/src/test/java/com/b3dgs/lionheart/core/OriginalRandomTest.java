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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Test {@link OriginalRandom}: the numbers of the generator of the original.
 */
final class OriginalRandomTest
{
    /**
     * Test the numbers from the seed of the bosses (17) and from the greatest seed of a word.
     */
    @Test
    void testSequences()
    {
        assertArrayEquals(new int[]
        {
            3554, 1169, 2298, 31283, 20378
        }, draw(new OriginalRandom(17)));
        assertArrayEquals(new int[]
        {
            5678, 20591, 27693, 9182, 2069
        }, draw(new OriginalRandom(0xFFFF)));
    }

    /**
     * Test the seed: only its low 16 bits count, 0 stays 0 as a cinematic without a seed, a new seed starts again.
     */
    @Test
    void testSeed()
    {
        final OriginalRandom random = new OriginalRandom(0);
        assertEquals(0, random.next());
        assertEquals(0, random.next());
        random.reseed(0x10011);
        assertArrayEquals(draw(new OriginalRandom(17)), draw(random));
    }

    /**
     * Draw the next numbers.
     * 
     * @param random The generator.
     * @return The first numbers.
     */
    private static int[] draw(OriginalRandom random)
    {
        final int[] numbers = new int[5];
        for (int i = 0; i < numbers.length; i++)
        {
            numbers[i] = random.next();
        }
        return numbers;
    }
}
