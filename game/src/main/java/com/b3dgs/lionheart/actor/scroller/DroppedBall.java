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
package com.b3dgs.lionheart.actor.scroller;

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
 * Type 85: the falling ball of type 83 (docs/reference/specs/objects-castle-flight.md, "85 DragonBall"). Its contact
 * does not hurt, only its explosion: on the ground it becomes a blast of type 70; a stroke makes a normal explosion.
 *
 * <p>
 * Values of the type file: {@code blastEnemy} the object of the set of the blast, {@code blastSound} its effect.
 */
public final class DroppedBall implements ActorBehaviour
{
    /** Name of the value of the type file: the object of the set of the blast. */
    public static final String BLAST_ENEMY = "blastEnemy";
    /** Name of the value of the type file: the effect of the blast. */
    public static final String BLAST_SOUND = "blastSound";
    /** Speed to the left of the screen, 16.16: 2 pixels by step. */
    static final int SPEED_X = -2 * ActorUnits.ONE;
    /** Gravity, 16.16 by step: 0.125. */
    static final int GRAVITY = 0x2000;
    /** Highest speed of the fall, 16.16: 4 pixels by step. */
    static final int FALL_LIMIT = 4 * ActorUnits.ONE;
    /** Line of the search of the ground under the position, pixels ({@code y + 16}). */
    static final int GROUND_LINE = 16;
    /**
     * Place of the blast from the position, pixels: (-8, -16)
     * (objects-castle-flight.md, "Shots and other objects created").
     */
    static final int BLAST_X = -8;
    /** Place of the blast from the position, pixels. */
    static final int BLAST_Y = -16;

    /** Speed of the fall, 16.16, down. */
    private int speedY;

    /**
     * Create the behaviour.
     */
    public DroppedBall()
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
        actor.getAnimation().advance();
        if (actor.getContacts().isGotHit())
        {
            actors.explode(id);
        }
        else
        {
            fall(actors, id, actor);
        }
    }

    /**
     * Fall, or blast on the ground.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void fall(Actors actors, long id, Actor actor)
    {
        final Transformable transformable = actors.getTransformable(id);
        final double line = transformable.getY() - Scale.toMeters(GROUND_LINE);
        final double middle = transformable.getX() + actor.getKind().getFile().box().x()
                              + actor.getKind().getFile().box().width() / 2.0;
        final double ground = ActorUnits.ground(actors, middle, line, ActorUnits.SCAN_CELLS);
        if (!Double.isNaN(ground) && line < ground)
        {
            blast(actors, id, actor);
        }
        else
        {
            speedY = Math.min(FALL_LIMIT, speedY + GRAVITY);
            actor.setMotion(ScreenUnits.screen(actors, SPEED_X), ActorUnits.down(speedY));
        }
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
     * Get the speed of the fall.
     *
     * @return The speed, 16.16, down.
     */
    public int getSpeedY()
    {
        return speedY;
    }
}
