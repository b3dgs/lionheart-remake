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
package com.b3dgs.lionheart.actor.walker;

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorAnimation;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.core.CollisionLayers;

/**
 * Type 4: crawls around blocks and can be walked on; a moving block in some stages
 * (docs/reference/specs/objects-common.md, "Type 4: moon bug"). It never hurts.
 * 
 * <p>
 * Parameter 1: the speed, 100 for 1 pixel per step; parameter 2: the first direction, 0 right, 1 down, 2 left, 3 up;
 * then one waypoint each two parameters: the steps to move, then the turn: 1 clockwise, -1 anticlockwise, 0 none.
 * Flags of its record: bit 0, back through the same waypoints; bit 1, can be hit (it freezes); bit 2, cannot be
 * walked on while it turns. Value of the type file {@code "turnSound"}: the effect at the start of a quarter turn, -1
 * for none (effect 31 in world 3). Parts: {@code move} by direction; {@code turn} by direction, + 4 anticlockwise.
 */
public final class BlockCrawler implements ActorBehaviour
{
    /** Name of the value of the effect of a quarter turn. */
    public static final String VALUE_TURN_SOUND = "turnSound";
    /** Flag of the record: back through the same waypoints. */
    public static final int FLAG_PING_PONG = 1;
    /** Flag of the record: can be hit. */
    public static final int FLAG_HITABLE = 1 << 1;
    /** Flag of the record: cannot be walked on while it turns. */
    public static final int FLAG_TURN_NOT_WALKABLE = 1 << 2;
    /** Steps of flash after a hit. */
    public static final int FLASH = 15;
    /** Steps frozen after a hit. */
    public static final int FROZEN_STEPS = 150;
    /** Directions. */
    public static final int DIRECTIONS = 4;
    /** Parts of the anticlockwise turns after the clockwise ones. */
    private static final int ANTICLOCKWISE = 4;
    /** First parameter of the waypoints. */
    private static final int FIRST_WAYPOINT = 3;
    /** No effect. */
    private static final int NO_SOUND = -1;
    /** Horizontal way of each direction. */
    private static final int[] WAY_X =
    {
        1, 0, -1, 0
    };
    /** Vertical way of each direction, upwards. */
    private static final int[] WAY_Y =
    {
        0, -1, 0, 1
    };

    /** Speed, 16.16 pixels per step. */
    private int speed;
    /** Direction, 0 to 3. */
    private int direction;
    /** Number of waypoints. */
    private int waypoints;
    /** Current waypoint, negative on the way back. */
    private int current;
    /** Steps left in the leg. */
    private int steps;
    /** Half turns left. */
    private int halfTurns;
    /** Steps frozen left. */
    private int frozen;

