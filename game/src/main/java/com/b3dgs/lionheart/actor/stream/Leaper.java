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
package com.b3dgs.lionheart.actor.stream;

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorAnimation;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.HitCheck;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.ShotParams;

/**
 * Type 64: a fish of 7_1 made by the generators, that swims up, leaps out of the water and shoots
 * (docs/reference/specs/objects-castle-flight.md, "64 SuperFish"). Its contact hurts, it takes hits under rule A
 * ({@link HitCheck#FALLS}), its points are those of its type file (40). It faces right if {@code heroX} is right of it
 * at its creation, else left, and never moves in x. Its parameter is not read.
 *
 * <p>
 * It swims up ({@code g} = -0.125) until its top is 48 pixels over the wave ({@code realWaterLine}), then leaps: the
 * gravity turns down, its speed is halved, the next part of its animation, the effect of the leap. 10 steps later it
 * shoots. Back in the water with its part ended, it turns (the third part, the effect again), then swims once that
 * part ended. It leaps 3 times and shoots 3 times; after the third leap it sinks until it leaves its window. Its speed
 * is kept between -4 (up) and +3 (down) pixels per step.
 *
 * <p>
 * Values of the type file: {@value #SHOT_ENEMY} the enemy of the set of a shot, {@value #SHOT_SOUND} its effect,
 * {@value #LEAP_SOUND} the effect of a leap and a turn.
 */
public final class Leaper implements ActorBehaviour
{
    /** Name of the value of the type file: the enemy of the set of a shot. */
    public static final String SHOT_ENEMY = "shotEnemy";
    /** Name of the value of the type file: the effect of a shot. */
    public static final String SHOT_SOUND = "shotSound";
    /** Name of the value of the type file: the effect of a leap and of a turn. */
    public static final String LEAP_SOUND = "leapSound";
    /** Lines from its top to the wave over which it leaps (objects-castle-flight.md, "64 SuperFish"). */
    static final int LEAP_LINE = 48;
    /** Gravity, 16.16 pixels per step per step: 0.125. */
    static final int GRAVITY = ActorUnits.ONE / 8;
    /** Highest speed up, 16.16 pixels per step. */
    static final int UP_LIMIT = -4 * ActorUnits.ONE;
    /** Highest speed down, 16.16 pixels per step. */
    static final int DOWN_LIMIT = 3 * ActorUnits.ONE;
    /** Shot counter at a leap: it shoots when it reaches 0. */
    static final int SHOT_DELAY = -10;
    /** Leaps left after the first. */
    static final int JUMPS = 2;
    /**
     * Place of a shot from the position, pixels: (8, 8)
     * (objects-castle-flight.md, "Shots and other objects created").
     */
    static final int SHOT_X = 8;
    /** Place of a shot from the position, pixels (objects-castle-flight.md, "Shots and other objects created"). */
    static final int SHOT_Y = 8;
    /** Stored speed x of a shot, 16.16, positive to the left: 2 pixels. */
    static final int SHOT_SPEED = 2 * ActorUnits.ONE;
    /** Homing strength of a shot. */
    static final int HOMING = 4;
    /** Highest speed of a shot, hundredths (objects-castle-flight.md, "Shots and other objects created"). */
    static final int LIMIT = 200;
    /** First part of the animation facing left. */
    private static final int LEFT = 3;
    /** Part of the leap after the first part. */
    private static final int LEAP = 1;
    /** Part of the turn after the first part. */
    private static final int TURN = 2;

    /** The reaction to the strokes. */
    private final HitCheck hits = new HitCheck();
    /** Vertical speed, 16.16, positive downwards. */
    private int speedY;
    /** Gravity, 16.16, positive downwards. */
    private int fall;
    /** Leaps left after the one under way. */
    private int jumpsLeft;
    /** Shot counter. */
    private int shotCounter;
    /** {@code true} in the phase "leap", else "swim". */
    private boolean leaping;
    /** {@code true} until the turn of a leap. */
    private boolean turning;
    /** {@code true} if it faces right. */
    private boolean right;
    /** First part of its animation. */
    private int base;
    /** {@code true} once the part played ended. */
    private boolean ended;
    /** Leaps made. */
    private int leaps;
    /** Shots made. */
    private int shots;

