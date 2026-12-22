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
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.HitCheck;
import com.b3dgs.lionheart.actor.Placed;

/**
 * Type 75: a flyer of the ship made by the generators, that speeds up across and descends (docs/reference/specs/
 * objects-castle-flight.md, "75 ShipFlugi"). Hit rule A; its contact hurts.
 *
 * <p>
 * Parameter 1: the speed in 1/16, positive to the left (below 0 the first animation, else the second); 2: the descent,
 * pixels.
 */
public final class DivingFlyer implements ActorBehaviour
{
    /** Change of the speed by step, 16.16: 0.125. */
    static final int ACCELERATION = 0x2000;
    /** Descent by step, 16.16: 2 pixels. */
    static final int DESCENT = 2 * ActorUnits.ONE;
    /** Factor of a speed in 1/16 into 16.16. */
    static final int SIXTEENTH = 4096;
    /** Parameter of the speed. */
    private static final int PARAM_SPEED = 1;
    /** Parameter of the descent. */
    private static final int PARAM_DESCENT = 2;

    /** The reaction to the strokes. */
    private final HitCheck hits = new HitCheck();
    /** Speed, 16.16, positive to the left. */
    private int speed;
    /** {@code true} once the speed reached its target. */
    private boolean reached;
    /** Steps of the descent left. */
    private int descentSteps;

    /**
     * Create the behaviour.
     */
    public DivingFlyer()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.HITABLE | Actor.DAMAGING);
        final Placed placed = actor.getRecord();
        actor.getAnimation().start(Chunks.MOVE, placed.getParam(PARAM_SPEED) < 0 ? 0 : 1);
        descentSteps = placed.getParam(PARAM_DESCENT) / 2 + 1;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().advance();
        if (!hits.check(actors, id, actor, HitCheck.FALLS))
        {
            final int target = actor.getRecord().getParam(PARAM_SPEED) * SIXTEENTH;
            if (!reached)
            {
                speed += target < speed ? -ACCELERATION : ACCELERATION;
                reached = target < 0 ? speed <= target : speed >= target;
            }
            int down = 0;
            if (descentSteps > 0)
            {
                descentSteps--;
                down = DESCENT;
            }
            actor.setMotion(ActorUnits.right(-speed), ActorUnits.down(down));
        }
    }

    /**
     * Get the speed.
     *
     * @return The speed, 16.16, positive to the left.
     */
    public int getSpeed()
    {
        return speed;
    }
}
