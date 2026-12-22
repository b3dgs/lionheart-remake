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
package com.b3dgs.lionheart.actor.chain;

import java.util.Arrays;
import java.util.function.LongPredicate;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 36: a platform or a ball at the end of a chain that turns or swings (docs/reference/specs/
 * objects-swamp-tower.md, "Type 36: swinging platform or ball"). It cannot die: nothing reads its hits.
 *
 * <p>
 * Parameter 1: the start angle, 0 to 511; 2: the other limit, equal to the first for none; 3: the start speed, 16 = 1
 * unit per step, signed; 4: the distance between two links, pixels; 5: the mode, 0 constant speed, 1 gravity, 2
 * gravity and the hero can pump; 6: the number of links. Bit 0 of the flags of the record: a ball at the end instead
 * of a platform. Value of the type file: {@code limitSound} the effect at a limit. The kinds of the links and of the
 * end piece are the roles {@link #ROLE_CHAIN}, {@link #ROLE_BALL}, {@link #ROLE_END} and {@link #ROLE_PLATFORM} of the
 * stage.
 */
public final class SwingingPlatform implements ActorBehaviour
{
    /** Role of a link. */
    public static final String ROLE_CHAIN = "swing-chain";
    /** Role of the ball at the end. */
    public static final String ROLE_BALL = "swing-ball";
    /** Role of the platform at the end, modes 0 and 1. */
    public static final String ROLE_END = "swing-end";
    /** Role of the platform at the end, mode 2. */
    public static final String ROLE_PLATFORM = "swing-platform";
    /** Name of the value of the type file: the effect at a limit. */
    public static final String LIMIT_SOUND = "limitSound";
    /** Mode: constant speed. */
    public static final int CONSTANT = 0;
    /** Mode: gravity. */
    public static final int GRAVITY = 1;
    /** Mode: gravity, and the hero can pump. */
    public static final int PUMP = 2;
    /** Bit of the flags of the record: a ball at the end. */
    public static final int BALL = 1;
    /** Radius of the first link, pixels. */
    static final int FIRST_RADIUS = 8;
    /** Place of the end piece left of the position, pixels ({@code x - 8}). */
    static final int END_X = 8;
    /** Place of the ball over the position, pixels ({@code y - 8}). */
    static final int BALL_Y = 8;
    /** Radius of the ball beyond the last link, pixels ({@code R + 4}). */
    static final int BALL_RADIUS = 4;
    /** Factor of the speed: 16 gives one unit per step. */
    static final int SPEED_FACTOR = 4096;
    /** Gravity, 16.16 per step. */
    static final int G = 6144;
    /** Gravity when the hero kneels on the way down, 16.16 per step. */
    static final int G_DOWN = 10_240;
    /** Gravity when the hero kneels on the way up, 16.16 per step. */
    static final int G_UP = 9472;
    /** Speed above which the friction of mode 2 acts, 16.16. */
    static final int FRICTION_FROM = 131_072;
    /** Friction of mode 2, 16.16 per step. */
    static final int FRICTION = 512;
    /** Highest speed, 16.16: 8 units per step. */
    static final int SPEED_LIMIT = 524_288;
    /** The angle where it hangs: below the centre. */
    static final int BOTTOM = 256;
    /** Bits of the fraction of the angle. */
    private static final int SHIFT = 16;
    /** Mask of the fraction of the angle. */
    private static final int FRACTION = 0xFFFF;
    /** Mask of the whole part of the angle. */
    private static final int WHOLE = 511;
    /** Parameter of the start angle. */
    private static final int PARAM_ANGLE = 1;
    /** Parameter of the other limit. */
    private static final int PARAM_LIMIT = 2;
    /** Parameter of the start speed. */
    private static final int PARAM_SPEED = 3;
    /** Parameter of the distance between two links. */
    private static final int PARAM_DISTANCE = 4;
    /** Parameter of the mode. */
    private static final int PARAM_MODE = 5;
    /** Parameter of the number of links. */
    private static final int PARAM_COUNT = 6;

    /** The links then the end piece. */
    private long[] parts = new long[0];
    /** The angle, 16.16, its whole part 0 to 511. */
    private int angle;
    /** The speed, 16.16 units per step. */
    private int speed;
    /** {@code true} once the chain is created. */
    private boolean created;

    /**
     * Next speed of a step (points 3 to 7).
     *
     * @param speed The speed, 16.16.
     * @param whole The whole part of the angle after the limits.
     * @param mode The mode.
     * @param kneels {@code true} if the hero stands on the end piece and kneels.
     * @return The speed.
     */
    public static int accelerate(int speed, int whole, int mode, boolean kneels)
    {
        int next = speed;
        if (mode != CONSTANT)
        {
            if (mode == PUMP)
            {
                next = rub(next);
            }
            final int g = mode == PUMP && kneels ? pump(next, whole) : G;
            next = fall(next, whole, g);
        }
        return Math.clamp(next, -SPEED_LIMIT, SPEED_LIMIT);
    }

    /**
     * Friction of mode 2 (point 4): above 131,072 the speed comes 512 closer to 0.
     * 
     * @param speed The speed, 16.16.
     * @return The speed.
     */
    static int rub(int speed)
    {
        final int next;
        if (Math.abs(speed) > FRICTION_FROM)
        {
            next = speed + (speed > 0 ? -FRICTION : FRICTION);
        }
        else
        {
            next = speed;
        }
        return next;
    }

    /**
     * Gravity when the hero kneels on the end piece (point 5): the whole part of the speed, negated on the left side,
     * tells a descent (10,240) from a climb (9472).
     * 
     * @param speed The speed, 16.16.
     * @param whole The whole part of the angle.
     * @return The gravity, 16.16 per step.
     */
    static int pump(int speed, int whole)
    {
        final int w = whole <= BOTTOM ? -(speed >> SHIFT) : speed >> SHIFT;
        return w < 0 ? G_DOWN : G_UP;
    }

    /**
     * Gravity towards the bottom (point 6): nothing at 256.
     * 
     * @param speed The speed, 16.16.
     * @param whole The whole part of the angle.
     * @param g The gravity, 16.16 per step.
     * @return The speed.
     */
    static int fall(int speed, int whole, int g)
    {
        final int next;
        if (whole < BOTTOM)
        {
            next = speed + g;
        }
        else if (whole > BOTTOM)
        {
            next = speed - g;
        }
        else
        {
            next = speed;
        }
        return next;
    }

    /**
     * Give the play the test of the kneeling of the heroes, read by the platforms of mode 2: the actors do not reach
     * the hero package. Without it, no hero kneels for them.
     * 
     * @param actors The actors of the play.
     * @param kneeling Tells if a hero kneels.
     */
    public static void setKneeling(Actors actors, LongPredicate kneeling)
    {
        actors.getShared(Kneeling.class, Kneeling::new).test = kneeling;
    }

    /**
     * Get the reach of the links and the end piece around the position: 8 + links x distance + the size of the end
     * piece.
     * 
     * @param placed The record.
     * @param set The kinds of the stage.
     * @return The reach, meters.
     */
    public static double getReach(Placed placed, ActorSet set)
    {
        final int count = Math.max(0, placed.getParam(PARAM_COUNT));
        final String role;
        if ((placed.getFlags() & BALL) != 0)
        {
            role = ROLE_BALL;
        }
        else
        {
            role = placed.getParam(PARAM_MODE) == PUMP ? ROLE_PLATFORM : ROLE_END;
        }
        final ActorKind end = set.getRole(role);
        final double size = end == null ? 0.0 : end.getSheet().cellWidth();
        return Scale.toMeters(FIRST_RADIUS + (double) count * Math.abs(placed.getParam(PARAM_DISTANCE))) + size;
    }

    /**
     * Create the behaviour.
     */
    public SwingingPlatform()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        final Placed placed = actor.getRecord();
        actor.setBits(Actor.CHECKING | Actor.HITABLE);
        actor.setHitPoints(Actor.CANNOT_BE_HIT);
        actor.getAnimation().start(Chunks.STAR);
        angle = placed.getParam(PARAM_ANGLE) << SHIFT;
        speed = placed.getParam(PARAM_SPEED) * SPEED_FACTOR;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        final Placed placed = actor.getRecord();
        if (!created)
        {
            created = true;
            create(actors, id, actor, placed);
            Chains.placeChain(actors, parts, parts.length, angle >> SHIFT & WHOLE);
        }
        angle += speed;
        int whole = angle >> SHIFT & WHOLE;
        final int first = placed.getParam(PARAM_ANGLE);
        final int second = placed.getParam(PARAM_LIMIT);
        if (first != second)
        {
            whole = limit(actors, id, actor, whole, Math.min(first, second), Math.max(first, second));
        }
        angle = whole << SHIFT | angle & FRACTION;
        speed = accelerate(speed, whole, placed.getParam(PARAM_MODE), isKneeling(actors));
        Chains.placeChain(actors, parts, parts.length, whole);
    }

    /**
     * Keep the angle between its limits (point 2): at a limit the speed is negated, with the effect even out of the
     * screen.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param whole The whole part of the angle.
     * @param lo The smaller limit.
     * @param hi The greater limit.
     * @return The whole part of the angle.
     */
    private int limit(Actors actors, long id, Actor actor, int whole, int lo, int hi)
    {
        int next = whole;
        if (whole < lo || whole > hi)
        {
            speed = -speed;
            next = whole < lo ? lo : hi;
            final int sound = actor.getKind().getInt(LIMIT_SOUND, -1);
            if (sound >= 0)
            {
                actors.soundAlways(id, sound);
            }
        }
        return next;
    }

    /**
     * Tell if a hero stands on the end piece and kneels (point 5).
     *
     * @param actors The actors of the play.
     * @return {@code true} if he kneels on it.
     */
    private boolean isKneeling(Actors actors)
    {
        final long last = parts.length == 0 ? World.NO_OBJECT : parts[parts.length - 1];
        if (!actors.exists(last) || !actors.get(last).getContacts().isStoodOn())
        {
            return false;
        }
        final long hero = actors.getSimulation().getHero(actors.get(last).getContacts().getStanding());
        return actors.getShared(Kneeling.class, Kneeling::new).test.test(hero);
    }

    /**
     * Create the links and the end piece, each a part of the chain of the one before (first step).
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param placed Its record.
     */
    private void create(Actors actors, long id, Actor actor, Placed placed)
    {
        final int count = Math.max(0, placed.getParam(PARAM_COUNT));
        final int distance = placed.getParam(PARAM_DISTANCE);
        final boolean ball = (placed.getFlags() & BALL) != 0;
        final String endRole;
        if (ball)
        {
            endRole = ROLE_BALL;
        }
        else
        {
            endRole = placed.getParam(PARAM_MODE) == PUMP ? ROLE_PLATFORM : ROLE_END;
        }
        final ActorKind link = actors.getSet().getRole(ROLE_CHAIN);
        final ActorKind end = actors.getSet().getRole(endRole);
        final Transformable transformable = actors.getTransformable(id);
        final int x = ActorUnits.x(transformable.getX());
        final int y = ActorUnits.y(transformable.getY());
        final long[] made = new long[count + 1];
        int madeCount = 0;
        Actor previous = actor;
        for (int i = 0; i < count && link != null; i++)
        {
            made[madeCount] = Chains.createLink(actors, link, x, y, FIRST_RADIUS + i * distance, 0);
            previous.setChainNext(made[madeCount]);
            previous = actors.get(made[madeCount]);
            madeCount++;
        }
        if (end != null)
        {
            final int radius = FIRST_RADIUS + count * distance;
            final long piece;
            if (ball)
            {
                piece = Chains.createLink(actors,
                                         end,
                                         x - END_X,
                                         y - BALL_Y,
                                         radius + BALL_RADIUS,
                                         Actor.CHECKING | Actor.DAMAGING);
            }
            else
            {
                piece = Chains.createLink(actors, end, x - END_X, y, radius, Actor.CHECKING | Actor.WALKABLE);
            }
            made[madeCount] = piece;
            previous.setChainNext(piece);
            madeCount++;
        }
        parts = Arrays.copyOf(made, madeCount);
    }

    /**
     * Get the angle.
     *
     * @return The angle, 16.16, its whole part 0 to 511.
     */
    public int getAngle()
    {
        return angle;
    }

    /**
     * Get the speed.
     *
     * @return The speed, 16.16 units per step.
     */
    public int getSpeed()
    {
        return speed;
    }

    /**
     * Get the links and the end piece.
     *
     * @return The parts, from the first link, the end piece last.
     */
    public long[] getParts()
    {
        return parts.clone();
    }

    /**
     * The test of the kneeling of the heroes of a play.
     */
    private static final class Kneeling
    {
        /** Tells if a hero kneels. */
        private LongPredicate test = hero -> false;

        /**
         * Create the test: no hero kneels.
         */
        Kneeling()
        {
            super();
        }
    }
}