    /**
     * Create the behaviour.
     */
    public Leaper()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.HITABLE | Actor.DAMAGING);
        final int heroX = ActorUnits.lookX(actors, id);
        right = heroX != ActorUnits.NO_HERO && heroX > ActorUnits.x(actors.getTransformable(id).getX());
        base = right ? 0 : LEFT;
        start(actor, base);
        speedY = 0;
        fall = -GRAVITY;
        jumpsLeft = JUMPS;
        shotCounter = 0;
        leaping = false;
        turning = false;
        leaps = 0;
        shots = 0;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (hits.check(actors, id, actor, HitCheck.FALLS))
        {
            return;
        }
        // A part that loops back before its start ends there, as the parts played once
        ended |= actor.getAnimation().advance() != ActorAnimation.RUNNING;
        final Transformable transformable = actors.getTransformable(id);
        final int y = ActorUnits.y(transformable.getY());
        final int line = StreamWater.water(actors);
        if (leaping)
        {
            leap(actors, id, actor, y, line);
        }
        else if (y + LEAP_LINE < line)
        {
            leaping = true;
            turning = true;
            shotCounter = SHOT_DELAY;
            fall = GRAVITY;
            speedY >>= 1;
            start(actor, base + LEAP);
            ActorUnits.sound(actors, id, actor, LEAP_SOUND);
            leaps++;
        }
        speedY = Math.clamp((long) speedY + fall, UP_LIMIT, DOWN_LIMIT);
        actor.setMotion(0.0, ActorUnits.down(speedY));
    }

    /**
     * Run the phase "leap" (objects-castle-flight.md, "64 SuperFish"): the shot 10 steps after the leap, then the turn
     * and the swim once back in the water with the part ended, while leaps are left.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param y Its top, pixels, y downwards.
     * @param line The wave, pixels, y downwards.
     */
    private void leap(Actors actors, long id, Actor actor, int y, int line)
    {
        shotCounter++;
        if (shotCounter == 0)
        {
            shoot(actors, id, actor);
        }
        else if (jumpsLeft > 0 && y >= line && ended)
        {
            fall = -GRAVITY;
            if (turning)
            {
                turning = false;
                start(actor, base + TURN);
                ActorUnits.sound(actors, id, actor, LEAP_SOUND);
            }
            else
            {
                leaping = false;
                jumpsLeft--;
                start(actor, base);
            }
        }
    }

    /**
     * Start a part of the animation.
     *
     * @param actor The trait.
     * @param part The part.
     */
    private void start(Actor actor, int part)
    {
        actor.getAnimation().start(Chunks.MOVE, part);
        ended = false;
    }

    /**
     * Shoot a breakable homing shot of type 19 the way it faces (section "Shots and other objects created").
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
            ActorUnits.launch(actors,
                         kind,
                         ActorUnits.x(transformable.getX()) + SHOT_X,
                         ActorUnits.y(transformable.getY()) + SHOT_Y,
                         Placed.LARGE_WINDOW | ShotParams.DESTRUCTIBLE,
                         ShotParams.of(right ? -SHOT_SPEED : SHOT_SPEED, 0, HOMING, LIMIT));
            ActorUnits.sound(actors, id, actor, SHOT_SOUND);
            shots++;
        }
    }

    /**
     * Get the leaps made.
     *
     * @return The count.
     */
    public int getLeaps()
    {
        return leaps;
    }

    /**
     * Get the shots made.
     *
     * @return The count.
     */
    public int getShots()
    {
        return shots;
    }

    /**
     * Get the leaps left after the one under way.
     *
     * @return The count.
     */
    public int getJumps()
    {
        return jumpsLeft;
    }

    /**
     * Tell if it faces right.
     *
     * @return {@code true} if it faces right.
     */
    public boolean isRight()
    {
        return right;
    }

    /**
     * Get the vertical speed.
     *
     * @return The speed, 16.16 pixels per step, positive downwards.
     */
    public int getSpeedY()
    {
        return speedY;
    }
}
