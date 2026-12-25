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
package com.b3dgs.lionheart.actor.device;

import java.util.Arrays;

/**
 * The parts to destroy kept by the destroy generators of a play ({@code privateBits} and {@code destroyFlag},
 * docs/reference/specs/objects-common.md, "Type 14: destroy generator"): the parts, and the step in which a generator
 * already worked.
 */
final class Parts
{
    /** Parts ready at the start (a size of the remake). */
    private static final int CAPACITY = 32;

    /** The parts, the first {@link #count}. */
    private long[] ids = new long[CAPACITY];
    /** Number of parts. */
    private int count;
    /** Last step in which a generator worked. */
    private long worked = -1L;

    /**
     * Create the parts of a play.
     */
    Parts()
    {
        super();
    }

    /**
     * Claim the work of the step: only the first generator works.
     * 
     * @param step The number of the step.
     * @return {@code true} for the first claim of the step.
     */
    boolean claim(long step)
    {
        final boolean first = worked != step;
        worked = step;
        return first;
    }

    /**
     * Add a part.
     * 
     * @param id The part.
     */
    void add(long id)
    {
        if (count == ids.length)
        {
            ids = Arrays.copyOf(ids, count * 2);
        }
        ids[count] = id;
        count++;
    }

    /**
     * Remove a part.
     * 
     * @param index The index of the part.
     */
    void removeAt(int index)
    {
        System.arraycopy(ids, index + 1, ids, index, count - index - 1);
        count--;
    }

    /**
     * Get the number of parts.
     * 
     * @return The number.
     */
    int size()
    {
        return count;
    }

    /**
     * Get a part.
     * 
     * @param index The index.
     * @return The part.
     */
    long get(int index)
    {
        return ids[index];
    }
}
