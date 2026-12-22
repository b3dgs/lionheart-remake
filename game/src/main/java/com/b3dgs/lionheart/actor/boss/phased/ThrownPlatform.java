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
package com.b3dgs.lionheart.actor.boss.phased;

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.Placed;

/**
 * Type 87: a platform thrown by the demon (docs/reference/specs/bosses.md, "Boss 7: the demon", "Platforms";
 * docs/game.md, "Type 87"): from its place it flies to its goal, given by its parameters 1 and 2 (pixels right and down
 * positive), at 4 pixels per step for distance / 4 steps, and stops. The hero can stand on it; it never hurts. It
 * explodes as soon as the demon is no longer in its attack of the platforms ({@link PhasedBoss#PLATFORMS}).
 */
public final class ThrownPlatform implements ActorBehaviour
{
    /** Speed, 1/16 pixel: 4 pixels. */
    static final int SPEED = 64;
    /** Pixels per step of the length of the flight. */
    static final int PIXELS = 4;
    /** Index of the parameter of the goal x. */
    private static final int PARAM_X = 1;
    /** Index of the parameter of the goal y. */
    private static final int PARAM_Y = 2;

    /** The left, pixels. */
    private double x;
    /** The top, pixels from the top of the map. */
    private double y;
    /** Speed, 16.16 pixels per step, right and down positive. */
    private int[] velocity;
    /** Steps of flight left. */
    private int flight;

    /**
     * Create the behaviour.
     */
    public ThrownPlatform()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.WALKABLE);
        actor.getAnimation().start(Chunks.MOVE);
        final Placed placed = actor.getRecord();
        final int dx = placed.getParam(PARAM_X);
        final int dy = placed.getParam(PARAM_Y);
        velocity = ActorUnits.aim(dx, dy, SPEED);
        flight = ActorUnits.distance(dx, dy) / PIXELS;
        x = MapUnits.x(actors, id);
        y = MapUnits.y(actors, id);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (PhasedFight.get(actors).getState() != PhasedBoss.PLATFORMS)
        {
            actors.explode(id);
            return;
        }
        actor.getAnimation().advance();
        if (flight > 0)
        {
            flight--;
            x += velocity[0] / (double) ActorUnits.ONE;
            y += velocity[1] / (double) ActorUnits.ONE;
        }
        MapUnits.moveTo(actors, id, actor, x, y);
    }

    /**
     * Tell if it flies.
     *
     * @return {@code true} until it stops.
     */
    public boolean isFlying()
    {
        return flight > 0;
    }

    /**
     * Get the left.
     *
     * @return The left, pixels.
     */
    public double getX()
    {
        return x;
    }

    /**
     * Get the top.
     *
     * @return The top, pixels from the top of the map.
     */
    public double getY()
    {
        return y;
    }
}
