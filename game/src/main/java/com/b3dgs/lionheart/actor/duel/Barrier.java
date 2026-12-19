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
package com.b3dgs.lionheart.actor.duel;

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 42: the post that closes the way behind the duelist (docs/reference/specs/objects-swamp-tower.md, "Type 42:
 * post"). It stops the hero at its sides. When the duelist dies it goes down into the ground, one pixel per step, and
 * disappears after 81 steps. It is drawn only above its position, which is the line of the ground.
 */
public final class Barrier implements ActorBehaviour
{
    /** Height out of the ground at the start, pixels ({@code out} = 80). */
    static final int OUT = 80;

    /** Height out of the ground, pixels. */
    private int height;
    /** {@code true} once the duelist is dead. */
    private boolean lowering;

    /**
     * Create the behaviour.
     */
    public Barrier()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.BLOCKING);
        actor.setHitPoints(Actor.CANNOT_BE_HIT);
        actor.getAnimation().start(Chunks.STAR);
        height = OUT;
        actor.setClip(actors.getTransformable(id).getY());
        actor.setOffset(0.0, Scale.toMeters(height));
    }

    @Override
    public boolean isSolid()
    {
        // The post blocks the way behind the duelist ("Type 42: post").
        return true;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (lowering)
        {
            height--;
            if (height < 0)
            {
                actors.erase(id);
                return;
            }
        }
        actor.setOffset(0.0, Scale.toMeters(height));
    }

    /**
     * Go down: the duelist is dead.
     */
    void lower()
    {
        lowering = true;
    }

    /**
     * Tell if it goes down.
     *
     * @return {@code true} once the duelist is dead.
     */
    public boolean isLowering()
    {
        return lowering;
    }

    /**
     * Get the height out of the ground.
     *
     * @return The height, pixels.
     */
    public int getOut()
    {
        return height;
    }
}
