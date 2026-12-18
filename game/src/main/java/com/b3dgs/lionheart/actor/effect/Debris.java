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
package com.b3dgs.lionheart.actor.effect;

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 16: a destroyed part, the debris thrown by a part to destroy (docs/reference/specs/objects-common.md, "Type 16:
 * destroyed part"). No contact. It flies 2 pixels per step to its side, slowing down, falls, and is removed after a
 * random life of 16 to 31 steps.
 * 
 * <p>
 * Parameter 1 of its record: 0 to the right, any other to the left.
 */
public final class Debris implements ActorBehaviour
{
    /** Shortest life, steps (objects-common.md, "Type 16", initialisation: random 0 to 15, + 16). */
    public static final int LIFE_MIN = 16;
    /** Number of lives drawn. */
    public static final int LIFE_RANGE = 16;
    /** Horizontal speed at the start, 2 pixels per step. */
    private static final double SPEED_X = Scale.toMeters(2.0);
    /** Lowest upward speed at the start, -2 pixels per step (random -2 to 1). */
    private static final int RISE_LOWEST = -2;
    /** Number of upward speeds drawn. */
    private static final int RISE_RANGE = 4;
    /** Slowing of the horizontal speed per step, 0.125 pixel ({@code $2000}). */
    private static final double SLOWING = Scale.toMeters(0.125);
    /** Fall per step, 0.1875 pixel ({@code $3000}). */
    private static final double FALL = Scale.toMeters(0.1875);

    /** Steps of life left. */
    private int life;
    /** Horizontal speed, meters per step, to the right. */
    private double speedX;
    /** Vertical speed, meters per step, upwards. */
    private double speedY;

    /**
     * Create the behaviour.
     */
    public Debris()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().start(Chunks.STAR);
        life = actors.getRandom().nextInt(LIFE_RANGE) + LIFE_MIN;
        speedX = actor.getRecord().getParam(1) != 0 ? -SPEED_X : SPEED_X;
        speedY = Scale.toMeters((double) actors.getRandom().nextInt(RISE_RANGE) + RISE_LOWEST);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().advance();
        if (speedX > 0.0)
        {
            speedX = Math.max(0.0, speedX - SLOWING);
        }
        else
        {
            speedX = Math.min(0.0, speedX + SLOWING);
        }
        speedY -= FALL;
        life--;
        if (life == 0)
        {
            actors.erase(id);
        }
        else
        {
            actor.setMotion(speedX, speedY);
        }
    }

    /**
     * Get the steps of life left.
     * 
     * @return The steps.
     */
    public int getLife()
    {
        return life;
    }
}
