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
import com.b3dgs.lionheart.actor.ActorGround;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.HitCheck;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 7: a heavy walker that turns at walls, slides down steep slopes and falls into holes
 * (docs/reference/specs/objects-common.md, "Type 7: Godzilla"). A hit takes the strength of the stroke and pushes it
 * back 10 steps; the last hit, or a ground that hurts, kills it after 5 steps of flash.
 * 
 * <p>
 * Parameter 1: the speed, 100 for 1 pixel per step; parameter 2: the first direction, not 0 to the right; parameter
 * 3: the hit points. Parts: {@code move}, {@code jump}, {@code slid} 0 to the right, 1 to the left; {@code turn} 0 to
 * the left, 1 to the right.
 */
public final class SlopeWalker implements ActorBehaviour
{
    /** Step back at a wall or a slope that turns it, 2 pixels. */
    public static final double STEP_BACK = Scale.toMeters(2.0);
    /** Highest drop it walks down, 8 pixels: deeper, it falls. */
    public static final double DROP = Scale.toMeters(8.0);
    /** Parameter of the hit points. */
    private static final int PARAM_HIT_POINTS = 3;
    /** Acceleration of a slide, 16.16 pixels per step ({@code $200}). */
    private static final int SLIDE_ACCELERATION = 0x200;
    /** Fastest slide, 2 pixels per step ({@code $20000}). */
    private static final int SLIDE_MAX = 0x20000;
    /** Slope that goes down to the right, steep. */
    private static final int DOWN_RIGHT = ActorGround.SLOPE_60;
    /** Slope that goes down to the left, steep. */
    private static final int DOWN_LEFT = ActorGround.SLOPE_60 + 1;

    /** The reaction to the strokes. */
    private final HitCheck hits = new HitCheck();
    /** Walking speed W, 16.16 pixels per step. */
    private int walk;
    /** Sliding speed, 16.16 pixels per step. */
    private int slide;
    /** Upward speed U, 16.16 pixels per step. */
    private int rise;
    /** {@code true} when it goes right. */
    private boolean right;

