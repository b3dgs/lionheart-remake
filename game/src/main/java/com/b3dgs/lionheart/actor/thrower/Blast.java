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

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorAnimation;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.shooter.ShotField;

/**
 * Type 70: an explosion that hurts (docs/reference/specs/objects-castle-flight.md, "70 FBExplo"), made by the barrels,
 * the balls of the ride and the grenades. It hurts for 20 steps (its steps 2 to 20, as an object is not tested before
 * its second step), then loses its bits; it is removed at the end of its animation. It drifts by {@code forceX - 2}
 * pixels by step.
 *
 * <p>
 * Value of the type file: {@code drift} the pixels subtracted from the forced scrolling, 2 by default (4 in world 6).
 */
public final class Blast implements ActorBehaviour
{
    /** Name of the value of the type file: the pixels subtracted from the forced scrolling. */
    public static final String DRIFT = "drift";
    /** Steps of the counter at the start. */
    static final int HURTS = 20;
    /** Drift by default, pixels. */
    private static final int DRIFT_DEFAULT = 2;

    /** Steps before it stops hurting, below 0 when over. */
    private int counter;

    /**
     * Create the behaviour.
     */
    public Blast()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.DAMAGING);
        actor.getAnimation().start(Chunks.MOVE);
        counter = HURTS;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        counter--;
        if (counter < 0)
        {
            actor.setBits(0);
        }
        if (actor.getAnimation().advance() == ActorAnimation.END)
        {
            actors.erase(id);
        }
        else
        {
            final int drift = actor.getKind().getInt(DRIFT, DRIFT_DEFAULT) * ActorUnits.ONE;
            actor.setMotion(ActorUnits.right(ShotField.get(actors).getForceX() - drift), 0.0);
        }
    }

    /**
     * Get the counter.
     *
     * @return The steps before it stops hurting, below 0 when over.
     */
    public int getCounter()
    {
        return counter;
    }
}
