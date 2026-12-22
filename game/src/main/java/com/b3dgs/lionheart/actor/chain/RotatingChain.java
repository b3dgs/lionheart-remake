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
package com.b3dgs.lionheart.actor.chain;

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 34: a chain of fire balls turning around its centre (docs/reference/specs/objects-swamp-tower.md, "Type 34:
 * rotating fire chain"). It cannot be destroyed: nothing reads its hits.
 *
 * <p>
 * Parameter 1: the speed of the angle, 1/512 turn per step, signed; 2: the distance between two balls, pixels; 3: the
 * number of balls. Value of the type file: {@code ballEnemy} the object of the set of a ball (type 35).
 */
public final class RotatingChain implements ActorBehaviour
{
    /** Name of the value of the type file: the object of the set of a ball. */
    public static final String BALL_ENEMY = "ballEnemy";
    /** Radius of the first ball, pixels. */
    static final int FIRST_RADIUS = 12;
    /** Height of the centre over the position, pixels ({@code y - 4}). */
    static final int CENTRE_Y = 4;
    /** Bits of the fraction of the angle. */
    static final int FRACTION = 4;
    /** Mask of the angle with its fraction: 512 units of 16. */
    static final int ANGLE_MASK = 8191;
    /** Parameter of the speed. */
    private static final int PARAM_SPEED = 1;
    /** Parameter of the distance. */
    private static final int PARAM_DISTANCE = 2;
    /** Parameter of the number of balls. */
    private static final int PARAM_COUNT = 3;

    /** The balls, from the first. */
    private long[] balls = new long[0];
    /** The angle, with 4 bits of fraction. */
    private int angle;
    /** {@code true} once the balls are created. */
    private boolean created;

    /**
     * Get the reach of the balls around the position: the radius of the last ball plus its size, 12 + (n - 1) x
     * distance + size.
     * 
     * @param placed The record.
     * @param set The kinds of the stage.
     * @return The reach, meters, 0 without ball.
     */
    public static double getReach(Placed placed, ActorSet set)
    {
        final int count = placed.getParam(PARAM_COUNT);
        final ActorKind kind = set.getEnemy(placed.getEnemy());
        final ActorKind ball = kind == null ? null : set.getEnemy(kind.getInt(BALL_ENEMY, -1));
        if (count <= 0 || ball == null)
        {
            return 0.0;
        }
        final int radius = FIRST_RADIUS + (count - 1) * Math.abs(placed.getParam(PARAM_DISTANCE));
        return Scale.toMeters(radius) + ball.getSheet().cellWidth();
    }

    /**
     * Create the behaviour.
     */
    public RotatingChain()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.HITABLE);
        actor.setHitPoints(Actor.CANNOT_BE_HIT);
        actor.getAnimation().start(Chunks.STAR);
        angle = 0;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        final Placed placed = actor.getRecord();
        if (!created)
        {
            created = true;
            create(actors, id, actor, placed);
        }
        angle = angle + placed.getParam(PARAM_SPEED) * (1 << FRACTION) & ANGLE_MASK;
        Chains.placeChain(actors, balls, balls.length, angle >> FRACTION);
    }

    /**
     * Create the balls, each a part of the chain of the one before (first step).
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param placed Its record.
     */
    private void create(Actors actors, long id, Actor actor, Placed placed)
    {
        final ActorKind kind = ActorUnits.getKind(actors, actor, BALL_ENEMY);
        if (kind == null)
        {
            return;
        }
        final int count = Math.max(0, placed.getParam(PARAM_COUNT));
        final Transformable transformable = actors.getTransformable(id);
        final int x = ActorUnits.x(transformable.getX());
        final int y = ActorUnits.y(transformable.getY()) - CENTRE_Y;
        balls = new long[count];
        Actor previous = actor;
        for (int i = 0; i < count; i++)
        {
            final int radius = FIRST_RADIUS + i * placed.getParam(PARAM_DISTANCE);
            balls[i] = Chains.createLink(actors, kind, x, y, radius, 0);
            previous.setChainNext(balls[i]);
            previous = actors.get(balls[i]);
        }
        Chains.placeChain(actors, balls, count, angle >> FRACTION);
    }

    /**
     * Get the angle.
     *
     * @return The angle, with 4 bits of fraction, 0 to 8191.
     */
    public int getAngle()
    {
        return angle;
    }

    /**
     * Get the balls.
     *
     * @return The balls, from the first.
     */
    public long[] getBalls()
    {
        return balls.clone();
    }
}
