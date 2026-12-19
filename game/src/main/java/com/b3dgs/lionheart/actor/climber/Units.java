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
package com.b3dgs.lionheart.actor.climber;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacedArea;
import com.b3dgs.lionheart.core.Scale;

/**
 * What the climbers share: the whole pixels of the specs (x to the right, y downwards,
 * docs/reference/specs/objects-swamp-tower.md, "Conventions of this document"), the hero they look at and the creation
 * of their parts.
 */
final class Units
{
    /** One pixel in 16.16. */
    static final int ONE = 0x10000;
    /** Distance from {@code heroX} to the middle of the hero, pixels. */
    static final int HERO_MIDDLE = 16;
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
     * Get a distance in meters from pixels of 16.16 fixed point.
     * 
     * @param fixed The distance, 16.16 pixels.
     * @return The distance, meters.
     */
    static double meters(int fixed)
    {
        return Scale.toMeters(fixed / (double) ONE);
    }

    /**
     * Get {@code heroX} of the hero an actor looks at: his middle less 16 pixels.
     * 
     * @param actors The actors of the play.
     * @param hero The hero.
     * @return The whole pixel.
     */
    static int heroX(Actors actors, long hero)
    {
        return x(actors.getSimulation().getTransformables().get(hero).getX()) - HERO_MIDDLE;
    }

    /**
     * Get {@code heroY} of the hero an actor looks at: the line of his feet.
     * 
     * @param actors The actors of the play.
     * @param hero The hero.
     * @return The whole pixel, y downwards.
     */
    static int heroY(Actors actors, long hero)
    {
        return y(actors.getSimulation().getTransformables().get(hero).getY());
    }

    /**
     * Create an object of the set at a place, seen from its second step ("Creation").
     * 
     * @param actors The actors of the play.
     * @param kind The kind.
     * @param x The left, meters.
     * @param top The top, meters, y upwards.
     * @param flags The flags of its record: the window.
     * @param params The parameters of its record.
     * @return The object.
     */
    static long create(Actors actors, ActorKind kind, double x, double top, int flags, int... params)
    {
        final Placed placed = new Placed(Placed.NO_RECORD,
                                         Placed.NO_TYPE,
                                         kind.getType(),
                                         new PlacedArea(x, top, 0.0, 0.0),
                                         Placed.NO_RECORD,
                                         0,
                                         flags,
                                         params);
        return actors.create(kind, placed, x, top, Actors.CREATED_DELAY, (flags & Placed.FORE_ENEMY) != 0);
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
     * Get the hero an actor looks at.
     * 
     * @param actors The actors of the play.
     * @param id The actor.
     * @return The hero, {@link World#NO_OBJECT} for none.
     */
    static long hero(Actors actors, long id)
    {
        return actors.findHero(id);
    }

    /**
     * Get the position of an actor.
     * 
     * @param actors The actors of the play.
     * @param id The actor.
     * @return The position.
     */
    static Transformable place(Actors actors, long id)
    {
        return actors.getTransformable(id);
    }

    /**
     * Private constructor.
     */
    private Units()
    {
        throw new UnsupportedOperationException();
    }
}
