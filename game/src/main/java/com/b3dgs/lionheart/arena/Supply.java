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
package com.b3dgs.lionheart.arena;

import com.b3dgs.lionengine.ecs.GameSystem;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.core.Slots;

/**
 * The supply of an arena in a play (docs/remake/versus.md, "Potion"): it counts the steps without an object of its
 * type, and creates one after {@link SupplyFile#every()} of them, even in sight, at a place drawn from the random
 * source of the play. One lies at most: the count starts again once it is taken.
 */
public final class Supply implements GameSystem
{
    /** Slot of the supply: just after the waves. */
    public static final int SLOT = Slots.SPAWN + 200;

    /** The supply. */
    private final SupplyFile file;
    /** The actors. */
    private final Actors actors;
    /** The steps without an object. */
    private int steps;

    /**
     * Create the supply of a play.
     * 
     * @param file The supply.
     * @param actors The actors of the play.
     */
    public Supply(SupplyFile file, Actors actors)
    {
        super();

        this.file = file;
        this.actors = actors;
    }

    @Override
    public void update(double stepSeconds)
    {
        if (isLying())
        {
            steps = 0;
            return;
        }
        steps++;
        if (steps >= file.every())
        {
            steps = 0;
            final double left = actors.getRandom().nextDouble(file.left(), file.right());
            actors.getSpawn().generate(file.object().movedTo(left), true);
        }
    }

    /**
     * Tell if an object of the supply is in the arena.
     * 
     * @return {@code true} if one lives.
     */
    private boolean isLying()
    {
        boolean found = false;
        for (int i = 0; i < actors.getCount() && !found; i++)
        {
            final long id = actors.getOrdered(i);
            found = actors.exists(id) && actors.get(id).getType() == file.object().getType();
        }
        return found;
    }
}
