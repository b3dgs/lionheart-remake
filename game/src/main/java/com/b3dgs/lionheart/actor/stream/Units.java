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
package com.b3dgs.lionheart.actor.stream;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacedArea;
import com.b3dgs.lionheart.actor.ground.WaterLine;
import com.b3dgs.lionheart.core.Scale;

/**
 * What the actors of the stream share: the whole pixels of the specs (x to the right, y downwards, from the bottom of
 * the map, docs/reference/specs/objects-castle-flight.md, "Units"), their speeds in 16.16 fixed point, the hero they
 * look at, the line of the water and the creation of their shots.
 */
final class Units
{
    /** One pixel in 16.16. */
    static final int ONE = 0x10000;
    /** Distance from {@code heroX} to the middle of the hero, pixels. */
    static final int HERO_MIDDLE = 16;
    /** No hero. */
    static final int NO_HERO = Integer.MIN_VALUE;
    /**
     * Line of the water of a stage without water, far under any object ({@code realWaterLine} = 32767,
     * camera-display.md, "Level, each step").
     */
    static final int NO_WATER = 32_767;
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
     * Get the line of the wave of the water ({@code realWaterLine}), in the pixels of the actors.
     *
     * @param actors The actors of the play.
     * @return The whole pixel, y downwards, {@link #NO_WATER} without water.
     */
    static int water(Actors actors)
    {
        final double line = WaterLine.get(actors).getLine();
        return Double.isNaN(line) ? NO_WATER : y(line);
    }

    /**
     * Get the kind named by a value of the type file.
     *
     * @param actors The actors of the play.
     * @param actor The trait of the creator.
     * @param value The name of the value: the enemy index.
     * @return The kind, {@code null} if the value or the enemy is missing.
     */
    static ActorKind getKind(Actors actors, Actor actor, String value)
    {
        final int enemy = actor.getKind().getInt(value, -1);
        return enemy < 0 ? null : actors.getSet().getEnemy(enemy);
    }

    /**
     * Create a shot or another object at a place, with an initial delay of -2 (objects-castle-flight.md, "Shots and
     * other objects created").
     *
     * @param actors The actors of the play.
     * @param kind The kind.
     * @param x The left, pixels.
     * @param y The top, pixels, y downwards.
     * @param flags The flags of its record.
     * @param params Its parameters, words.
     * @return The object.
     */
    static long launch(Actors actors, ActorKind kind, int x, int y, int flags, int... params)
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
        return actors.create(kind, placed, left, top, Actors.CREATED_DELAY, (flags & Placed.FORE_ENEMY) != 0);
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
