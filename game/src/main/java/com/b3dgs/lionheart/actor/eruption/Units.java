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
package com.b3dgs.lionheart.actor.eruption;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacedArea;
import com.b3dgs.lionheart.core.Scale;

/**
 * What the eruptions share: the whole pixels of the specs (x to the right, y downwards, docs/reference/specs/
 * objects-swamp-tower.md, "Conventions of this document"), their speeds in 16.16 fixed point, the hero they look at
 * and the creation of their parts.
 */
final class Units
{
    /** One pixel in 16.16. */
    static final int ONE = 0x10000;
    /** Distance from {@code heroX} to the middle of the hero, pixels. */
    static final int HERO_MIDDLE = 16;
    /** Cells of the ground scans ("scan 2 cells"). */
    static final int SCAN_CELLS = 2;
    /** Height of the start of a scan over the feet, pixels ({@code y + b - 16}). */
    static final int SCAN_START = 16;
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
     * @return The whole pixel, {@link Integer#MIN_VALUE} without a hero.
     */
    static int heroX(Actors actors, long id)
    {
        final long hero = actors.findHero(id);
        if (hero == World.NO_OBJECT)
        {
            return Integer.MIN_VALUE;
        }
        return x(actors.getSimulation().getTransformables().get(hero).getX()) - HERO_MIDDLE;
    }

    /**
     * Get the kind of an object of the set named by a value of the type file of an actor.
     *
     * @param actors The actors of the play.
     * @param actor The actor.
     * @param value The name of the value: an enemy index of the set.
     * @return The kind, {@code null} if the set has none or the value is missing.
     */
    static ActorKind getKind(Actors actors, Actor actor, String value)
    {
        final int enemy = actor.getKind().getInt(value, -1);
        return enemy < 0 ? null : actors.getSet().getEnemy(enemy);
    }

    /**
     * Create an object made by another one, seen from its second step (objects-swamp-tower.md, "Creation").
     *
     * @param actors The actors of the play.
     * @param kind The kind of the object.
     * @param x The left, whole pixels.
     * @param y The top, whole pixels, y downwards.
     * @param flags The flags of its record: the window, the low bits of the type.
     * @param params The parameters of its record.
     * @return The object.
     */
    static long create(Actors actors, ActorKind kind, int x, int y, int flags, int... params)
    {
        final double left = Scale.toMeters(x);
        final double top = -Scale.toMeters(y);
        final Placed placed = new Placed(Placed.NO_RECORD,
                                         Placed.NO_TYPE,
                                         kind.getType(),
                                         new PlacedArea(left, top, 0.0, 0.0),
                                         Placed.NO_RECORD,
                                         0,
                                         flags,
                                         params);
        return actors.create(kind, placed, left, top, Actors.CREATED_DELAY, false);
    }

    /**
     * Ask for the effect named by a value of the type file.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param value The name of the value: the number of the effect.
     * @param visible {@code true} to play it only if the object is visible ("Sound n if visible").
     */
    static void sound(Actors actors, long id, Actor actor, String value, boolean visible)
    {
        final int sound = actor.getKind().getInt(value, -1);
        if (sound >= 0)
        {
            if (visible)
            {
                actors.sound(id, sound);
            }
            else
            {
                actors.soundAlways(id, sound);
            }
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
