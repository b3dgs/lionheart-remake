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
import com.b3dgs.lionheart.actor.ActorGround;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.core.Scale;

/**
 * What the walkers share: their speeds in 16.16 fixed point pixels per step, as the original, and the search of the
 * ground under their middle (docs/reference/specs/objects.md, "Objects on the ground").
 */
final class Walk
{
    /** Speed factor: a parameter of 100 gives 65,600 / 65,536 pixels per step (objects-common.md, "Constants"). */
    static final int SPEED_FACTOR = 656;
    /** Gravity per step, 0.125 pixel ({@code $2000}, objects-common.md, "Constants"). */
    static final int GRAVITY = 0x2000;
    /** Fastest fall, 6 pixels per step ({@code $60000}). */
    static final int FALL_MAX = 0x60000;
    /** Effect of a landing. */
    static final int SOUND_LAND = 2;
    /** Start of the usual search of the ground above the feet, 16 pixels. */
    static final double GROUND_START = Scale.toMeters(16.0);
    /** Cells of the usual search of the ground. */
    static final int GROUND_CELLS = 3;
    /** One pixel in 16.16. */
    private static final double ONE = 0x10000;
    /** Error of the sums of the positions, pixels. */
    private static final double EPSILON = 1.0E-6;

    /**
     * Convert a speed of 16.16 pixels per step to meters per step.
     * 
     * @param speed The speed, 16.16 pixels per step.
     * @return The speed, meters per step.
     */
    static double toMeters(int speed)
    {
        return Scale.toMeters(speed / ONE);
    }

    /**
     * Get the height of the feet of an actor.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @return The feet, meters, y upwards: the position less the base line.
     */
    static double getFeet(Actors actors, long id, Actor actor)
    {
        return actors.getTransformable(id).getY() - actor.getKind().getFile().baseLine();
    }

    /**
     * Search the ground under the middle of an actor, from 16 pixels above its feet, 3 cells deep.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @return {@code true} if found, in {@link Actors#getGround()}.
     */
    static boolean findGround(Actors actors, long id, Actor actor)
    {
        return actors.getGround().find(actors.getCenterX(id), getFeet(actors, id, actor) + GROUND_START, GROUND_CELLS);
    }

    /**
     * Put an actor on the ground found: its feet on it.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    static void putOnGround(Actors actors, long id, Actor actor)
    {
        final Transformable transformable = actors.getTransformable(id);
        final ActorGround ground = actors.getGround();
        transformable.setPosition(transformable.getX(), ground.getHeight() + actor.getKind().getFile().baseLine());
    }

    /**
     * Get the whole part of a position in pixels.
     * 
     * @param meters The position, meters.
     * @return The whole pixels.
     */
    static int toWholePixels(double meters)
    {
        return (int) Math.floor(Scale.toPixels(meters) + EPSILON);
    }

    /**
     * Private constructor.
     */
    private Walk()
    {
        throw new UnsupportedOperationException();
    }
}
