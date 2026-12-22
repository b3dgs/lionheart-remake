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
package com.b3dgs.lionheart.actor.launcher;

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
 * Type 29: a ball launcher (docs/reference/specs/objects-swamp-tower.md, "Type 29: ball launcher"). It can be walked on
 * and launches a ball at a rhythm; its animation does not advance.
 *
 * <p>
 * Parameter 1: the pause, steps; 2: the x speed of the balls, 16 = 1 pixel per step, negative to the left; 3: the hit
 * points. Values of the type file: {@code ballEnemy} the object of the set of a ball, {@code ballSound} its effect.
 */
public final class BallLauncher implements ActorBehaviour
{
    /** Name of the value of the type file: the object of the set of a ball. */
    public static final String BALL_ENEMY = "ballEnemy";
    /** Name of the value of the type file: the effect of a ball. */
    public static final String BALL_SOUND = "ballSound";
    /** Place of a ball right of the position, pixels ({@code x + 8}). */
    static final int BALL_X = 8;
    /** Hit points of a ball. */
    static final int BALL_HITS = 30;
    /** Parameter of the pause. */
    private static final int PARAM_PAUSE = 1;
    /** Parameter of the speed of the balls. */
    private static final int PARAM_SPEED = 2;
    /** Parameter of the hit points. */
    private static final int PARAM_HITS = 3;

    /** The reaction to the strokes. */
    private final HitCheck hits = new HitCheck();
    /** Steps before the next ball, below 0 to launch. */
    private int counter;

    /**
     * Create the behaviour.
     */
    public BallLauncher()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.HITABLE | Actor.WALKABLE);
        actor.setHitPoints(actor.getRecord().getParam(PARAM_HITS));
        actor.getAnimation().start(Chunks.STAR);
        counter = 1;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (hits.check(actors, id, actor, HitCheck.NO_PUSH))
        {
            return;
        }
        counter--;
        if (counter < 0)
        {
            final Placed placed = actor.getRecord();
            counter = placed.getParam(PARAM_PAUSE);
            final ActorKind kind = ActorUnits.getKind(actors, actor, BALL_ENEMY);
            if (kind != null)
            {
                final Transformable transformable = actors.getTransformable(id);
                ActorUnits.launch(actors,
                             kind,
                             ActorUnits.x(transformable.getX()) + BALL_X,
                             ActorUnits.y(transformable.getY()),
                             Placed.LARGE_WINDOW,
                             placed.getParam(PARAM_SPEED),
                             BALL_HITS);
            }
            ActorUnits.sound(actors, id, actor, BALL_SOUND);
        }
    }

    /**
     * Get the counter.
     *
     * @return The steps before the next ball, below 0 to launch.
     */
    public int getCounter()
    {
        return counter;
    }
}
