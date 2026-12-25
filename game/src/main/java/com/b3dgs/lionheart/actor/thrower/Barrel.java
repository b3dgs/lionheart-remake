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
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 69: the barrel of the barrel thrower (docs/reference/specs/objects-castle-flight.md, "69 FasslBomb"). It falls,
 * bounces on the deck of the ship ({@code realFakeGround} - 8, not the tiles), and the second bounce lights it: it
 * blinks and explodes 19 steps later, or 2 steps after a stroke, into a blast of type 70. Its contact does nothing.
 *
 * <p>
 * Values of the type file: {@code blastEnemy} the object of the set of the blast, {@code blastSound} its effect,
 * {@code bounceSound} the effect of a bounce.
 */
public final class Barrel implements ActorBehaviour
{
    /** Name of the value of the type file: the object of the set of the blast. */
    public static final String BLAST_ENEMY = "blastEnemy";
    /** Name of the value of the type file: the effect of the blast. */
    public static final String BLAST_SOUND = "blastSound";
    /** Name of the value of the type file: the effect of a bounce. */
    public static final String BOUNCE_SOUND = "bounceSound";
    /** Life after a stroke. */
    static final int STRUCK = -18;
    /** Life at which it explodes. */
    static final int EXPLODES = -20;
    /** Line of the bounce over the ground of the ride, pixels ({@code realFakeGround - 8}). */
    static final int BOUNCE_LINE = 8;
    /** Loss of the speed x at a bounce, 16.16: 0.5 pixel. */
    static final int BOUNCE_X = ActorUnits.ONE / 2;
    /** Gravity, 16.16 by step: 0.125. */
    static final int GRAVITY = 0x2000;
    /** Highest speed of the fall, 16.16: 4 pixels. */
    static final int FALL_LIMIT = 4 * ActorUnits.ONE;
    /** Place of the blast from the position, pixels: (-8, -16). */
    static final int BLAST_X = -8;
    /** Place of the blast from the position, pixels (objects-castle-flight.md, "Shots and other objects created"). */
    static final int BLAST_Y = -16;

    /** Life: 1 at the start, -1 and less when lit. */
    private int life = 1;
    /** Speed x, 16.16, to the right. */
    private int speedX;
    /** Speed y, 16.16, down. */
    private int speedY;

    /**
     * Create the behaviour.
     */
    public Barrel()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.HITABLE);
        actor.getAnimation().start(Chunks.MOVE);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        boolean ends = false;
        if (life < 0)
        {
            actor.setFlashSteps(actor.getFlashSteps() + 1);
            life--;
            ends = life <= EXPLODES;
        }
        else
        {
            actor.getAnimation().advance();
            if (actor.getContacts().isGotHit())
            {
                life = STRUCK;
            }
        }
        if (ends)
        {
            blast(actors, id, actor);
        }
        else
        {
            move(actors, id, actor);
        }
    }

    /**
     * Bounce on the ground of the ride, fall and move.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void move(Actors actors, long id, Actor actor)
    {
        final double ground = actors.getGround().getRide();
        final Transformable transformable = actors.getTransformable(id);
        if (!Double.isNaN(ground))
        {
            final int line = ActorUnits.y(ground) - BOUNCE_LINE;
            if (ActorUnits.y(transformable.getY()) > line)
            {
                transformable.setPosition(transformable.getX(), -Scale.toMeters(line));
                speedY = -speedY;
                life--;
                speedX -= BOUNCE_X;
                ActorUnits.sound(actors, id, actor, BOUNCE_SOUND);
            }
        }
        speedY = Math.min(FALL_LIMIT, speedY + GRAVITY);
        actor.setMotion(ActorUnits.right(speedX), ActorUnits.down(speedY));
    }

    /**
     * Become a blast of type 70 at (x - 8, y - 16).
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private static void blast(Actors actors, long id, Actor actor)
    {
        final ActorKind kind = ActorUnits.getKind(actors, actor, BLAST_ENEMY);
        final Transformable transformable = actors.getTransformable(id);
        if (kind != null)
        {
            ActorUnits.launch(actors,
                         kind,
                         ActorUnits.x(transformable.getX()) + BLAST_X,
                         ActorUnits.y(transformable.getY()) + BLAST_Y,
                         Placed.LARGE_WINDOW);
            ActorUnits.sound(actors, id, actor, BLAST_SOUND);
        }
        actors.erase(id);
    }

    /**
     * Get the life.
     *
     * @return 1 at the start, below 0 when lit.
     */
    public int getLife()
    {
        return life;
    }

    /**
     * Get the speed y.
     *
     * @return The speed, 16.16, down.
     */
    public int getSpeedY()
    {
        return speedY;
    }
}
