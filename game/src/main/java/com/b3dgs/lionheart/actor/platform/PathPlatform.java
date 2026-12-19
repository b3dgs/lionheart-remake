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
package com.b3dgs.lionheart.actor.platform;

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorAnimation;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.core.CollisionLayers;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 0: a linear platform, visiting a list of points, that the hero stands on and that springs under him
 * (docs/reference/specs/objects-common.md, "Type 0: linear platform"). It cannot be walked on while it turns.
 * 
 * <p>
 * Parameter 1: the speed, 100 for 1 pixel per step (a factor of 656 / 65,536 per unit); then one waypoint each three
 * parameters: offset x, offset y from the previous point (pixels, y downwards), pause in steps, negative for no
 * warning. Flags of its record: bit 1, back through the same points; bit 2, springs under the hero. Speeds and
 * progress are counted in 16.16 fixed point, as the original, so that the stops and the steps short of each point are
 * the same. Its offset is the one of the frame shown plus the one of the spring.
 */
public final class PathPlatform implements ActorBehaviour
{
    /** Speed factor: a parameter of 100 gives 65,600 / 65,536 pixels per step (objects-common.md, "Constants"). */
    public static final int SPEED_FACTOR = 656;
    /** Pause before the first warning: the pause of the first leg is not used the first time (initialisation 3). */
    public static final int FIRST_PAUSE = 2;
    /** Effect of a warning. */
    public static final int SOUND_WARN = 15;
    /** Flag of the record: back through the same points. */
    public static final int FLAG_PING_PONG = 1 << 1;
    /** Flag of the record: springs under the hero. */
    public static final int FLAG_SPRING = 1 << 2;
    /** Highest count of the spring. */
    public static final int SPRING_TOP = 10;
    /** Sinking of the spring by its count, pixels downwards (objects-common.md, "Spring", 4). */
    private static final int[] SINK =
    {
        0, 1, 2, 3, 4, 4, 5, 5, 6, 6, 6
    };
    /** Rise of the spring bumped from below by its count, pixels downwards; the count of 10 reads 0. */
    private static final int[] BUMP =
    {
        -2, -4, -5, -6, -5, -4, -3, -2, -1, 0, 0
    };
    /** Parameters of a waypoint. */
    private static final int WAYPOINT = 3;
    /** Shift of the whole part of a 16.16 value. */
    private static final int WHOLE = 16;
    /** One pixel in 16.16. */
    private static final double ONE = 1 << WHOLE;

    /** Speed parameter. */
    private int speed;
    /** Number of waypoints. */
    private int waypoints;
    /** Index of the waypoint, negative on the way back. */
    private int index;
    /** Pause counter. */
    private int pause;
    /** {@code true} for no warning at the end of the leg. */
    private boolean silent;
    /** {@code true} if the main axis is y. */
    private boolean vertical;
    /** Horizontal speed, 16.16 pixels per step, to the right. */
    private int speedX;
    /** Vertical speed, 16.16 pixels per step, downwards. */
    private int speedY;
    /** Horizontal progress, 16.16 pixels. */
    private int progressX;
    /** Vertical progress, 16.16 pixels. */
    private int progressY;
    /** Target of the main axis, pixels. */
    private int target;
    /** Count of the spring, 0 to 10. */
    private int spring;
    /** {@code true} once the spring sank fully under the hero. */
    private boolean done;
    /** {@code true} when bumped from below. */
    private boolean bumped;

