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
import com.b3dgs.lionheart.core.OriginalRandom;

/**
 * The seed of the {@link OriginalRandom} of the bosses (docs/reference/specs/bosses.md, "Constants and tables"):
 * {@value #SEED} at the start, one generator per play (the original has one per program).
 */
public final class BossRandom
{
    /** Seed at the start ({@code old_random}, bosses.md, "Shared"). */
    public static final int SEED = 17;

    /**
     * Get the generator of a play.
     * 
     * @param actors The actors of the play.
     * @return The generator, seeded with {@value #SEED} at the first call.
     */
    public static OriginalRandom get(Actors actors)
    {
        return actors.getShared(OriginalRandom.class, BossRandom::create);
    }

    /**
     * Create a generator of a boss, apart from the one of the play.
     * 
     * @return The generator, seeded with {@value #SEED}.
     */
    public static OriginalRandom create()
    {
        return new OriginalRandom(SEED);
    }

    /**
     * No instance.
     */
    private BossRandom()
    {
        throw new UnsupportedOperationException();
    }
}
