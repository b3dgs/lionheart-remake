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
import com.b3dgs.lionheart.actor.ActorGround;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.HitCheck;
import com.b3dgs.lionheart.actor.ground.WaterLine;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 59: a stone that floats on the lava or lies on the ground, pushed away by the strokes of the hero
 * (docs/reference/specs/objects-castle-flight.md, "59 MovingStone"). It can be hit and stood on, hurts nobody, cannot
 * be destroyed and passes through the walls. On the lava it sinks under the hero and rises again. Its parameter is not
 * read. Its speeds are positive to the right and down.
 */
public final class FloatingStone implements ActorBehaviour
{
    /** Steps of flash after a hit, while the hits are ignored. */
    static final int FLASH = 15;
    /** Speed x given by a hit, 16.16 pixels per step. */
    static final int PUSH = 4 * ActorUnits.ONE;
    /** Height of its water line over its top, pixels ({@code y + 32 - 24}). */
    static final int WATER_TOP = 8;
    /** Highest distance to the water line that floats, pixels. */
    static final int FLOAT_LIMIT = 1;
    /** Height of its bottom under its top, pixels ({@code y + 32}). */
    static final int BOTTOM = 32;
    /** Column of the ground scan right of its x, pixels ({@code x + 16}). */
    static final int SCAN_X = 16;
    /** Start of the ground scan under its top, pixels ({@code y + 16}). */
    static final int SCAN_Y = 16;
    /** Cells of the ground scan. */
    static final int SCAN_CELLS = 2;
    /** Highest step it climbs, pixels. */
    static final int CLIMB = 10;
    /** Gravity, 16.16 per step (0.125 pixel). */
    static final int GRAVITY = ActorUnits.ONE / 8;
    /** Highest vertical move, pixels. */
    static final int MOVE_LIMIT = 8;
    /** Shift of the friction. */
    static final int FRICTION = 3;
    /** Rise of the sink with the hero on it, per step. */
    static final int SINK_STEP = 4;
    /** Highest sink, below which it still grows. */
    static final int SINK_LIMIT = 96;
    /** Fall of the sink without the hero, per step. */
    static final int RISE_STEP = 8;
    /** Shift of the sink to pixels. */
    static final int SINK_SHIFT = 4;

    /** Speed x, 16.16, positive to the right. */
    private int speedX;
    /** Speed y, 16.16, positive down. */
    private int speedY;
    /** The sink on the lava ({@code bob}). */
    private int bob;
    /** {@code true} while it floats. */
    private boolean floats;

    /**
     * Create the behaviour.
     */
    public FloatingStone()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.HITABLE | Actor.WALKABLE);
        actor.setHitPoints(Actor.CANNOT_BE_HIT);
        actor.getAnimation().start(Chunks.MOVE);
        speedX = 0;
        speedY = 0;
        bob = 0;
        floats = false;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        final Transformable transformable = actors.getTransformable(id);
        final int x = ActorUnits.x(transformable.getX());
        final int y = ActorUnits.y(transformable.getY());
        hit(actors, id, actor, x);
        final int move = vertical(actors, transformable, y);
        if (speedX != 0)
        {
            final int friction = !floats && move > 0 ? (speedX >> 1) >> FRICTION : speedX >> FRICTION;
            speedX = friction == 0 ? 0 : speedX - friction;
        }
        int moved = move;
        if (moved > MOVE_LIMIT * ActorUnits.ONE)
        {
            moved = MOVE_LIMIT * ActorUnits.ONE;
            speedY = moved;
        }
        actor.setMotion(ActorUnits.right(speedX), ActorUnits.down(moved));
        if (floats)
        {
            bob(actor.getContacts().isStoodOn());
        }
        actor.setOffset(0.0, -Scale.toMeters(bob >> SINK_SHIFT));
    }

    /**
     * Sink under the hero on the lava, rise without him (point 7).
     *
     * @param stoodOn {@code true} if a hero stands on it.
     */
    private void bob(boolean stoodOn)
    {
        if (!stoodOn)
        {
            bob = Math.max(0, bob - RISE_STEP);
        }
        else if (bob < SINK_LIMIT)
        {
            bob += SINK_STEP;
        }
    }

    /**
     * Take a stroke: pushed away from the hero, then the hits ignored while it flashes (point 1).
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param x Its x, whole pixels.
     */
    private void hit(Actors actors, long id, Actor actor, int x)
    {
        if (actor.getFlashSteps() != 0)
        {
            actor.setFlashSteps(actor.getFlashSteps() - 1);
        }
        else if (!actor.getContacts().isStoodOn() && actor.getContacts().isGotHit())
        {
            actors.sound(id, HitCheck.SOUND_HIT);
            actor.setFlashSteps(FLASH);
            speedX = x >= ActorUnits.lookX(actors, id) ? PUSH : -PUSH;
        }
    }

    /**
     * Get the vertical move of the step: on the lava, on the ground, or falling (points 2 and 3).
     *
     * @param actors The actors of the play.
     * @param transformable Its position.
     * @param y Its top, whole pixels downwards.
     * @return The move, 16.16 pixels, positive down.
     */
    private int vertical(Actors actors, Transformable transformable, int y)
    {
        final double line = WaterLine.get(actors).getLine();
        if (!Double.isNaN(line))
        {
            final int d = ActorUnits.y(line) - (y + WATER_TOP);
            if (d <= FLOAT_LIMIT)
            {
                floats = true;
                return d * ActorUnits.ONE;
            }
        }
        floats = false;
        final ActorGround ground = actors.getGround();
        final boolean found = ground.find(transformable.getX() + Scale.toMeters(SCAN_X),
                                          transformable.getY() - Scale.toMeters(SCAN_Y),
                                          SCAN_CELLS);
        final int g = found ? y + BOTTOM - ActorUnits.y(ground.getHeight()) : -1;
        final int move;
        if (g < 0 || g > CLIMB)
        {
            speedY += GRAVITY;
            move = speedY;
        }
        else if (g == 0)
        {
            move = speedY;
        }
        else
        {
            speedY = 0;
            move = -g * ActorUnits.ONE;
        }
        return move;
    }

    /**
     * Get the speed x.
     *
     * @return The speed, 16.16, positive to the right.
     */
    public int getSpeedX()
    {
        return speedX;
    }

    /**
     * Get the speed y.
     *
     * @return The speed, 16.16, positive down.
     */
    public int getSpeedY()
    {
        return speedY;
    }

    /**
     * Get the sink on the lava.
     *
     * @return The sink, 16 for a pixel.
     */
    public int getBob()
    {
        return bob;
    }

    /**
     * Tell if it floats.
     *
     * @return {@code true} on the lava.
     */
    public boolean isFloating()
    {
        return floats;
    }
}
