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
import com.b3dgs.lionheart.actor.HitCheck;
import com.b3dgs.lionheart.actor.Placed;

/**
 * Type 68: the barrel thrower of the ship (docs/reference/specs/objects-castle-flight.md, "68 FasslSepp"). Hit rule A;
 * its contact does not hurt. The first throw begins in its first step; the barrel comes 44 steps after a throw began,
 * then the next throw begins after the pause: one barrel every pause + 44 steps.
 *
 * <p>
 * Parameter 1: the pause. Value of the type file: {@code barrelEnemy} the object of the set of a barrel.
 */
public final class BarrelThrower implements ActorBehaviour
{
    /** Name of the value of the type file: the object of the set of a barrel. */
    public static final String BARREL_ENEMY = "barrelEnemy";
    /** Steps of a throw, from its start to the barrel. */
    static final int THROW = 44;
    /**
     * Place of a barrel from the position, pixels: (13, 21)
     * (objects-castle-flight.md, "Shots and other objects created").
     */
    static final int BARREL_X = 13;
    /** Place of a barrel from the position, pixels (objects-castle-flight.md, "Shots and other objects created"). */
    static final int BARREL_Y = 21;
    /** Part of the animation {@code move} at rest. */
    private static final int REST = 0;
    /** Part of the animation {@code move} of the throw. */
    private static final int THROWS = 1;
    /** Parameter of the pause. */
    private static final int PARAM_PAUSE = 1;

    /** The reaction to the strokes. */
    private final HitCheck hits = new HitCheck();
    /** Steps before the next throw, below 0 to throw. */
    private int counter;
    /** Steps of the throw running, -1 for none. */
    private int throwing = -1;
    /** Barrels thrown. */
    private int barrels;

    /**
     * Create the behaviour.
     */
    public BarrelThrower()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.HITABLE);
        actor.getAnimation().start(Chunks.MOVE, REST);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (!hits.check(actors, id, actor, HitCheck.FALLS))
        {
            actor.getAnimation().advance();
            if (throwing >= 0)
            {
                advanceThrow(actors, id, actor);
            }
            if (throwing < 0)
            {
                count(actor);
            }
        }
    }

    /**
     * Go on with the throw: the barrel at its end, 44 steps after its start, and the pause starts.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void advanceThrow(Actors actors, long id, Actor actor)
    {
        throwing++;
        if (throwing >= THROW)
        {
            throwing = -1;
            actor.getAnimation().start(Chunks.MOVE, REST);
            release(actors, id, actor);
            counter = actor.getRecord().getParam(PARAM_PAUSE);
        }
    }

    /**
     * Count the pause: below 0 the throw begins.
     *
     * @param actor Its trait.
     */
    private void count(Actor actor)
    {
        counter--;
        if (counter < 0)
        {
            throwing = 0;
            actor.getAnimation().start(Chunks.MOVE, THROWS);
        }
    }

    /**
     * Create the barrel at (x + 13, y + 21).
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void release(Actors actors, long id, Actor actor)
    {
        final ActorKind kind = ActorUnits.getKind(actors, actor, BARREL_ENEMY);
        if (kind != null)
        {
            final Transformable transformable = actors.getTransformable(id);
            ActorUnits.launch(actors,
                         kind,
                         ActorUnits.x(transformable.getX()) + BARREL_X,
                         ActorUnits.y(transformable.getY()) + BARREL_Y,
                         Placed.LARGE_WINDOW);
            barrels++;
        }
    }

    /**
     * Get the barrels thrown.
     *
     * @return The count.
     */
    public int getBarrels()
    {
        return barrels;
    }

    /**
     * Tell whether a throw runs.
     *
     * @return {@code true} during the 44 steps of a throw.
     */
    public boolean isThrowing()
    {
        return throwing >= 0;
    }
}
