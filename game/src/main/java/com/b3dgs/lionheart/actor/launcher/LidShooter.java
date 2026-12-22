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
import com.b3dgs.lionheart.actor.ActorAnimation;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.HitCheck;
import com.b3dgs.lionheart.actor.Placed;

/**
 * Type 31: a kettle that lifts its lid and throws two shots, one to each side (docs/reference/specs/
 * objects-swamp-tower.md, "Type 31: kettle"). It does not hurt by contact.
 *
 * <p>
 * Parameter 1: the pause, steps; 2: the x speed of the shots, 16 = 1 pixel per step; 3: their upward speed, 32 = 1
 * pixel per step. Values of the type file: {@code shotEnemy} the object of the set of a shot, {@code shotSound} its
 * effect. Parts of {@code atck}: 0 the lid down, 1 the lid up for a moment.
 */
public final class LidShooter implements ActorBehaviour
{
    /** Name of the value of the type file: the object of the set of a shot. */
    public static final String SHOT_ENEMY = "shotEnemy";
    /** Name of the value of the type file: the effect of the shots. */
    public static final String SHOT_SOUND = "shotSound";
    /** Chunk of the kettle. */
    public static final String ATCK = "atck";
    /** Place of the right shot right of the position, pixels ({@code x + 24}). */
    static final int RIGHT_X = 24;
    /** Parameter of the pause. */
    private static final int PARAM_PAUSE = 1;
    /** Parameter of the speed x of the shots. */
    private static final int PARAM_SPEED_X = 2;
    /** Parameter of the upward speed of the shots. */
    private static final int PARAM_SPEED_Y = 3;

    /** The reaction to the strokes. */
    private final HitCheck hits = new HitCheck();
    /** Steps before the next shots, below 0 to shoot. */
    private int counter;

    /**
     * Create the behaviour.
     */
    public LidShooter()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.HITABLE);
        actor.getAnimation().start(ATCK, 0);
        counter = 1;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        final ActorAnimation animation = actor.getAnimation();
        if (animation.advance() == ActorAnimation.LOOPED && animation.getPart() > 0)
        {
            animation.start(ATCK, 0);
        }
        if (hits.check(actors, id, actor, HitCheck.NO_PUSH))
        {
            return;
        }
        counter--;
        if (counter < 0)
        {
            final Placed placed = actor.getRecord();
            counter = placed.getParam(PARAM_PAUSE);
            animation.nextPart();
            final ActorKind kind = ActorUnits.getKind(actors, actor, SHOT_ENEMY);
            if (kind != null)
            {
                final Transformable transformable = actors.getTransformable(id);
                final int x = ActorUnits.x(transformable.getX());
                final int y = ActorUnits.y(transformable.getY());
                final int speedX = placed.getParam(PARAM_SPEED_X);
                final int speedY = placed.getParam(PARAM_SPEED_Y);
                ActorUnits.launch(actors, kind, x, y, Placed.LARGE_WINDOW, -speedX, speedY);
                ActorUnits.launch(actors, kind, x + RIGHT_X, y, Placed.LARGE_WINDOW, speedX, speedY);
            }
            ActorUnits.sound(actors, id, actor, SHOT_SOUND);
        }
    }

    /**
     * Get the counter.
     *
     * @return The steps before the next shots, below 0 to shoot.
     */
    public int getCounter()
    {
        return counter;
    }
}
