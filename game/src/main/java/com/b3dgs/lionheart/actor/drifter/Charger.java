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
package com.b3dgs.lionheart.actor.drifter;

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.HitCheck;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 61: a ghost that waits, wobbling, then rushes past the place where the hero was (docs/reference/specs/
 * objects-castle-flight.md, "61 SecretGhost"). It hurts, has its hit points, and ignores the walls and the ground. A
 * hit throws it away from the hero.
 *
 * <p>
 * Parameter 1: the pause, steps; 2: the speed, 1/16 pixel per step; 3: how far it goes past its target, pixels. Its
 * speeds are in 1/256 pixel per step, positive to the right and down (objects-castle-flight.md, "Aimed speed";
 * bosses.md "Constants and tables").
 */
public final class Charger implements ActorBehaviour
{
    /** Mode wait. */
    public static final int WAITING = 0;
    /** Mode fly. */
    public static final int FLY = 1;
    /** Mode hurt. */
    public static final int HURT = 2;
    /** Hit points when the type file gives none. */
    static final int HIT_POINTS = 50;
    /** Steps of the mode hurt, less one. */
    static final int HURT_COUNTER = 40;
    /** Steps of flash after a hit. */
    static final int FLASH = 15;
    /** Speed given by a hit, 1/256 pixel per step: 8 pixels. */
    static final int PUSH = 8 * 256;
    /** Height of the aim over {@code heroY}, pixels. */
    static final int AIM_Y = 40;
    /** Factor of the speed of the aim ({@code x 16}). */
    static final int AIM_FACTOR = 16;
    /** Shift of the brake of the mode hurt. */
    static final int BRAKE = 3;
    /** Steps of the wobble counter. */
    static final int WOBBLE_STEPS = 32;
    /** Steps of each entry of the wobble. */
    static final int WOBBLE_ENTRY = 4;
    /** The wobble, pixels lower, by entry (objects-castle-flight.md, "61 SecretGhost"). */
    static final int[] WOBBLE =
    {
        0, 1, 2, 1, 0, -1, -2, -1
    };
    /** One pixel in 1/256 pixel. */
    private static final double FRACTION = 256.0;
    /** Parameter of the pause. */
    private static final int PARAM_PAUSE = 1;
    /** Parameter of the speed. */
    private static final int PARAM_SPEED = 2;
    /** Parameter of the distance past the target. */
    private static final int PARAM_PAST = 3;

    /** The mode. */
    private int mode;
    /** The counter of the mode. */
    private int counter;
    /** The wobble counter, 0 to 31. */
    private int wobbleSteps;
    /** Speed x, 1/256 pixel per step, positive to the right. */
    private int speedX;
    /** Speed y, 1/256 pixel per step, positive down. */
    private int speedY;

    /**
     * Get the speed toward a point (objects-castle-flight.md, "Aimed speed"): each component is {@code (delta x speed x
     * 16) / d} in 1/256
     * pixel per step, {@code d} the whole square root of the squared distance. A distance of 0 gives no speed (the
     * original stops on the division).
     *
     * @param dx The distance to the right, pixels.
     * @param dy The distance down, pixels.
     * @param speed The speed, 1/16 pixel per step.
     * @return The speeds x and y, then {@code d}.
     */
    static int[] aim(int dx, int dy, int speed)
    {
        final int d = (int) Math.sqrt((double) dx * dx + (double) dy * dy);
        if (d == 0)
        {
            return new int[]
            {
                0, 0, 0
            };
        }
        return new int[]
        {
            dx * speed * AIM_FACTOR / d, dy * speed * AIM_FACTOR / d, d
        };
    }

