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

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.RandomSource;

/**
 * Chooses the blocks of a level by its seed, from the left to the right: each one at random among those that fit the
 * one before, that are not one of the last chosen and that keep the ground of the level between two heights. The same
 * seed gives the same blocks on every machine (the generator of the engine).
 */
public final class BlockChooser
{
    /** Fewest blocks of a level. */
    public static final int MIN_BLOCKS = 10;
    /** Most blocks of a level. */
    public static final int MAX_BLOCKS = 14;
    /** Blocks chosen before a block that differ from it. */
    static final int DIFFERENT = 6;
    /** Rows of the ground of a seam from the lowest to the highest a level can have. */
    static final int HEIGHTS = 26;
    /** Rows of the ground of the start over the lowest a seam can have. */
    static final int START_HEIGHT = 12;

    /** The blocks. */
    private final BlockSet blocks;

    /**
     * Create the chooser.
     * 
     * @param blocks The blocks.
     */
    public BlockChooser(BlockSet blocks)
    {
        super();

        this.blocks = blocks;
    }

    /**
     * Choose the blocks of a level.
     * 
     * @param seed The seed of the level.
     * @return The names of the blocks, from the left to the right.
     * @throws IllegalStateException If no block can follow the one before.
     */
    public List<String> choose(long seed)
    {
        final RandomSource random = new RandomSource(seed);
        final int count = MIN_BLOCKS + random.nextInt(MAX_BLOCKS - MIN_BLOCKS + 1);
        final List<String> chosen = new ArrayList<>();
        int height = START_HEIGHT;
        while (chosen.size() < count)
        {
            final List<String> next = getNext(chosen, height);
            if (next.isEmpty())
            {
                throw new IllegalStateException("No block after " + chosen);
            }
            final String name = next.get(random.nextInt(next.size()));
            chosen.add(name);
            height += blocks.getPlace(name).getRise();
        }
        return chosen;
    }

    /**
     * Get the blocks that can come next.
     * 
     * @param chosen The blocks chosen.
     * @param height The rows of the ground over the lowest a seam can have.
     * @return The names, in the order of the file.
     */
    private List<String> getNext(List<String> chosen, int height)
    {
        final String last = chosen.isEmpty() ? BlockSet.START : chosen.get(chosen.size() - 1);
        final List<String> recent = chosen.subList(Math.max(0, chosen.size() - DIFFERENT), chosen.size());
        final List<String> next = new ArrayList<>();
        for (final String name : blocks.getNames())
        {
            final int after = height + blocks.getPlace(name).getRise();
            if (after >= 0 && after <= HEIGHTS && !recent.contains(name) && blocks.fits(last, name))
            {
                next.add(name);
            }
        }
        return next;
    }
}
