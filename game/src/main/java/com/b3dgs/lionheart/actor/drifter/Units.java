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

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.core.Scale;

/**
 * What the drifters share: the whole pixels of the specs (x to the right, y downwards, docs/reference/specs/
 * objects-swamp-tower.md, "Conventions of this document"), their speeds in fixed point and the hero they look at.
 */
final class Units
{
    /** One pixel in 16.16. */
    static final int ONE = 0x10000;
    /** Shift from 16.16 to the whole pixels. */
    static final int SHIFT = 16;
    /** Distance from {@code heroX} to the middle of the hero, pixels. */
    static final int HERO_MIDDLE = 16;
    /** No hero. */
    static final int NO_HERO = Integer.MIN_VALUE;
    /** Error of the sums of the positions, pixels. */
    private static final double EPSILON = 1.0E-6;

    /**
     * Get the whole pixel of a horizontal position.
     *
     * @param meters The position, meters.
     * @return The whole pixel.
     */
    static int x(double meters)
    {
        return (int) Math.floor(Scale.toPixels(meters) + EPSILON);
    }

    /**
     * Get the whole pixel of a vertical position, downwards as in the specs.
     *
     * @param meters The position, meters, y upwards.
     * @return The whole pixel, y downwards.
     */
    static int y(double meters)
    {
        return (int) Math.floor(-Scale.toPixels(meters) + EPSILON);
    }

    /**
     * Get the motion of a step of a speed to the right.
     *
     * @param speed The speed, 16.16 pixels per step, positive to the right.
     * @return The motion, meters, to the right.
     */
    static double right(int speed)
    {
        return Scale.toMeters(speed / (double) ONE);
    }

    /**
     * Get the motion of a step of a speed downwards.
     *
     * @param speed The speed, 16.16 pixels per step, positive downwards.
     * @return The motion, meters, upwards.
     */
    static double down(int speed)
    {
        return -Scale.toMeters(speed / (double) ONE);
    }

    /**
     * Get {@code heroX} of the hero an actor looks at: his middle less 16 pixels.
     *
     * @param actors The actors of the play.
     * @param id The actor.
     * @return The whole pixel, {@link #NO_HERO} without a hero.
     */
    static int heroX(Actors actors, long id)
    {
        final long hero = actors.findHero(id);
        if (hero == World.NO_OBJECT)
        {
            return NO_HERO;
        }
        return x(actors.getSimulation().getTransformables().get(hero).getX()) - HERO_MIDDLE;
    }

    /**
     * Get {@code heroY} of the hero an actor looks at: the line of his position.
     *
     * @param actors The actors of the play.
     * @param id The actor.
     * @return The whole pixel, y downwards, {@link #NO_HERO} without a hero.
     */
    static int heroY(Actors actors, long id)
    {
        final long hero = actors.findHero(id);
        if (hero == World.NO_OBJECT)
        {
            return NO_HERO;
        }
        return y(actors.getSimulation().getTransformables().get(hero).getY());
    }

    /**
     * Ask for the effect named by a value of the type file, if the actor is visible.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param value The name of the value: the number of the effect.
     */
    static void sound(Actors actors, long id, Actor actor, String value)
    {
        final int sound = actor.getKind().getInt(value, -1);
        if (sound >= 0)
        {
            actors.sound(id, sound);
        }
    }

    /**
     * Private constructor.
     */
    private Units()
    {
        throw new UnsupportedOperationException();
    }
}
