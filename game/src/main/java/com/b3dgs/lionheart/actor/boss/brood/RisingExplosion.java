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
package com.b3dgs.lionheart.actor.boss.brood;

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorAnimation;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 53: an explosion of the death of the boss (docs/reference/specs/bosses.md, "Objects of boss 1", "Death of boss
 * 1"): it rises by {@value #RISE} pixel per step and is erased at the end of its pictures. The boss chooses one of its
 * two sizes, the parts of its chunk {@code move}: 0 small, 1 big.
 */
public final class RisingExplosion implements ActorBehaviour
{
    /** Rise per step, pixels. */
    public static final int RISE = 1;

    /**
     * Create the behaviour.
     */
    public RisingExplosion()
    {
        super();
    }

    /**
     * Choose the size.
     * 
     * @param actor The trait of the explosion.
     * @param big {@code true} for the big one.
     */
    static void setSize(Actor actor, boolean big)
    {
        actor.getAnimation().start(Chunks.MOVE, big ? 1 : 0);
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(0);
        actor.getAnimation().start(Chunks.MOVE);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (actor.getAnimation().advance() == ActorAnimation.END)
        {
            actors.erase(id);
            return;
        }
        actor.setMotion(0.0, Scale.toMeters(RISE));
    }
}
