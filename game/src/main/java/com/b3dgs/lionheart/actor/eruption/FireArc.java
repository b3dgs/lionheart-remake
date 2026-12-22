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

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.Placed;

/**
 * Type 56: throws series of fire balls in an arc when the hero comes near (docs/reference/specs/objects-swamp-tower.md,
 * "Type 56: fire arc"). It has no flag: it neither hurts nor can be hit. Requirement P9: the effects of the fast Amiga,
 * twice as many balls in a series and half the pause between two balls ({@code fastCPU}, "Hardware").
 *
 * <p>
 * Parameter 1: the distance at which it starts, pixels; 2: the pause after a series, steps; 3: the balls of a series;
 * 4: the pause between two balls, steps; 5 to 7 and the bit 0 of the record: those of the balls (type 57). Values of
 * the type file: {@value #BALL_ENEMY} the object of the set of a ball, {@value #THROW_SOUND} the effect of a series.
 */
public final class FireArc implements ActorBehaviour
{
    /** Name of the value of the type file: the object of the set of a ball. */
    public static final String BALL_ENEMY = "ballEnemy";
    /** Name of the value of the type file: the effect of the start of a series (39). */
    public static final String THROW_SOUND = "throwSound";
    /** Factor of the balls of a series on the fast Amiga (requirement P9). */
    static final int FAST_BALLS = 2;
    /** Divisor of the pause between two balls on the fast Amiga (requirement P9), rounded down. */
    static final int FAST_PAUSE = 2;
    /** Timer at the creation. */
    static final int START_TIMER = 1;
    /** The bits of the record given to the balls: the bit 0, through the ground. */
    private static final int BALL_BITS = 1;
    /** Parameter of the distance. */
    private static final int PARAM_DISTANCE = 1;
    /** Parameter of the pause after a series. */
    private static final int PARAM_SERIES_PAUSE = 2;
    /** Parameter of the balls of a series. */
    private static final int PARAM_BALLS = 3;
    /** Parameter of the pause between two balls. */
    private static final int PARAM_BALL_PAUSE = 4;
    /** Number of the parameters of the record. */
    private static final int PARAMS = 7;

    /** {@code true} while it throws a series. */
    private boolean throwing;
    /** The counter of the pause. */
    private int timer;
    /** The balls left in the series. */
    private int left;

    /**
     * Create the behaviour.
     */
    public FireArc()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(0);
        actor.setHitPoints(Actor.CANNOT_BE_HIT);
        actor.getAnimation().start(Chunks.MOVE, 1);
        throwing = false;
        timer = START_TIMER;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (timer != 0)
        {
            timer--;
        }
        else if (throwing)
        {
            throwBall(actors, id, actor);
        }
        else
        {
            watch(actors, id, actor);
        }
    }

    /**
     * Wait for the hero: within the distance of parameter 1 of its centre, a series starts, with no ball in this step.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void watch(Actors actors, long id, Actor actor)
    {
        final Placed placed = actor.getRecord();
        final int heroX = ActorUnits.lookX(actors, id);
        final int centre = ActorUnits.x(actors.getCenterX(id));
        if (heroX != Integer.MIN_VALUE && Math.abs(centre - heroX) <= placed.getParam(PARAM_DISTANCE))
        {
            throwing = true;
            left = placed.getParam(PARAM_BALLS) * FAST_BALLS;
            ActorUnits.sound(actors, id, actor, THROW_SOUND, false);
        }
    }

    /**
     * Throw a ball of the series, then the pause between two balls, or after the series.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void throwBall(Actors actors, long id, Actor actor)
    {
        final Placed placed = actor.getRecord();
        launch(actors, id, actor, placed);
        left--;
        if (left <= 0)
        {
            throwing = false;
            timer = placed.getParam(PARAM_SERIES_PAUSE);
        }
        else
        {
            timer = placed.getParam(PARAM_BALL_PAUSE) / FAST_PAUSE;
        }
    }

    /**
     * Create a ball at its place, with the speeds and the delay of the record.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param placed Its record.
     */
    private static void launch(Actors actors, long id, Actor actor, Placed placed)
    {
        final ActorKind kind = ActorUnits.getKind(actors, actor, BALL_ENEMY);
        if (kind == null)
        {
            return;
        }
        final Transformable transformable = actors.getTransformable(id);
        final int[] params = new int[PARAMS];
        for (int i = 0; i < PARAMS && i < placed.getParamCount(); i++)
        {
            params[i] = placed.getParam(i + 1);
        }
        ActorUnits.launch(actors,
                     kind,
                     ActorUnits.x(transformable.getX()),
                     ActorUnits.y(transformable.getY()),
                     Placed.LARGE_WINDOW | placed.getFlags() & BALL_BITS,
                     params);
    }

    /**
     * Tell if it throws a series.
     *
     * @return {@code true} while it throws.
     */
    public boolean isThrowing()
    {
        return throwing;
    }

    /**
     * Get the balls left in the series.
     *
     * @return The balls.
     */
    public int getLeft()
    {
        return left;
    }
}
