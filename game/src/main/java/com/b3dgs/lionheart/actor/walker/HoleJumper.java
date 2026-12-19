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
 * Type 3: walks between two columns and jumps over holes and slopes (docs/reference/specs/objects-common.md, "Type 3:
 * Jabberwalky"). Any hit kills it after 5 steps of flash; a ground that hurts kills it at once.
 * 
 * <p>
 * Parameter 1: the speed, 100 for 1 pixel per step; parameter 2: the other end, in tiles. Parts: {@code move} 0 to
 * the right, 1 to the left; {@code turn} 0 to the left, 1 to the right; {@code jump} from part 0 to the right, 4 to
 * the left, one part per phase of the jump. Its picture and its box are moved by the offset of the chunk and of the
 * frame shown ({@code GetOffset} at the end of the step, original/animations.tsv: the chunk {@code JUMP} is 8 pixels
 * higher, its rising frame 14 more), so that its taller frames of the jump stand on its feet.
 */
public final class HoleJumper implements ActorBehaviour
{
    /** Phase: walks. */
    public static final int WALKS = 0;
    /** Phase: crouches before a jump. */
    public static final int CROUCHES = 1;
    /** Phase: rises. */
    public static final int RISES = 2;
    /** Phase: floats. */
    public static final int FLOATS = 3;
    /** Phase: lands. */
    public static final int LANDS = 4;
    /** Steps before a jump from a walk. */
    public static final int CROUCH = 30;
    /** Steps before a jump just after a landing. */
    public static final int CROUCH_AGAIN = 10;
    /** Part of the jump to the left. */
    private static final int JUMP_LEFT = 4;
    /** Farthest tile tried for a jump, in tiles ahead. */
    private static final int REACH = 5;
    /** Start of the search of a landing above the feet, 64 pixels. */
    private static final double LANDING_START = Scale.toMeters(64.0);
    /** Cells of the search of a landing. */
    private static final int LANDING_CELLS = 8;
    /** Numerator of the time of a jump: t = 1600 n / (3 speed). */
    private static final int TIME = 1600;
    /** Denominator factor of the time of a jump. */
    private static final int TIME_SPEED = 3;
    /** Rise per step of time, 16.16 ({@code 4096}). */
    private static final int RISE_PER_TIME = 4096;
    /** Rise of a jump with no landing found, 2.5 pixels ({@code $28000}). */
    private static final int RISE_FAR = 0x28000;
    /** Rise under which it floats, 1.5 pixels ({@code $18000}). */
    private static final int RISE_FLOAT = 0x18000;
    /** Rise under which it lands, -1 pixel ({@code -$10000}). */
    private static final int RISE_LAND = -0x10000;
    /** Speed in the air, times the walk. */
    private static final int AIR_SPEED = 3;
    /** One pixel in 16.16. */
    private static final int ONE = 0x10000;

    /** The reaction to the strokes. */
    private final HitCheck hits = new HitCheck();
    /** Walking speed W, 16.16 pixels per step. */
    private int walk;
    /** Destination, whole pixels. */
    private int destination;
    /** {@code true} when it goes right. */
    private boolean right;
    /** Phase. */
    private int phase;
    /** Steps before the jump. */
    private int counter;
    /** Upward speed U, 16.16 pixels per step. */
    private int rise;
    /** {@code true} just after it jumped off. */
    private boolean jumpedOff;

    /**
     * Get the rise of a jump to a ground at a height.
     * 
     * @param height The height to climb, whole pixels, upwards.
     * @param time The time of the jump, steps, positive.
     * @return The upward speed, 16.16 pixels per step.
     */
    static int getRise(int height, int time)
    {
        final int speed;
        if (height >= 0)
        {
            speed = height / time * ONE + (int) ((long) (height % time) * ONE / time);
        }
        else
        {
            speed = height / time * ONE;
        }
        return speed + time * RISE_PER_TIME;
    }

    /**
     * Create the behaviour.
     */
    public HoleJumper()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        final Placed placed = actor.getRecord();
        walk = placed.getParam(1) * Walk.SPEED_FACTOR;
        destination = placed.getParam(2) * Scale.TILE_PIXELS;
        right = destination > Walk.toWholePixels(placed.getX());
        actor.setBits(Actor.HITABLE | Actor.CHECKING | Actor.DAMAGING);
        actor.getAnimation().start(Chunks.MOVE, right ? 0 : 1);
        phase = WALKS;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (hits.check(actors, id, actor, HitCheck.NO_PUSH))
        {
            return;
        }
        final ActorAnimation animation = actor.getAnimation();
        final int code = animation.advance();
        if (animation.is(Chunks.TURN))
        {
            if (code == ActorAnimation.END)
            {
                animation.start(Chunks.MOVE, right ? 0 : 1);
            }
        }
        else if (phase == WALKS)
        {
            walk(actors, id, actor);
        }
        else if (phase == CROUCHES)
        {
            crouch(actors, id, actor);
        }
        else
        {
            fly(actors, id, actor);
        }
        actor.setOffset(animation.getFrameOffsetX(), animation.getFrameOffsetY());
    }

    /**
     * Walk (phase 0).
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void walk(Actors actors, long id, Actor actor)
    {
        if (!Walk.findGround(actors, id, actor))
        {
            startJump(actor);
        }
        else
        {
            if (!actor.getAnimation().is(Chunks.MOVE))
            {
                actors.sound(id, Walk.SOUND_LAND);
                actor.getAnimation().start(Chunks.MOVE, right ? 0 : 1);
            }
            onGround(actors, id, actor);
        }
    }

    /**
     * Walk on the ground found, from point 3 of the walk.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void onGround(Actors actors, long id, Actor actor)
    {
        Walk.putOnGround(actors, id, actor);
        final ActorGround ground = actors.getGround();
        if (ground.isHurting())
        {
            actors.explode(id);
        }
        else if (ground.getValue() != ActorGround.FLAT)
        {
            startJump(actor);
        }
        else
        {
            phase = WALKS;
            final int x = Walk.toWholePixels(actors.getTransformable(id).getX());
            if (right && x >= destination || !right && x <= destination)
            {
                turn(actor);
            }
            else
            {
                actor.setMotion(Walk.toMeters(right ? walk : -walk), 0.0);
            }
        }
    }

    /**
     * Turn at an end: the other end is the next destination.
     * 
     * @param actor The trait.
     */
    private void turn(Actor actor)
    {
        final Placed placed = actor.getRecord();
        final int start = Walk.toWholePixels(placed.getX());
        destination = destination == start ? placed.getParam(2) * Scale.TILE_PIXELS : start;
        right = !right;
        actor.getAnimation().start(Chunks.TURN, right ? 1 : 0);
    }

    /**
     * Start a jump: it crouches.
     * 
     * @param actor The trait.
     */
    private void startJump(Actor actor)
    {
        jumpedOff = true;
        actor.getAnimation().start(Chunks.JUMP, right ? 0 : JUMP_LEFT);
        counter = phase == WALKS ? CROUCH : CROUCH_AGAIN;
        phase = CROUCHES;
    }

    /**
     * Crouch, and choose the landing (phase 1).
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void crouch(Actors actors, long id, Actor actor)
    {
        counter--;
        final boolean ready;
        if (counter > REACH)
        {
            ready = false;
        }
        else if (counter >= 1)
        {
            ready = aim(actors, id, actor, counter);
        }
        else
        {
            rise = RISE_FAR;
            ready = true;
        }
        if (ready)
        {
            phase = RISES;
            actor.getAnimation().nextPart();
        }
    }

    /**
     * Aim at a landing some tiles ahead: a ground not too steep gives the rise of the jump (phase 1, 2 and 3).
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param ahead The tiles ahead, 1 to 5.
     * @return {@code true} if a landing is found.
     */
    private boolean aim(Actors actors, long id, Actor actor, int ahead)
    {
        final ActorGround ground = actors.getGround();
        final double x = actors.getCenterX(id) + (right ? ahead : -ahead) * Scale.TILE_METERS;
        final double feet = Walk.getFeet(actors, id, actor);
        if (!ground.find(x, feet + LANDING_START, LANDING_CELLS) || ground.getSlope() >= ActorGround.SLOPE_60)
        {
            return false;
        }
        final int height = Walk.toWholePixels(ground.getHeight()) - Walk.toWholePixels(feet);
        final int time = Math.max(1, TIME * ahead / (TIME_SPEED * Math.max(1, actor.getRecord().getParam(1))));
        rise = getRise(height, time);
        return true;
    }

    /**
     * Fly, and land (phases 2 to 4).
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void fly(Actors actors, long id, Actor actor)
    {
        rise = Math.max(-Walk.FALL_MAX, rise - Walk.GRAVITY);
        if (phase == RISES && rise <= RISE_FLOAT)
        {
            phase = FLOATS;
            actor.getAnimation().nextPart();
        }
        if (phase == FLOATS && rise <= RISE_LAND)
        {
            phase = LANDS;
            actor.getAnimation().nextPart();
        }
        if (jumpedOff)
        {
            jumpedOff = false;
        }
        else if (Walk.findGround(actors, id, actor)
                 && Walk.getFeet(actors, id, actor) < actors.getGround().getHeight())
        {
            actors.sound(id, Walk.SOUND_LAND);
            actor.getAnimation().start(Chunks.MOVE, right ? 0 : 1);
            onGround(actors, id, actor);
            return;
        }
        final int speed = AIR_SPEED * walk;
        actor.setMotion(Walk.toMeters(right ? speed : -speed), Walk.toMeters(rise));
    }

    /**
     * Get the phase.
     * 
     * @return The phase, {@link #WALKS} to {@link #LANDS}.
     */
    public int getPhase()
    {
        return phase;
    }

    /**
     * Get the upward speed.
     * 
     * @return The speed, 16.16 pixels per step.
     */
    public int getRise()
    {
        return rise;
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
}
