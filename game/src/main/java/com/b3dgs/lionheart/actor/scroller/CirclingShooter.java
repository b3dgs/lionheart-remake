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

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.HitCheck;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.core.Sine;

/**
 * Type 84: a flyer of the ride that flies in, stops and shoots around it, then flies on (docs/reference/specs/
 * objects-castle-flight.md, "84 ReitFlugi2"). Hit rule B; its speeds are relative to the screen. It goes to the right
 * if its record is left of the hero, else to the left with the second animation.
 *
 * <p>
 * Parameters: 1 the distance; 2 the first angle (512 for a turn); 3 the turn between two shots in 1/16 of an angle
 * unit; 4 the speed of the shots in 1/16; 5 the pause; 6 the number of shots. Values of the type file:
 * {@code shotEnemy} the object of the set of a shot, {@code shotSound} its effect.
 */
public final class CirclingShooter implements ActorBehaviour
{
    /** Name of the value of the type file: the object of the set of a shot. */
    public static final String SHOT_ENEMY = "shotEnemy";
    /** Name of the value of the type file: the effect of a shot. */
    public static final String SHOT_SOUND = "shotSound";
    /** Phase: it flies in. */
    public static final int FLY = 0;
    /** Phase: it shoots. */
    public static final int ATTACK = 1;
    /** Phase: it flies on. */
    public static final int LEAVE = 2;
    /** Speed forward, 16.16: 2 pixels by step. */
    static final int FORWARD = 2 * ActorUnits.ONE;
    /** Distance flown by step, pixels. */
    static final int DISTANCE_STEP = 2;
    /** Place of a shot from the position, pixels: (3, 3). */
    static final int SHOT_PLACE = 3;
    /** Units of the angle of a turn: 512 x 16. */
    static final int ANGLE_TURN = 8192;
    /** Shift of the angle into an entry of the sine ({@code angle >> 4}). */
    private static final int ANGLE_SHIFT = 4;
    /** Shift of the product of the sine and the speed into 16.16 ({@code >> 2}). */
    private static final int SPEED_SHIFT = 2;
    /** Bits of a word. */
    private static final int WORD = 16;
    /** Mask of a word. */
    private static final int WORD_MASK = 0xFFFF;
    /** Bit of the record of a shot: a stroke can destroy it (type 19, {@code DESTRUCTIBLE}). */
    private static final int DESTRUCTIBLE = 1;
    /** Parameter of the distance. */
    private static final int PARAM_DISTANCE = 1;
    /** Parameter of the first angle. */
    private static final int PARAM_ANGLE = 2;
    /** Parameter of the turn. */
    private static final int PARAM_TURN = 3;
    /** Parameter of the speed of the shots. */
    private static final int PARAM_SPEED = 4;
    /** Parameter of the pause. */
    private static final int PARAM_PAUSE = 5;
    /** Parameter of the number of shots. */
    private static final int PARAM_SHOTS = 6;

    /** The reaction to the strokes. */
    private final HitCheck hits = new HitCheck();
    /** The phase. */
    private int phase;
    /** The direction, 1 to the right, -1 to the left; 0 before the first step. */
    private int way;
    /** The distance left to fly, pixels. */
    private int distance;
    /** The angle of the next shot, 1/16 of an entry of the sine. */
    private int angle;
    /** Steps before the next shot. */
    private int counter;
    /** Shots left. */
    private int shots;

    /**
     * Get the stored speeds of a shot at an angle: visible speed {@code (sin(a) x p / 16, -cos(a) x p / 16)}, 0 up,
     * 128 right, 256 down, 384 left; stored in 16.16 as {@code (table x p) >> 2}, positive to the left and up.
     *
     * @param entry The entry of the sine, {@code angle >> 4}.
     * @param speed The speed, 1/16 pixel.
     * @return The stored speeds x and y, 16.16, positive to the left and up.
     */
    static int[] shotSpeed(int entry, int speed)
    {
        return new int[]
        {
            -Sine.get(entry) * speed >> SPEED_SHIFT,
            Sine.get(entry + Sine.QUARTER) * speed >> SPEED_SHIFT
        };
    }

    /**
     * Create the behaviour.
     */
    public CirclingShooter()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.HITABLE | Actor.DAMAGING);
        final Placed placed = actor.getRecord();
        distance = placed.getParam(PARAM_DISTANCE);
        angle = placed.getParam(PARAM_ANGLE) << ANGLE_SHIFT;
        shots = placed.getParam(PARAM_SHOTS);
        phase = FLY;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (way == 0)
        {
            final long hero = actors.findHero(id);
            final boolean right = hero == World.NO_OBJECT
                                  || ActorUnits.x(actor.getRecord().getX()) < ActorUnits.heroX(actors, hero);
            way = right ? 1 : -1;
            actor.getAnimation().start(Chunks.MOVE, right ? 0 : 1);
        }
        actor.getAnimation().advance();
        if (!hits.check(actors, id, actor, HitCheck.NO_PUSH))
        {
            move(actors, id, actor);
        }
    }

    /**
     * Fly 2 pixels forward while the distance lasts, then shoot, then fly on.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void move(Actors actors, long id, Actor actor)
    {
        if (phase == FLY)
        {
            distance -= DISTANCE_STEP;
            if (distance < 0)
            {
                phase = ATTACK;
                counter = 0;
            }
        }
        if (phase == ATTACK)
        {
            attack(actors, id, actor);
        }
        else
        {
            actor.setMotion(ScreenUnits.screen(actors, way * FORWARD), 0.0);
        }
    }

    /**
     * Shoot without moving on the screen: one shot at once, then one every pause + 1 steps, the angle turned.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void attack(Actors actors, long id, Actor actor)
    {
        actor.setMotion(ScreenUnits.screen(actors, 0), 0.0);
        counter--;
        if (counter < 0)
        {
            counter = actor.getRecord().getParam(PARAM_PAUSE);
            shoot(actors, id, actor);
            angle = Math.floorMod(angle + actor.getRecord().getParam(PARAM_TURN), ANGLE_TURN);
            shots--;
            if (shots <= 0)
            {
                phase = LEAVE;
            }
        }
    }

    /**
     * Shoot a breakable shot of type 19 at the angle, from (x + 3, y + 3).
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void shoot(Actors actors, long id, Actor actor)
    {
        final ActorKind kind = ActorUnits.getKind(actors, actor, SHOT_ENEMY);
        if (kind != null)
        {
            final Transformable transformable = actors.getTransformable(id);
            final int[] speeds = shotSpeed(angle >> ANGLE_SHIFT, actor.getRecord().getParam(PARAM_SPEED));
            ActorUnits.launch(actors,
                         kind,
                         ActorUnits.x(transformable.getX()) + SHOT_PLACE,
                         ActorUnits.y(transformable.getY()) + SHOT_PLACE,
                         Placed.LARGE_WINDOW | DESTRUCTIBLE,
                         speeds[0] >> WORD,
                         speeds[0] & WORD_MASK,
                         speeds[1] >> WORD,
                         speeds[1] & WORD_MASK,
                         0,
                         0);
            ActorUnits.sound(actors, id, actor, SHOT_SOUND);
        }
    }

    /**
     * Get the phase.
     *
     * @return {@link #FLY}, {@link #ATTACK} or {@link #LEAVE}.
     */
    public int getPhase()
    {
        return phase;
    }

    /**
     * Get the shots left.
     *
     * @return The count.
     */
    public int getShots()
    {
        return shots;
    }

    /**
     * Get the angle of the next shot.
     *
     * @return The angle, 1/16 of an entry of the sine.
     */
    public int getAngle()
    {
        return angle;
    }
}
