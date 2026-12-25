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
import com.b3dgs.lionheart.actor.ShotParams;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Sine;

/**
 * Type 92, {@code FeuerKotzer1}: a spitter of 6_1 that stops on the right of the screen and spits shots to the left
 * (docs/reference/specs/objects-castle-flight.md, "92 FeuerKotzer1"). Parameters: 1 the pause, 2 the number of shots,
 * 3 the speed of the shots in 1/16. Its animation advances, then hit rule C ({@link FlashHits}). Relative to the
 * screen:
 * <ol>
 * <li>arrive: {@value #SPEED} pixels to the left until {@code x <= screenX + 240};</li>
 * <li>shoot: its angle grows by {@value #ANGLE_STEP}, no horizontal movement; a shot at once (its value
 * {@value #SHOT_ENEMY}, type 19, not breakable, effect {@value #SHOT_SOUND}), then every pause + 1 steps; it leaves
 * pause + 1 steps after the last one;</li>
 * <li>leave: {@value #SPEED} pixels to the left.</li>
 * </ol>
 * It is drawn and tested at {@code y + ((sin >> 8) >> 1)}, +-32 pixels; a shot starts from the height of the step
 * before, at (x, y + 22).
 */
public final class FireSpitter implements ActorBehaviour
{
    /** Name of the value of the type file: the object of the set of a shot. */
    public static final String SHOT_ENEMY = "shotEnemy";
    /** Name of the value of the type file: the effect of a shot. */
    public static final String SHOT_SOUND = "shotSound";
    /** Phase: it arrives. */
    public static final int ARRIVE = 0;
    /** Phase: it shoots. */
    public static final int SHOOT = 1;
    /** Phase: it leaves. */
    public static final int LEAVE = 2;
    /** Speed to the left of the screen, pixels by step. */
    static final int SPEED = 2;
    /** Column of the screen where it stops. */
    static final int STOP = 240;
    /** Angle added by step while it shoots. */
    static final int ANGLE_STEP = 4;
    /** Line of a shot under the position, pixels (objects-castle-flight.md, "Shots and other objects created"). */
    static final int SHOT_Y = 22;
    /** Shift of the sine into the bob ({@code (sin >> 8) >> 1}). */
    private static final int BOB_SHIFT = 9;
    /** Factor of a speed in 1/16 into 16.16. */
    private static final int SIXTEENTH = ActorUnits.ONE / 16;
    /** Parameter of the pause. */
    private static final int PARAM_PAUSE = 1;
    /** Parameter of the number of shots. */
    private static final int PARAM_SHOTS = 2;
    /** Parameter of the speed of the shots. */
    private static final int PARAM_SPEED = 3;

    /** The phase. */
    private int phase = ARRIVE;
    /** The angle, entry of the sine. */
    private int angle;
    /** The bob of the last step, pixels, downwards. */
    private int bob;
    /** Steps before the next shot. */
    private int counter;
    /** Shots spat. */
    private int shots;

    /**
     * Create the behaviour.
     */
    public FireSpitter()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.HITABLE | Actor.DAMAGING);
        actor.getAnimation().start(Chunks.MOVE);
        phase = ARRIVE;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().advance();
        if (FlashHits.check(actors, id, actor, FlashHits.FLASH))
        {
            return;
        }
        if (phase == ARRIVE && ActorUnits.x(actors.getTransformable(id).getX()) <= ScreenUnits.screenX(actors) + STOP)
        {
            phase = SHOOT;
            counter = 0;
        }
        if (phase == SHOOT)
        {
            shoot(actors, id, actor);
        }
        else
        {
            actor.setMotion(ScreenUnits.screen(actors, -SPEED * ActorUnits.ONE), 0.0);
        }
        bob = Sine.get(angle) >> BOB_SHIFT;
        actor.setOffset(0.0, -Scale.toMeters(bob));
    }

    /**
     * Shoot: the angle turns, a shot at once then every pause + 1 steps, then leave.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void shoot(Actors actors, long id, Actor actor)
    {
        actor.setMotion(ScreenUnits.screen(actors, 0), 0.0);
        angle += ANGLE_STEP;
        counter--;
        if (counter < 0)
        {
            final Placed placed = actor.getRecord();
            counter = placed.getParam(PARAM_PAUSE);
            if (shots >= placed.getParam(PARAM_SHOTS))
            {
                phase = LEAVE;
            }
            else
            {
                spit(actors, id, actor, placed.getParam(PARAM_SPEED));
                shots++;
            }
        }
    }

    /**
     * Spit a shot to the left from (x, y + 22 + the bob of the last step).
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param speed The speed, 1/16 pixel by step.
     */
    private void spit(Actors actors, long id, Actor actor, int speed)
    {
        final ActorKind kind = ActorUnits.getKind(actors, actor, SHOT_ENEMY);
        if (kind != null)
        {
            final Transformable transformable = actors.getTransformable(id);
            ActorUnits.launch(actors,
                         kind,
                         ActorUnits.x(transformable.getX()),
                         ActorUnits.y(transformable.getY()) + SHOT_Y + bob,
                         Placed.LARGE_WINDOW,
                         ShotParams.of(speed * SIXTEENTH, 0, 0, 0));
            ActorUnits.sound(actors, id, actor, SHOT_SOUND);
        }
    }

    /**
     * Get the phase.
     *
     * @return {@link #ARRIVE}, {@link #SHOOT} or {@link #LEAVE}.
     */
    public int getPhase()
    {
        return phase;
    }

    /**
     * Get the shots spat.
     *
     * @return The count.
     */
    public int getShots()
    {
        return shots;
    }

    /**
     * Get the bob of the step.
     *
     * @return The bob, pixels, downwards.
     */
    public int getBob()
    {
        return bob;
    }
}
