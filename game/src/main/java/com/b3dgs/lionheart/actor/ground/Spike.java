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
package com.b3dgs.lionheart.actor.ground;

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 17: a spike that comes out of the ground in two moves, peeps, rises, waits, then sinks slowly
 * (docs/reference/specs/objects-swamp-tower.md, "Type 17: spike"). It hurts from 12 pixels on the way up, and on the
 * way down until half of its height. It cannot be hit and has no end. It is drawn only above the line {@code y} of its
 * record, the top of its area ({@link Actor#getClip()}).
 * 
 * <p>
 * Parameter 1: the pause when down, steps; 2: the pause when up, steps. Value of the type file: {@code peepSound}, the
 * effect when it starts to rise again after peeping, none without it. The owner has it in every world
 * (docs/remake/sound.md, "The spikes"), the reference in world 1 only.
 */
public final class Spike implements ActorBehaviour
{
    /** Name of the value of the type file: the effect after peeping. */
    public static final String PEEP_SOUND = "peepSound";
    /** Rise per step, pixels. */
    public static final int RISE = 4;
    /** Fall per step, pixels. */
    public static final int FALL = 1;
    /** Height where it peeps, pixels. */
    public static final int PEEP = 8;
    /** Steps it peeps. */
    public static final int PEEP_STEPS = 33;
    /** Rounding of the top: a multiple of 4 pixels. */
    private static final int ROUND = 4;

    /** Height of its full rise, pixels: the height of its area. */
    private int top;
    /** Height out of the ground, pixels. */
    private int pos;
    /** {@code true} while it goes up. */
    private boolean up;
    /** Steps before the next move. */
    private int counter;
    /** {@code true} while it peeps. */
    private boolean peeping;

    /**
     * Create the behaviour.
     */
    public Spike()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().start(Chunks.STAR);
        actor.setBits(0);
        actor.setClip(actor.getRecord().getTop());
        top = ActorUnits.x(actor.getRecord().getHeight()) / ROUND * ROUND;
        pos = 0;
        up = true;
        counter = 1;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().advance();
        counter--;
        if (counter > 0)
        {
            return;
        }
        if (counter == 0 && peeping)
        {
            peeping = false;
            final int sound = actor.getKind().getInt(PEEP_SOUND, -1);
            if (sound >= 0)
            {
                actors.sound(id, sound);
            }
        }
        if (up)
        {
            rise(actor);
        }
        else
        {
            sink(actor);
        }
    }

    /**
     * Go up by 4 pixels (point 3).
     * 
     * @param actor Its trait.
     */
    private void rise(Actor actor)
    {
        pos += RISE;
        if (pos == PEEP)
        {
            counter = PEEP_STEPS;
            peeping = true;
        }
        else if (pos > PEEP)
        {
            actor.setBits(Actor.CHECKING | Actor.DAMAGING);
        }
        if (pos == top)
        {
            up = false;
            counter = actor.getRecord().getParam(2);
        }
        actor.setMotion(0.0, Scale.toMeters(RISE));
    }

    /**
     * Go down by 1 pixel (point 4).
     * 
     * @param actor Its trait.
     */
    private void sink(Actor actor)
    {
        if (pos <= top / 2)
        {
            actor.setBits(0);
        }
        pos -= FALL;
        if (pos == 0)
        {
            up = true;
            counter = actor.getRecord().getParam(1);
        }
        actor.setMotion(0.0, -Scale.toMeters(FALL));
    }

    /**
     * Get the height out of the ground.
     * 
     * @return The height, pixels.
     */
    int getPos()
    {
        return pos;
    }
}
