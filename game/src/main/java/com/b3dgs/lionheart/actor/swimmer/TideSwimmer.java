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
package com.b3dgs.lionheart.actor.swimmer;

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorAnimation;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.HitCheck;
import com.b3dgs.lionheart.actor.WaterLine;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 102: a swimmer that floats a little under the line of the water, goes up and down with it, swims from its place
 * to the end of its way and back, and may hop out of the water from time to time (docs/remake/underworld.md, "Tide
 * swimmer"). Its contact hurts, a stroke pushes it back.
 * 
 * <p>
 * Parameter 1: the length of its way, pixels; 2: its speed, 100 for 1 pixel per step, negative to go to the left first;
 * 3: the hit points. Values of the type file: {@value #IMMERSION}, the depth of its feet under the line, tenths of a
 * pixel; {@value #HOP}, the steps between two hops, 0 for none. Parts of {@code move} and of {@code turn}: 0 to the
 * right, or from the right to the left; 1 to the left. Parts of {@code jump}: 0 and 1 the hop to the right and to the
 * left, 2 and 3 its fall. Put over the water, it falls into it.
 */
public final class TideSwimmer implements ActorBehaviour
{
    /** Name of the value of the depth of its feet under the line of the water, tenths of a pixel. */
    public static final String IMMERSION = "immersion";
    /** Name of the value of the steps between two hops. */
    public static final String HOP = "hop";
    /** Speed of a hop at its start, pixels per step. */
    public static final double HOP_SPEED = 4.2;
    /** Slowing of a hop, pixels per step at each step. */
    public static final double HOP_SLOWING = 0.22;
    /** Gravity of the fall that ends a hop, pixels per step at each step. */
    public static final double GRAVITY = 0.1;
    /** Fastest fall, pixels per step. */
    public static final double FALL_MAX = 3.0;
    /** Push of a stroke at its start, pixels per step, down to 0 with the flash. */
    public static final double PUSH = 1.0;
    /** Parameter of the length of the way. */
    private static final int PARAM_WAY = 1;
    /** Parameter of the speed. */
    private static final int PARAM_SPEED = 2;
    /** Parameter of the hit points. */
    private static final int PARAM_HIT_POINTS = 3;
    /** Unit of the speed. */
    private static final double SPEED_UNIT = 100.0;
    /** Unit of the immersion. */
    private static final double IMMERSION_UNIT = 10.0;
    /** First part of the fall. */
    private static final int FALL_PART = 2;
    /** Error of the sums of the positions, meters. */
    private static final double EPSILON = 1.0E-9;

    /** What it does. */
    private enum State
    {
        /** Swims on its way. */
        SWIM,
        /** Turns at an end of its way. */
        TURN,
        /** Goes up out of the water. */
        HOP,
        /** Falls back into it. */
        FALL
    }

    /** The reaction to the strokes. */
    private final HitCheck hits = new HitCheck();
    /** What it does. */
    private State state = State.SWIM;
    /** {@code true} if it looks to the left. */
    private boolean left;
    /** Left end of its way, meters. */
    private double first;
    /** Right end of its way, meters. */
    private double last;
    /** Speed of its swim, meters per step. */
    private double speed;
    /** Vertical speed of its hop, pixels per step, upwards. */
    private double rise;
    /** Steps since the last hop. */
    private int rested;
    /** Side of the last stroke, 1 to the right. */
    private int way;

    /**
     * Create the behaviour.
     */
    public TideSwimmer()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.HITABLE | Actor.DAMAGING);
        actor.setHitPoints(actor.getRecord().getParam(PARAM_HIT_POINTS));
        final int given = actor.getRecord().getParam(PARAM_SPEED);
        final double length = Scale.toMeters(actor.getRecord().getParam(PARAM_WAY));
        final double x = actors.getTransformable(id).getX();
        left = given < 0;
        first = left ? x - length : x;
        last = left ? x : x + length;
        speed = Scale.toMeters(Math.abs(given) / SPEED_UNIT);
        rested = 0;
        state = isOver(actors, id, actor) ? State.FALL : State.SWIM;
        rise = 0.0;
        actor.getAnimation().start(Chunks.MOVE, getPart());
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        final int code = actor.getAnimation().advance();
        rested++;
        final double moveX;
        if (hits.check(actors, id, actor, HitCheck.NO_PUSH))
        {
            moveX = push(actor);
        }
        else
        {
            decide(actors, id, actor, code);
            moveX = getSwim();
        }
        actor.setMotion(moveX, getMoveY(actors, id, actor));
    }

    /**
     * Get the part of its animations of the side it looks to.
     * 
     * @return The part, 0 for the right, 1 for the left.
     */
    private int getPart()
    {
        return left ? 1 : 0;
    }

    /**
     * Get the move of its swim: none while it turns.
     * 
     * @return The move, meters, to the right.
     */
    private double getSwim()
    {
        final double move;
        if (state == State.TURN)
        {
            move = 0.0;
        }
        else
        {
            move = left ? -speed : speed;
        }
        return move;
    }

    /**
     * Get the move of the push of a stroke. A stroke ends a hop.
     * 
     * @param actor Its trait.
     * @return The move, meters, to the right.
     */
    private double push(Actor actor)
    {
        if (actor.getContacts().isGotHit())
        {
            way = actor.getContacts().getWay();
        }
        if (state == State.HOP)
        {
            fall(actor);
        }
        return actor.isDead() ? 0.0 : Scale.toMeters(way * PUSH * actor.getFlashSteps() / HitCheck.FLASH_HIT);
    }

    /**
     * End a hop: it falls from there, with the picture of the fall.
     * 
     * @param actor Its trait.
     */
    private void fall(Actor actor)
    {
        state = State.FALL;
        rise = 0.0;
        actor.getAnimation().start(Chunks.JUMP, FALL_PART + getPart());
    }

    /**
     * Decide what it does in the step.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param code The code of its animation.
     */
    private void decide(Actors actors, long id, Actor actor, int code)
    {
        final ActorAnimation animation = actor.getAnimation();
        if (state == State.TURN && code != ActorAnimation.RUNNING)
        {
            state = State.SWIM;
            left = !left;
            animation.start(Chunks.MOVE, getPart());
        }
        else if (state == State.SWIM)
        {
            final int pause = actor.getKind().getInt(HOP, 0);
            final double x = actors.getTransformable(id).getX();
            if (pause > 0 && rested >= pause)
            {
                rested = 0;
                state = State.HOP;
                rise = HOP_SPEED;
                animation.start(Chunks.JUMP, getPart());
            }
            else if (left ? x <= first + EPSILON : x >= last - EPSILON)
            {
                state = State.TURN;
                animation.start(Chunks.TURN, getPart());
            }
        }
    }

    /**
     * Get its vertical move: with the water, or the one of its hop.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @return The move, meters, upwards.
     */
    private double getMoveY(Actors actors, long id, Actor actor)
    {
        final double line = getFloat(actors, actor);
        final double y = actors.getTransformable(id).getY();
        double move = Double.isNaN(line) ? 0.0 : line - y;
        if (state == State.HOP)
        {
            rise -= HOP_SLOWING;
            if (rise > 0.0)
            {
                move = Scale.toMeters(rise);
            }
            else
            {
                fall(actor);
            }
        }
        if (state == State.FALL)
        {
            rise = Math.max(-FALL_MAX, rise - GRAVITY);
            if (Scale.toMeters(rise) > move)
            {
                move = Scale.toMeters(rise);
            }
            else
            {
                state = State.SWIM;
                actor.getAnimation().start(Chunks.MOVE, getPart());
            }
        }
        return move;
    }

    /**
     * Get the height of its place when it floats.
     * 
     * @param actors The actors of the play.
     * @param actor Its trait.
     * @return The height, meters, y upwards, {@link Double#NaN} without water.
     */
    private static double getFloat(Actors actors, Actor actor)
    {
        final double depth = Scale.toMeters(actor.getKind().getInt(IMMERSION, 0) / IMMERSION_UNIT);
        return WaterLine.get(actors).getLine() - depth + actor.getKind().getFile().baseLine();
    }

    /**
     * Tell if it is over the place where it floats.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @return {@code true} over it, {@code false} without water.
     */
    private static boolean isOver(Actors actors, long id, Actor actor)
    {
        final Transformable transformable = actors.getTransformable(id);
        return transformable.getY() > getFloat(actors, actor) + EPSILON;
    }

    /**
     * Tell if it looks to the left.
     * 
     * @return {@code true} to the left.
     */
    boolean isLeft()
    {
        return left;
    }

    /**
     * Tell if it turns.
     * 
     * @return {@code true} at an end of its way.
     */
    boolean isTurning()
    {
        return state == State.TURN;
    }

    /**
     * Tell if it is out of the water: in a hop or in a fall.
     * 
     * @return {@code true} out of it.
     */
    boolean isOut()
    {
        return state == State.HOP || state == State.FALL;
    }
}