    /**
     * Create the behaviour.
     */
    public Charger()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.DAMAGING | Actor.HITABLE);
        final int hits = actor.getKind().getFile().hits();
        actor.setHitPoints(hits > 0 ? hits : HIT_POINTS);
        actor.getAnimation().start(Chunks.MOVE);
        mode = WAITING;
        counter = actor.getRecord().getParam(PARAM_PAUSE);
        wobbleSteps = 0;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().advance();
        if (actor.getFlashSteps() != 0)
        {
            actor.setFlashSteps(actor.getFlashSteps() - 1);
        }
        final Transformable transformable = actors.getTransformable(id);
        final int x = ActorUnits.x(transformable.getX());
        final boolean hit = actor.getContacts().isGotHit() && actor.getFlashSteps() == 0;
        if (!hit || !hurt(actors, id, actor, x))
        {
            mode(actors, id, actor, transformable, x);
            actor.setOffset(0.0, -Scale.toMeters(WOBBLE[wobbleSteps / WOBBLE_ENTRY]));
        }
    }

    /**
     * Take a hit: the effect, thrown away from the hero, its hit points taken; it explodes at once without them
     * (point 2).
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param x Its x, whole pixels.
     * @return {@code true} if it exploded.
     */
    private boolean hurt(Actors actors, long id, Actor actor, int x)
    {
        actors.soundAlways(id, HitCheck.SOUND_HIT);
        mode = HURT;
        counter = HURT_COUNTER;
        actor.setFlashSteps(FLASH);
        speedX = ActorUnits.lookX(actors, id) > x ? -PUSH : PUSH;
        speedY = 0;
        final boolean dead = actor.hit(actor.getContacts().getStrength());
        if (dead)
        {
            actors.explode(id);
        }
        return dead;
    }

    /**
     * Run the mode of the step (point 3).
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param transformable Its position.
     * @param x Its x, whole pixels.
     */
    private void mode(Actors actors, long id, Actor actor, Transformable transformable, int x)
    {
        final Placed placed = actor.getRecord();
        if (mode == WAITING)
        {
            actor.setMotion(0.0, 0.0);
            wobbleSteps = (wobbleSteps + 1) % WOBBLE_STEPS;
            counter--;
            if (counter < 0)
            {
                start(actors, id, placed, x, ActorUnits.y(transformable.getY()));
            }
        }
        else
        {
            actor.setMotion(Scale.toMeters(speedX / FRACTION), -Scale.toMeters(speedY / FRACTION));
            if (mode == HURT)
            {
                speedX -= speedX >> BRAKE;
                speedY -= speedY >> BRAKE;
            }
            counter--;
            if (counter < 0)
            {
                mode = WAITING;
                counter = placed.getParam(PARAM_PAUSE);
            }
        }
    }

    /**
     * Aim at the place 40 pixels over the hero and fly from the next step.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param placed Its record.
     * @param x Its x, whole pixels.
     * @param y Its y, whole pixels downwards.
     */
    private void start(Actors actors, long id, Placed placed, int x, int y)
    {
        final int heroX = ActorUnits.lookX(actors, id);
        final int speed = placed.getParam(PARAM_SPEED);
        if (heroX == ActorUnits.NO_HERO || speed <= 0)
        {
            counter = placed.getParam(PARAM_PAUSE);
        }
        else
        {
            final int[] aimed = aim(heroX - x, ActorUnits.lookY(actors, id) - AIM_Y - y, speed);
            speedX = aimed[0];
            speedY = aimed[1];
            counter = (aimed[2] + placed.getParam(PARAM_PAST)) * AIM_FACTOR / speed;
            mode = FLY;
        }
    }

    /**
     * Get the mode.
     *
     * @return {@link #WAITING}, {@link #FLY} or {@link #HURT}.
     */
    public int getMode()
    {
        return mode;
    }

    /**
     * Get the counter of the mode.
     *
     * @return The counter.
     */
    public int getCounter()
    {
        return counter;
    }

    /**
     * Get the speed x.
     *
     * @return The speed, 1/256 pixel per step, positive to the right.
     */
    public int getSpeedX()
    {
        return speedX;
    }

    /**
     * Get the speed y.
     *
     * @return The speed, 1/256 pixel per step, positive down.
     */
    public int getSpeedY()
    {
        return speedY;
    }
}
