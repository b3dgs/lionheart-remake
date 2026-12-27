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
package com.b3dgs.lionheart.actor.boss.brood;

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.HitCheck;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 47: the hatchling of an egg (docs/reference/specs/bosses.md, "Objects of boss 1"). It hurts, has the hit points
 * of its type file (10) and is not pushed when hit. It looks at the hero once, when created, and jumps as the egg; on
 * its ground line ({@code ground}, 1088) it stays there and walks {@value #WALK} pixel per step in its direction. It is
 * erased out of {@code limits} (x below 9100 or above 9800), unless {@code turns} of its type file is not 0: it then
 * turns at them (docs/remake/battle.md, "Actors"). Its chunk {@code move}: part 0 (object 6) to the right,
 * part 1 (object 5, the mirror of object 6) to the left; the owner's playtest of 2026-12-20 saw the other order walk
 * backwards.
 */
public final class Hatchling implements ActorBehaviour
{
    /** Name of the value of the type file: the ground line, pixels from the top of the map. */
    public static final String GROUND = "ground";
    /** Name of the value of the type file: the leftmost and rightmost x, pixels. */
    public static final String LIMITS = "limits";
    /** Name of the value of the type file: 1 to turn at the limits, 0 (or none) to be erased out of them. */
    public static final String TURNS = "turns";
    /** Walk per step, pixels. */
    public static final int WALK = 1;
    /** Part of the chunk {@code move} facing right: object 6. */
    static final int PART_RIGHT = 0;
    /** Part of the chunk {@code move} facing left: object 5. */
    static final int PART_LEFT = 1;

    /** The reaction to the hits. */
    private final HitCheck hits = new HitCheck();
    /** Vertical place, quarters of pixel, downwards. */
    private int y;
    /** Vertical speed, quarters of pixel per step, downwards. */
    private int speed = Egg.START_SPEED;
    /** On the ground. */
    private boolean grounded;
    /** Way of the walk: {@link Actor#RIGHT} or {@link Actor#LEFT}. */
    private int way = Actor.LEFT;
    /** The leftmost and rightmost x, pixels, empty for none, read once. */
    private int[] limits = new int[0];

    /**
     * Create the behaviour.
     */
    public Hatchling()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.DAMAGING | Actor.HITABLE);
        limits = actor.getKind().getInts(LIMITS);
        final int[] place = Brood.place(actors, id);
        y = place[1] * Egg.QUARTER;
        way = Brood.heroX(actors, id, place[0]) >= place[0] ? Actor.RIGHT : Actor.LEFT;
        actor.getAnimation().start(Chunks.MOVE, way == Actor.RIGHT ? PART_RIGHT : PART_LEFT);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (!hits.check(actors, id, actor, HitCheck.NO_PUSH))
        {
            actor.getAnimation().advance();
            final int[] place = Brood.place(actors, id);
            final boolean out = limits.length == 2 && (place[0] < limits[0] || place[0] > limits[1]);
            if (out && actor.getKind().getInt(TURNS, 0) == 0)
            {
                actors.erase(id);
            }
            else
            {
                turn(actor, place[0]);
                walk(actors, id, actor, place);
            }
        }
    }

    /**
     * Turn back to the inside of the limits when out of them.
     * 
     * @param actor The trait of the object.
     * @param x The x of the object, pixels.
     */
    private void turn(Actor actor, int x)
    {
        final int side = way == Actor.RIGHT ? 1 : 0;
        if (limits.length == 2 && (x - limits[side]) * way > 0)
        {
            way = -way;
            actor.getAnimation().start(Chunks.MOVE, way == Actor.RIGHT ? PART_RIGHT : PART_LEFT);
        }
    }

    /**
     * Jump, then walk on the ground line.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param place Its place, pixels.
     */
    private void walk(Actors actors, long id, Actor actor, int[] place)
    {
        final int ground = actor.getKind().getInt(GROUND, 0);
        double moveX = 0.0;
        if (grounded)
        {
            moveX = Scale.toMeters(WALK) * way;
        }
        else
        {
            y += speed;
            speed += Egg.GAIN;
            if (y >= ground * Egg.QUARTER)
            {
                y = ground * Egg.QUARTER;
                grounded = true;
            }
        }
        final double[] motion = Brood.motion(actors, id, place[0], y / (double) Egg.QUARTER);
        actor.setMotion(moveX, motion[1]);
    }

    /**
     * Get the way of the walk.
     * 
     * @return {@link Actor#RIGHT} or {@link Actor#LEFT}.
     */
    int getWay()
    {
        return way;
    }

    /**
     * Tell if it walks on its ground line.
     * 
     * @return {@code true} once landed.
     */
    boolean isGrounded()
    {
        return grounded;
    }
}