    /**
     * Create the behaviour.
     */
    public PathPlatform()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        final Placed placed = actor.getRecord();
        speed = placed.getParam(1);
        waypoints = Math.max(0, placed.getParamCount() - 1) / WAYPOINT;
        actor.getAnimation().start(Chunks.MOVE);
        actor.setBits(Actor.CHECKING | Actor.WALKABLE);
        index = 0;
        prepare(placed, 0);
        pause = FIRST_PAUSE;
    }

    /**
     * Prepare a waypoint.
     * 
     * @param placed The record.
     * @param waypoint The index of the waypoint.
     */
    private void prepare(Placed placed, int waypoint)
    {
        final int first = 2 + waypoint * WAYPOINT;
        final int dx = placed.getParam(first);
        final int dy = placed.getParam(first + 1);
        final int wait = placed.getParam(first + 2);
        vertical = Math.abs(dy) > Math.abs(dx);
        final int main = vertical ? dy : dx;
        final int other = vertical ? dx : dy;
        final int mainSpeed = Integer.signum(main) * speed * SPEED_FACTOR;
        final int otherSpeed;
        if (main == 0)
        {
            otherSpeed = 0;
        }
        else
        {
            otherSpeed = Integer.signum(other) * (speed * Math.abs(other) / Math.abs(main)) * SPEED_FACTOR;
        }
        speedX = vertical ? otherSpeed : mainSpeed;
        speedY = vertical ? mainSpeed : otherSpeed;
        target = main;
        progressX = 0;
        progressY = 0;
        pause = Math.abs(wait);
        silent = wait < 0;
    }

    /**
     * Let the hero stand on the platform, except while it turns.
     * 
     * @param actor The trait.
     * @param animation Its animation.
     */
    private static void updateWalkable(Actor actor, ActorAnimation animation)
    {
        if (animation.is(Chunks.TURN))
        {
            actor.clear(Actor.WALKABLE);
        }
        else
        {
            actor.set(Actor.WALKABLE);
        }
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        final ActorAnimation animation = actor.getAnimation();
        updateWalkable(actor, animation);
        if (animation.advance() == ActorAnimation.END
            && (animation.is(Chunks.TURN) || animation.is(Chunks.WARN) && !animation.start(Chunks.TURN)))
        {
            animation.start(Chunks.MOVE);
        }
        progressX += speedX;
        progressY += speedY;
        final int progress = (vertical ? progressY : progressX) >> WHOLE;
        final boolean over = target >= 0 ? progress >= target : progress <= target;
        if (!over)
        {
            final int way = index < 0 ? -1 : 1;
            actor.setMotion(Scale.toMeters(way * speedX / ONE), -Scale.toMeters(way * speedY / ONE));
        }
        else
        {
            pause--;
            if (pause >= 0)
            {
                speedX = 0;
                speedY = 0;
            }
            else
            {
                endLeg(actors, id, actor);
            }
        }
        spring(actors, actor);
    }

    /**
     * End a leg: warn, turn, and prepare the next waypoint (step 7).
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void endLeg(Actors actors, long id, Actor actor)
    {
        final ActorAnimation animation = actor.getAnimation();
        if (!silent && animation.start(Chunks.WARN))
        {
            actors.sound(id, SOUND_WARN);
        }
        if (!animation.is(Chunks.WARN))
        {
            animation.start(Chunks.TURN);
        }
        next(actors, id, actor.getRecord());
    }

    /**
     * Go to the next waypoint (step 7.2).
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param placed The record.
     */
    private void next(Actors actors, long id, Placed placed)
    {
        final boolean pingPong = placed.hasFlag(FLAG_PING_PONG);
        if (index >= 0 && index + 1 < waypoints)
        {
            index++;
            prepare(placed, index);
        }
        else if (index >= 0 && index + 1 == waypoints && pingPong)
        {
            index = -waypoints;
            prepare(placed, waypoints - 1);
        }
        else if (index < 0 && index + 1 < 0)
        {
            index++;
            prepare(placed, -index - 1);
        }
        else
        {
            index = 0;
            prepare(placed, 0);
            final Transformable transformable = actors.getTransformable(id);
            transformable.setPosition(placed.getX(), placed.getTop());
            transformable.setPreviousPosition(placed.getX(), placed.getTop());
        }
    }

    /**
     * Run the spring (objects-common.md, "Spring"): its offset, added to the offset of the frame shown
     * ({@code GetOffset}, objects.md), moves the picture and the box the hero stands on. The frames of the warning of
     * the turning platform (object 10 of world 1) have their offsets: it shakes up and down before it turns, and the
     * hero on it with it (collisions.md, "Carrying"). Not bumped and warning, it sets the vertical window of the
     * camera of the hero on it (step 2).
     * 
     * @param actors The actors of the play.
     * @param actor The trait.
     */
    private void spring(Actors actors, Actor actor)
    {
        if (actor.getContacts().isTouched() && actor.getContacts().isHeadBang())
        {
            bumped = true;
        }
        if (!bumped && actor.getAnimation().is(Chunks.WARN))
        {
            actors.setWindow(actor.getContacts().getStanding());
        }
        final int before = spring;
        press(actor, bumped || actor.getContacts().isStoodOn());
        final int offset = bumped ? BUMP[before] : SINK[before];
        if (bumped && offset == 0)
        {
            bumped = false;
            spring = 0;
        }
        final ActorAnimation animation = actor.getAnimation();
        actor.setOffset(animation.getFrameOffsetX(), animation.getFrameOffsetY() - Scale.toMeters(offset));
    }

    /**
     * Count the spring down when free, up to its top when pressed, then down again until it is free.
     * 
     * @param actor The trait.
     * @param pressed {@code true} if a hero stands on it or bumped it.
     */
    private void press(Actor actor, boolean pressed)
    {
        if (!pressed)
        {
            done = false;
            spring = Math.max(0, spring - 1);
        }
        else if (done)
        {
            spring = Math.max(0, spring - 1);
        }
        else if (spring == SPRING_TOP)
        {
            done = true;
            spring = SPRING_TOP - 1;
        }
        else if (actor.getRecord().hasFlag(FLAG_SPRING))
        {
            spring++;
        }
    }

    /**
     * Get the count of the spring.
     * 
     * @return The count, 0 to {@link #SPRING_TOP}.
     */
    public int getSpring()
    {
        return spring;
    }

    @Override
    public int getLayer()
    {
        return CollisionLayers.PLATFORM;
    }
}
