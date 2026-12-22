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
package com.b3dgs.lionheart.actor.gunner;

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorAnimation;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;

/**
 * Type 74: the harmless dust of the laser (docs/reference/specs/objects-castle-flight.md, "74 LaserDust"): it moves by
 * (-4, -1) pixels by step and is removed at the end of its animation, 20 steps. Only a fast processor makes it.
 */
public final class LaserDust implements ActorBehaviour
{
    /** Speed x, 16.16, to the right: 4 to the left. */
    static final int SPEED_X = -4 * ActorUnits.ONE;
    /** Speed y, 16.16, down: 1 up. */
    static final int SPEED_Y = -ActorUnits.ONE;

    /**
     * Create the behaviour.
     */
    public LaserDust()
    {
        super();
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
        }
        else
        {
            actor.setMotion(ActorUnits.right(SPEED_X), ActorUnits.down(SPEED_Y));
        }
    }
}