    /**
     * Create the behaviour.
     */
    public BlockCrawler()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        final Placed placed = actor.getRecord();
        speed = placed.getParam(1) * Walk.SPEED_FACTOR;
        direction = Math.floorMod(placed.getParam(2), DIRECTIONS);
        waypoints = Math.max(0, placed.getParamCount() - 2) / 2;
        actor.setBits(Actor.WALKABLE);
        if (placed.hasFlag(FLAG_HITABLE))
        {
            actor.set(Actor.HITABLE);
        }
        current = 0;
        prepare(actor);
    }

    /**
     * Prepare the current waypoint.
     * 
     * @param actor The trait.
     */
    private void prepare(Actor actor)
    {
        final int index = current >= 0 ? current : -current - 1;
        steps = actor.getRecord().getParam(FIRST_WAYPOINT + 2 * index);
        actor.getAnimation().start(Chunks.MOVE, direction);
        actor.set(Actor.WALKABLE);
    }

    /**
     * Count one step of the flash: the crawler can be hit again when it ends.
     * 
     * @param actor The trait, flashing.
     */
    private static void countFlash(Actor actor)
    {
        actor.setFlashSteps(actor.getFlashSteps() - 1);
        if (actor.getFlashSteps() == 0)
        {
            actor.set(Actor.HITABLE);
        }
        else
        {
            actor.clear(Actor.HITABLE);
        }
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (actor.getContacts().isGotHit())
        {
            actor.setFlashSteps(FLASH);
            actor.clear(Actor.HITABLE);
            frozen = FROZEN_STEPS;
        }
        if (frozen != 0)
        {
            frozen--;
            if (actor.getFlashSteps() != 0)
            {
                countFlash(actor);
            }
            return;
        }
        final ActorAnimation animation = actor.getAnimation();
        final int code = animation.advance();
        boolean moves = true;
        if (animation.is(Chunks.TURN))
        {
            if (code != ActorAnimation.END)
            {
                moves = false;
            }
            else if (halfTurns != 0)
            {
                half(actor);
                moves = false;
            }
            else
            {
                moves = next(actors, id, actor);
            }
        }
        if (moves)
        {
            leg(actors, id, actor);
        }
    }

    /**
     * Move on the leg, or end it (points 5 to 8).
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void leg(Actors actors, long id, Actor actor)
    {
        steps--;
        if (steps >= 0)
        {
            actor.setMotion(Walk.toMeters(speed * WAY_X[direction]), Walk.toMeters(speed * WAY_Y[direction]));
        }
        else
        {
            final int turnIndex = current >= 0 ? current : -current - 2;
            if (turnIndex < 0)
            {
                halfTurn(actor);
            }
            else
            {
                turn(actors, id, actor, turnIndex);
            }
        }
    }

    /**
     * Turn at the end of a leg, by the turn of its waypoint (points 7 and 8).
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param turnIndex The index of the waypoint of the turn.
     */
    private void turn(Actors actors, long id, Actor actor, int turnIndex)
    {
        final int turn = actor.getRecord().getParam(FIRST_WAYPOINT + 2 * turnIndex + 1) * (current < 0 ? -1 : 1);
        if (turn == 0)
        {
            if (next(actors, id, actor))
            {
                leg(actors, id, actor);
            }
        }
        else
        {
            if (actor.getRecord().hasFlag(FLAG_TURN_NOT_WALKABLE))
            {
                actor.clear(Actor.WALKABLE);
            }
            final int sound = actor.getKind().getInt(VALUE_TURN_SOUND, NO_SOUND);
            if (sound != NO_SOUND)
            {
                actors.sound(id, sound);
            }
            actor.getAnimation().start(Chunks.TURN, direction + (turn < 0 ? ANTICLOCKWISE : 0));
            direction = Math.floorMod(direction + turn, DIRECTIONS);
        }
    }

    /**
     * Go to the next waypoint.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @return {@code true} if it goes on with the leg in this step, {@code false} if it ended the step.
     */
    private boolean next(Actors actors, long id, Actor actor)
    {
        final Placed placed = actor.getRecord();
        boolean goes = true;
        if (current >= 0 && current + 1 < waypoints || current < 0 && current + 1 < 0)
        {
            current++;
            prepare(actor);
        }
        else if (current >= 0 && current + 1 == waypoints && placed.hasFlag(FLAG_PING_PONG))
        {
            current = -(waypoints + 1);
            halfTurn(actor);
            goes = false;
        }
        else
        {
            current = 0;
            direction = Math.floorMod(placed.getParam(2), DIRECTIONS);
            final Transformable transformable = actors.getTransformable(id);
            transformable.setPosition(placed.getX(), placed.getTop());
            transformable.setPreviousPosition(placed.getX(), placed.getTop());
            prepare(actor);
        }
        return goes;
    }

    /**
     * Start a half turn: two quarters.
     * 
     * @param actor The trait.
     */
    private void halfTurn(Actor actor)
    {
        halfTurns = 2;
        if (actor.getRecord().hasFlag(FLAG_TURN_NOT_WALKABLE))
        {
            actor.clear(Actor.WALKABLE);
        }
        half(actor);
    }

    /**
     * Do one quarter of a half turn.
     * 
     * @param actor The trait.
     */
    private void half(Actor actor)
    {
        halfTurns--;
        actor.getAnimation().start(Chunks.TURN, direction);
        direction = (direction + 1) % DIRECTIONS;
    }

    /**
     * Get the direction.
     * 
     * @return 0 right, 1 down, 2 left, 3 up.
     */
    public int getDirection()
    {
        return direction;
    }

    /**
     * Get the current waypoint.
     * 
     * @return The waypoint, negative on the way back.
     */
    public int getCurrent()
    {
        return current;
    }

    @Override
    public int getLayer()
    {
        return CollisionLayers.PLATFORM;
    }
}