    /**
     * Create the behaviour.
     */
    public SlopeWalker()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        final Placed record = actor.getRecord();
        walk = record.getParam(1) * Walk.SPEED_FACTOR;
        right = record.getParam(2) != 0;
        actor.setHitPoints(record.getParam(PARAM_HIT_POINTS));
        actor.setBits(Actor.HITABLE | Actor.CHECKING | Actor.DAMAGING);
        actor.getAnimation().start(Chunks.MOVE, getPart());
    }

    /**
     * Get the part of its direction.
     * 
     * @return 0 to the right, 1 to the left.
     */
    private int getPart()
    {
        return right ? 0 : 1;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (hits.check(actors, id, actor, getPart()))
        {
            return;
        }
        final ActorAnimation animation = actor.getAnimation();
        final int code = animation.advance();
        if (animation.is(Chunks.TURN))
        {
            if (code == ActorAnimation.END)
            {
                animation.start(Chunks.MOVE, getPart());
            }
        }
        else if (animation.is(Chunks.JUMP))
        {
            fall(actors, id, actor);
        }
        else if (Walk.findGround(actors, id, actor))
        {
            onGround(actors, id, actor);
        }
        else
        {
            startFall(actor);
        }
    }

    /**
     * Fall, or just pushed by a hit, until it lands (point 4).
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void fall(Actors actors, long id, Actor actor)
    {
        rise = Math.max(-Walk.FALL_MAX, rise - Walk.GRAVITY);
        if (Walk.findGround(actors, id, actor) && Walk.getFeet(actors, id, actor) < actors.getGround().getHeight())
        {
            actors.sound(id, Walk.SOUND_LAND);
            actor.getAnimation().start(Chunks.MOVE, getPart());
            onGround(actors, id, actor);
        }
        else
        {
            actor.setMotion(Walk.toMeters(right ? walk : -walk), Walk.toMeters(rise));
        }
    }

    /**
     * Walk, slide or turn on the ground found (points 6 to 8).
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void onGround(Actors actors, long id, Actor actor)
    {
        final ActorGround ground = actors.getGround();
        final Transformable transformable = actors.getTransformable(id);
        final double y = ground.getHeight() + actor.getKind().getFile().baseLine();
        if (y < transformable.getY() - DROP)
        {
            startFall(actor);
        }
        else if (ground.isHurting())
        {
            transformable.setPosition(transformable.getX(), y);
            actors.sound(id, HitCheck.SOUND_HIT);
            actor.setHitPoints(0);
            actor.set(Actor.CHECKING, false);
            actor.setFlashSteps(HitCheck.FLASH_DEATH);
        }
        else
        {
            transformable.setPosition(transformable.getX(), y);
            move(actor, transformable, ground.getValue());
        }
    }

    /**
     * Walk, slide or turn by the ground (point 8).
     * 
     * @param actor The trait.
     * @param transformable Its position.
     * @param value The value of the ground.
     */
    private void move(Actor actor, Transformable transformable, int value)
    {
        final int down = right ? DOWN_RIGHT : DOWN_LEFT;
        final int up = right ? DOWN_LEFT : DOWN_RIGHT;
        final int wall = right ? ActorGround.WALL_RIGHT : ActorGround.WALL_LEFT;
        if (value == down)
        {
            slide(actor);
        }
        else if (value == up || isWall(value, wall))
        {
            turn(actor, transformable);
        }
        else
        {
            walk(actor, transformable);
        }
    }

    /**
     * Step back and turn.
     * 
     * @param actor The trait.
     * @param transformable Its position.
     */
    private void turn(Actor actor, Transformable transformable)
    {
        transformable.setPosition(transformable.getX() + (right ? -STEP_BACK : STEP_BACK), transformable.getY());
        right = !right;
        actor.getAnimation().start(Chunks.TURN, right ? 1 : 0);
    }

    /**
     * Walk on, after a step forward at the end of a turn or a slide.
     * 
     * @param actor The trait.
     * @param transformable Its position.
     */
    private void walk(Actor actor, Transformable transformable)
    {
        if (!actor.getAnimation().is(Chunks.MOVE))
        {
            transformable.setPosition(transformable.getX() + (right ? STEP_BACK : -STEP_BACK), transformable.getY());
            actor.getAnimation().start(Chunks.MOVE, getPart());
        }
        actor.setMotion(Walk.toMeters(right ? walk : -walk), 0.0);
    }

    /**
     * Tell if a ground value has a wall on the way.
     * 
     * @param value The value of the ground.
     * @param wall The bit of the wall on the way.
     * @return {@code true} if it must turn.
     */
    private static boolean isWall(int value, int wall)
    {
        return value > ActorGround.SLOPE && (value & wall) != 0;
    }

    /**
     * Slide down a steep slope, faster at each step.
     * 
     * @param actor The trait.
     */
    private void slide(Actor actor)
    {
        if (!actor.getAnimation().is(Chunks.SLID))
        {
            slide = walk;
            actor.getAnimation().start(Chunks.SLID, getPart());
        }
        slide = Math.min(SLIDE_MAX, slide + SLIDE_ACCELERATION);
        actor.setMotion(Walk.toMeters(right ? slide : -slide), 0.0);
    }

    /**
     * Start a fall: no motion in this step.
     * 
     * @param actor The trait.
     */
    private void startFall(Actor actor)
    {
        rise = 0;
        actor.getAnimation().start(Chunks.JUMP, getPart());
    }

    /**
     * Tell if it goes right.
     * 
     * @return {@code true} to the right.
     */
    public boolean isRight()
    {
        return right;
    }

    /**
     * Get the sliding speed.
     * 
     * @return The speed, 16.16 pixels per step.
     */
    public int getSlide()
    {
        return slide;
    }
}
