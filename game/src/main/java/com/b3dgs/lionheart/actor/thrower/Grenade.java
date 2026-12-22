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
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.Placed;

/**
 * Type 100, {@code Granate}: a grenade of the thrower of type 99 (docs/reference/specs/objects-castle-flight.md, "100
 * Granate"). Parameter 1: the height where it explodes, pixels, y downwards. It starts at {@value #START} pixels by
 * step down; each step its speed grows by 0.09375; once its y reaches the height, a blast (its value
 * {@value #BLAST_ENEMY}) at (x - 6, y - 10) and the effect {@value Actors#SOUND_EXPLOSION}, always heard, end it; else
 * it moves by its speed down and 1 pixel to the left. It does not hurt itself.
 */
public final class Grenade implements ActorBehaviour
{
    /** Name of the value of the type file: the object of the set of its blast. */
    public static final String BLAST_ENEMY = "blastEnemy";
    /** Speed at the start, pixels by step, down. */
    static final int START = 2;
    /** Speed added by step, 16.16: 0.09375 pixel. */
    static final int GRAVITY = 0x1800;
    /** Place of the blast, pixels. */
    static final int BLAST_X = -6;
    /** Place of the blast, pixels. */
    static final int BLAST_Y = -10;
    /** Parameter of the height. */
    private static final int PARAM_HEIGHT = 1;

    /** Speed down, 16.16. */
    private int speed;
    /** The height where it explodes, pixels, downwards. */
    private int height;

    /**
     * Create the behaviour.
     */
    public Grenade()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(0);
        actor.getAnimation().start(Chunks.MOVE);
        speed = START * ActorUnits.ONE;
        final Placed placed = actor.getRecord();
        height = placed.getParamCount() >= PARAM_HEIGHT ? placed.getParam(PARAM_HEIGHT) : Integer.MIN_VALUE;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        speed += GRAVITY;
        final Transformable transformable = actors.getTransformable(id);
        final int y = ActorUnits.y(transformable.getY());
        if (y >= height)
        {
            final ActorKind kind = ActorUnits.getKind(actors, actor, BLAST_ENEMY);
            if (kind != null)
            {
                ActorUnits.launch(actors,
                             kind,
                             ActorUnits.x(transformable.getX()) + BLAST_X,
                             y + BLAST_Y,
                             Placed.LARGE_WINDOW);
            }
            actors.soundAlways(id, Actors.SOUND_EXPLOSION);
            actors.erase(id);
            return;
        }
        actor.setMotion(ActorUnits.right(-ActorUnits.ONE), ActorUnits.down(speed));
    }

    /**
     * Get the speed.
     *
     * @return The speed, 16.16, down.
     */
    public int getSpeed()
    {
        return speed;
    }
}
