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
package com.b3dgs.lionheart.actor.scroller;

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorAnimation;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.Placed;

/**
 * Type 96, {@code BadExplo}: an explosion of the mine of type 95 that waits, then plays
 * (docs/reference/specs/objects-castle-flight.md, "96 BadExplo"). Parameter 1: the delay. Each step the delay loses 1;
 * while it is above 0 it waits; at 0 the effect {@value Actors#SOUND_EXPLOSION} if visible; from then on its animation
 * advances and it is removed at the end. It does not move and hurts from its creation on, also during the delay.
 */
public final class DelayedExplosion implements ActorBehaviour
{
    /** Parameter of the delay. */
    private static final int PARAM_DELAY = 1;

    /** The delay left. */
    private int delay;

    /**
     * Create the behaviour.
     */
    public DelayedExplosion()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.DAMAGING);
        actor.getAnimation().start(Chunks.MOVE);
        final Placed placed = actor.getRecord();
        delay = placed.getParamCount() >= PARAM_DELAY ? placed.getParam(PARAM_DELAY) : 0;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        delay--;
        if (delay > 0)
        {
            return;
        }
        if (delay == 0)
        {
            actors.sound(id, Actors.SOUND_EXPLOSION);
        }
        if (actor.getAnimation().advance() == ActorAnimation.END)
        {
            actors.erase(id);
        }
    }

    /**
     * Get the delay left.
     *
     * @return The delay, 0 or less once playing.
     */
    public int getDelay()
    {
        return delay;
    }
}
