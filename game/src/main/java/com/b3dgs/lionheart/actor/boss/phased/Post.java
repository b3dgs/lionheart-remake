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
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;

/**
 * Type 81: one of the four posts of the last fight (docs/reference/specs/bosses.md, "Boss 7: before the demon",
 * "Post"): its height h starts at 5 pixels, its top is the line of its record less h, it is not drawn under the line of
 * its record + 1. It waits 20 steps, rises 0.5 pixel per step to 95, waits 20 steps, goes down to 5: a cycle of 400
 * steps. The hero can stand on it; it never hurts. The four records start 0, 67, 133 and 200 steps apart by their
 * delay. Once the flyer is dead ({@link PhasedBoss#SINK} and after), it goes down 2 pixels per step and is erased once
 * under its line: the lava goes down in 29 steps, a post at its top needs 48. Its parameters are not read.
 */
public final class Post implements ActorBehaviour
{
    /** Height at the start, half pixels: 5 pixels. */
    static final int LOW = 10;
    /** Highest height, half pixels: 95 pixels. */
    static final int HIGH = 190;
    /** Wait at the top and at the bottom, steps. */
    static final int WAIT = 20;
    /** Fall while the lava goes down, half pixels per step: 2 pixels. */
    static final int SINK_SPEED = 4;
    /** Half pixels in a pixel. */
    private static final double HALF = 2.0;
    /** Phase: waits low. */
    private static final int WAIT_LOW = 0;
    /** Phase: rises. */
    private static final int RISE = 1;
    /** Phase: waits high. */
    private static final int WAIT_HIGH = 2;
    /** Phase: goes down. */
    private static final int FALL = 3;

    /** The line of its record, pixels from the top of the map. */
    private double base;
    /** The left, pixels. */
    private double x;
    /** The height, half pixels. */
    private int height;
    /** The phase. */
    private int phase;
    /** Steps in the phase. */
    private int steps;

    /**
     * Create the behaviour.
     */
    public Post()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.WALKABLE);
        actor.getAnimation().start(Chunks.STAR);
        base = MapUnits.y(actors, id);
        x = MapUnits.x(actors, id);
        height = LOW;
        phase = WAIT_LOW;
        steps = 0;
        actor.setClip(MapUnits.toMetersY(actors, base + 1.0));
        MapUnits.moveTo(actors, id, actor, x, getTop());
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (isSinking(PhasedFight.get(actors).getState()))
        {
            height -= SINK_SPEED;
            if (height < 0)
            {
                actors.erase(id);
                return;
            }
        }
        else
        {
            cycle();
        }
        MapUnits.moveTo(actors, id, actor, x, getTop());
    }

    /**
     * Tell if the posts go down in a state of the fight: from the death of the flyer on, the lava going down
     * ({@link PhasedBoss#SINK}) and every state after it, as the lava goes down faster than a post at its top. A post
     * never rises again once the flyer is dead.
     *
     * @param state The state of the fight.
     * @return {@code true} if it goes down.
     */
    static boolean isSinking(int state)
    {
        return state >= PhasedBoss.SINK;
    }

    /**
     * Run a step of the cycle of 400 steps.
     */
    private void cycle()
    {
        steps++;
        switch (phase)
        {
            case WAIT_LOW, WAIT_HIGH -> pause(phase == WAIT_LOW ? RISE : FALL);
            case RISE ->
            {
                height++;
                next(HIGH, WAIT_HIGH);
            }
            default ->
            {
                height--;
                next(LOW, WAIT_LOW);
            }
        }
    }

    /**
     * Wait, then go to the next phase.
     *
     * @param after The phase after the wait.
     */
    private void pause(int after)
    {
        if (steps >= WAIT)
        {
            phase = after;
            steps = 0;
        }
    }

    /**
     * Go to the next phase once the height reaches a limit.
     *
     * @param limit The limit, half pixels.
     * @param next The next phase.
     */
    private void next(int limit, int next)
    {
        if (height == limit)
        {
            phase = next;
            steps = 0;
        }
    }

    /**
     * Get the top: the line of the record less the height.
     *
     * @return The top, pixels from the top of the map.
     */
    double getTop()
    {
        return base - height / HALF;
    }

    /**
     * Get the height.
     *
     * @return The height, pixels.
     */
    public double getHeight()
    {
        return height / HALF;
    }
}
