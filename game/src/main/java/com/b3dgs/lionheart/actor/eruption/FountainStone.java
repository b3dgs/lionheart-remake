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
package com.b3dgs.lionheart.actor.eruption;

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;

/**
 * Type 50: a stone carried by the column of a fountain, to stand on (docs/reference/specs/objects-swamp-tower.md, "Type
 * 50: stone on a fountain"). It cannot be hit and hurts nobody. Above the column it falls with no limit of speed;
 * under it, it is put on it at once. Its stored speed keeps the one of the column, so it flies on when the column stops
 * and falls back.
 */
public final class FountainStone implements ActorBehaviour
{
    /** Height of the stone over the line of the column, pixels ({@code line - 16}). */
    static final int HEIGHT = 16;
    /** Gravity, 16.16 per step. */
    static final int GRAVITY = 6144;

    /** The line of the column, whole pixels downwards, written by the fountain. */
    private int line;
    /** Its top, 16.16 pixels downwards. */
    private int top;
    /** The stored speed, 16.16, positive up ({@code v}). */
    private int speed;
    /** {@code true} while it falls. */
    private boolean falling;

    /**
     * Create the behaviour.
     */
    public FountainStone()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.WALKABLE);
        actor.setHitPoints(Actor.CANNOT_BE_HIT);
        actor.getAnimation().start(Chunks.MOVE);
        top = ActorUnits.y(actors.getTransformable(id).getY()) * ActorUnits.ONE;
        line = (top >> Short.SIZE) + HEIGHT;
        speed = 0;
        falling = false;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().advance();
        final int d = (short) (line - HEIGHT - (top >> Short.SIZE));
        final int next;
        if (d < 0)
        {
            next = ((top >> Short.SIZE) + d) * ActorUnits.ONE;
            if (falling)
            {
                speed = 0;
                falling = false;
            }
            else
            {
                speed = -d * ActorUnits.ONE;
            }
        }
        else if (speed == 0 && d == 0)
        {
            next = top;
        }
        else
        {
            speed -= GRAVITY;
            falling = true;
            next = top - speed;
        }
        actor.setMotion(0.0, ActorUnits.down(next - top));
        top = next;
    }

    /**
     * Set the line of the column, each step of the fountain.
     *
     * @param line The line, whole pixels downwards.
     */
    public void setLine(int line)
    {
        this.line = line;
    }

    /**
     * Get the stored speed.
     *
     * @return The speed, 16.16, positive up.
     */
    public int getSpeed()
    {
        return speed;
    }

    /**
     * Tell if it falls.
     *
     * @return {@code true} while it falls.
     */
    public boolean isFalling()
    {
        return falling;
    }
}
