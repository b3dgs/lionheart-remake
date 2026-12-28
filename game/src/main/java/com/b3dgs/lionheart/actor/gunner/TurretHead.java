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

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.Placed;

/**
 * Type 65: a head of the ship that opens its mouth and shoots (docs/reference/specs/objects-castle-flight.md, "65
 * ShipHead", the cycle of "63 StoneHead" with a counter of 10). It can be stood on and does not look at the strokes.
 * The mouth opens in its first step, the shot comes 11 steps later, the next opening the pause + 1 steps after: a
 * period of the pause + 12. The animation of the opening goes on after the shot: the mouth closes by its half open
 * picture, then stays closed until the next opening.
 *
 * <p>
 * Parameter 1: the pause. Values of the type file: {@code shotEnemy} the object of the set of a shot,
 * {@code shotSound} its effect.
 */
public final class TurretHead implements ActorBehaviour
{
    /** Name of the value of the type file: the object of the set of a shot. */
    public static final String SHOT_ENEMY = "shotEnemy";
    /** Name of the value of the type file: the effect of a shot. */
    public static final String SHOT_SOUND = "shotSound";
    /** Counter of the opening of the mouth. */
    static final int OPENING = 10;
    /**
     * Place of a shot from the position, pixels: (13, 28)
     * (objects-castle-flight.md, "Shots and other objects created").
     */
    static final int SHOT_X = 13;
    /** Place of a shot from the position, pixels (objects-castle-flight.md, "Shots and other objects created"). */
    static final int SHOT_Y = 28;
    /** Stored speed x of a shot, 16.16, positive to the left: 2 pixels to the left. */
    static final int SHOT_SPEED = 2 * ActorUnits.ONE;
    /** Homing strength of a shot. */
    static final int HOMING = 5;
    /** Highest speed of a shot, hundredths (objects-castle-flight.md, "Shots and other objects created"). */
    static final int LIMIT = 200;
    /** Bit of the record of a shot: a stroke can destroy it (type 19, {@code DESTRUCTIBLE}). */
    private static final int DESTRUCTIBLE = 1;
    /** Bits of a word. */
    private static final int WORD = 16;
    /** Part of the animation closed. */
    private static final int CLOSED = 0;
    /** Part of the animation open. */
    private static final int OPEN = 1;
    /** Parameter of the pause. */
    private static final int PARAM_PAUSE = 1;

    /** Steps before the next change, below 0 to change. */
    private int counter;
    /** {@code true} while the mouth is open: the next change is the shot. */
    private boolean opened;
    /** Shots made. */
    private int shots;

    /**
     * Create the behaviour.
     */
    public TurretHead()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.WALKABLE);
        actor.getAnimation().start(Chunks.MOVE, CLOSED);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().advance();
        counter--;
        if (counter < 0)
        {
            if (opened)
            {
                counter = actor.getRecord().getParam(PARAM_PAUSE);
                shoot(actors, id, actor);
            }
            else
            {
                counter = OPENING;
                actor.getAnimation().start(Chunks.MOVE, OPEN);
            }
            opened = !opened;
        }
    }

    /**
     * Shoot a breakable homing shot of type 19 to the left.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void shoot(Actors actors, long id, Actor actor)
    {
        final ActorKind kind = ActorUnits.getKind(actors, actor, SHOT_ENEMY);
        if (kind != null)
        {
            final Transformable transformable = actors.getTransformable(id);
            ActorUnits.launch(actors,
                         kind,
                         ActorUnits.x(transformable.getX()) + SHOT_X,
                         ActorUnits.y(transformable.getY()) + SHOT_Y,
                         Placed.LARGE_WINDOW | DESTRUCTIBLE,
                         SHOT_SPEED >> WORD,
                         0,
                         0,
                         0,
                         HOMING,
                         LIMIT);
            ActorUnits.sound(actors, id, actor, SHOT_SOUND);
            shots++;
        }
    }

    /**
     * Get the shots made.
     *
     * @return The count.
     */
    int getShots()
    {
        return shots;
    }

    /**
     * Tell whether the mouth is open.
     *
     * @return {@code true} between the opening and the shot.
     */
    boolean isOpen()
    {
        return opened;
    }
}
