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
package com.b3dgs.lionheart.actor.thrower;

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 67: the stone of the catapult (docs/reference/specs/objects-castle-flight.md, "67 KataStone"). It can be stood
 * on and carries the hero; its contact does not hurt and it cannot be hit. It waits until its catapult frees it, stays
 * a step more behind the arm that rises (recording of 5_e of the owner, 209.5 s), then flies up through everything and
 * falls until the ground, where it explodes.
 */
public final class CatapultStone implements ActorBehaviour
{
    /** Gravity, 16.16 by step: 0.125. */
    static final int GRAVITY = 0x2000;
    /** Highest speed of the fall, 16.16: 6 pixels. */
    static final int FALL_LIMIT = 6 * ActorUnits.ONE;
    /** Column of the search of the ground, pixels ({@code x + 16}). */
    static final int SCAN_X = 16;
    /** Bottom of the stone, pixels ({@code y + 32}). */
    static final int BOTTOM = 32;

    /** {@code true} once freed. */
    private boolean free;
    /** {@code true} in the step where its catapult frees it. */
    private boolean held;
    /** Speed x, 16.16, to the right. */
    private int speedX;
    /** Speed y, 16.16, down. */
    private int speedY;

    /**
     * Create the behaviour.
     */
    public CatapultStone()
    {
        super();
    }

    /**
     * Free the stone with a speed.
     *
     * @param speedX The speed x, 16.16, to the right.
     * @param speedY The speed y, 16.16, down.
     */
    void free(int speedX, int speedY)
    {
        free = true;
        held = true;
        this.speedX = speedX;
        this.speedY = speedY;
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.WALKABLE);
        actor.getAnimation().start(Chunks.MOVE);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (held)
        {
            held = false;
        }
        else if (free)
        {
            final Transformable transformable = actors.getTransformable(id);
            boolean lands = false;
            if (speedY >= 0)
            {
                final double ground = ActorUnits.ground(actors,
                                                   transformable.getX() + Scale.toMeters(SCAN_X),
                                                   transformable.getY() - Scale.toMeters(ActorUnits.SCAN_START),
                                                   ActorUnits.SCAN_CELLS);
                lands = !Double.isNaN(ground) && ActorUnits.y(transformable.getY()) + BOTTOM >= ActorUnits.y(ground);
            }
            if (lands)
            {
                actors.explode(id);
            }
            else
            {
                speedY = Math.min(FALL_LIMIT, speedY + GRAVITY);
                actor.setMotion(ActorUnits.right(speedX), ActorUnits.down(speedY));
            }
        }
    }

    /**
     * Tell whether the stone is free.
     *
     * @return {@code true} once its catapult threw it.
     */
    boolean isFree()
    {
        return free;
    }
}
