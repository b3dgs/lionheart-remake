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
package com.b3dgs.lionheart.random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

/**
 * Test {@link BlockChooser}: the blocks of a seed.
 */
final class BlockChooserTest
{
    /** The blocks of the game. */
    private static final BlockSet BLOCKS = new RandomStage(BlockRoutes.RESOURCES, BlockRoutes.STAGE).getBlocks();
    /** The chooser under test. */
    private final BlockChooser chooser = new BlockChooser(BLOCKS);

    /**
     * Test that a seed gives the same blocks each time, on every machine: the ones written here.
     */
    @Test
    void testSameSeed()
    {
        assertEquals(chooser.choose(7), chooser.choose(7));
        assertEquals(List.of("valley",
                             "flat-creepers",
                             "spikes-row",
                             "chasm-rope",
                             "slope-down-spire",
                             "spikes-pairs",
                             "hole-3",
                             "slope-up-palms",
                             "slope-down",
                             "flat-creepers",
                             "flat-stones",
                             "flat-dip",
                             "pit-rope-short"), chooser.choose(0));
    }

    /**
     * Test the rules over the seeds proven: 10 to 14 blocks, none twice in 7 in a row, the ground of each seam between
     * the lowest and the highest, each block after one that it fits, every count and every block met.
     */
    @Test
    void testRules()
    {
        final Set<String> met = new HashSet<>();
        final Set<Integer> counts = new HashSet<>();
        for (int seed = 0; seed < SeedRun.SEEDS; seed++)
        {
            final List<String> names = chooser.choose(seed);
            counts.add(Integer.valueOf(names.size()));
            met.addAll(names);
            int height = BlockChooser.START_HEIGHT;
            String last = BlockSet.START;
            for (int i = 0; i < names.size(); i++)
            {
                final String name = names.get(i);
                height += BLOCKS.getPlace(name).getRise();
                assertTrue(height >= 0 && height <= BlockChooser.HEIGHTS, () -> names.toString());
                assertTrue(BLOCKS.fits(last, name));
                assertFalse(names.subList(Math.max(0, i - BlockChooser.DIFFERENT), i).contains(name), () -> names.toString());
                last = name;
            }
        }
        assertEquals(Set.of(10, 11, 12, 13, 14), counts);
        assertEquals(new HashSet<>(BLOCKS.getNames()), met);
        assertEquals(27, met.size());
    }
}
