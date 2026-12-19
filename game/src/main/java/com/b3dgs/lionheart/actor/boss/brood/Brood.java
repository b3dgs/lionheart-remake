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
package com.b3dgs.lionheart.actor.boss.brood;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacedArea;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.core.Scale;

/**
 * What the boss and its brood share: the whole pixels of the specs (x to the right, y downwards from the top of the
 * map, docs/reference/specs/bosses.md), the hero they look at and the creation of their objects.
 */
final class Brood
{
    /** Middle of the hero from {@code heroX}, pixels. */
    static final int HERO_MIDDLE = 16;
    /** Small offset that keeps a whole pixel whole. */
    private static final double EPSILON = 1.0E-6;

    /**
     * Get the whole pixel of a horizontal place.
     * 
     * @param meters The place, meters.
     * @return The pixel.
     */
    static int x(double meters)
    {
        return (int) Math.floor(Scale.toPixels(meters) + EPSILON);
    }

    /**
     * Get the whole pixel of a vertical place, downwards from the top of the map.
     * 
     * @param part The boss part.
     * @param meters The place, meters, y upwards.
     * @return The pixel, y downwards.
     */
    static int y(BossPart part, double meters)
    {
        return (int) Math.floor(part.toPixelsY(meters) + EPSILON);
    }

    /**
     * Get the place of an object in pixels.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @return Its left and top, pixels, y downwards.
     */
    static int[] place(Actors actors, long id)
    {
        final Transformable place = actors.getTransformable(id);
        return new int[]
        {
            x(place.getX()), y(BossPart.get(actors), place.getY())
        };
    }

    /**
     * Get the motion that brings an object to a place in this step.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param x The left wanted, pixels.
     * @param y The top wanted, pixels, y downwards.
     * @return The motion, meters, x then y upwards.
     */
    static double[] motion(Actors actors, long id, double x, double y)
    {
        final Transformable place = actors.getTransformable(id);
        return new double[]
        {
            Scale.toMeters(x) - place.getX(), BossPart.get(actors).toMetersY(y) - place.getY()
        };
    }

    /**
     * Get {@code heroX} of the hero an object looks at: his middle less 16 pixels.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param otherwise The value without hero.
     * @return The pixel.
     */
    static int heroX(Actors actors, long id, int otherwise)
    {
        final long hero = actors.findHero(id);
        if (hero == World.NO_OBJECT)
        {
            return otherwise;
        }
        return x(actors.getSimulation().getTransformables().get(hero).getX()) - HERO_MIDDLE;
    }

    /**
     * Get {@code heroY} of the hero an object looks at: his feet.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param otherwise The value without hero.
     * @return The pixel, y downwards.
     */
    static int heroY(Actors actors, long id, int otherwise)
    {
        final long hero = actors.findHero(id);
        if (hero == World.NO_OBJECT)
        {
            return otherwise;
        }
        final Transformable place = actors.getSimulation().getTransformables().get(hero);
        return y(BossPart.get(actors), place.getY() - place.getHeight() / 2.0);
    }

    /**
     * Create an object of the boss, seen from its second step.
     * 
     * @param actors The actors of the play.
     * @param kind The kind.
     * @param x The left, pixels.
     * @param y The top, pixels, y downwards.
     * @param front {@code true} to draw it among the objects in front.
     * @return The object, {@link World#NO_OBJECT} without kind.
     */
    static long create(Actors actors, ActorKind kind, double x, double y, boolean front)
    {
        if (kind == null || !kind.getFactory().isAvailable())
        {
            return World.NO_OBJECT;
        }
        final double left = Scale.toMeters(x);
        final double top = BossPart.get(actors).toMetersY(y);
        final Placed placed = new Placed(Placed.NO_RECORD,
                                         Placed.NO_TYPE,
                                         kind.getType(),
                                         new PlacedArea(left, top, 0.0, 0.0),
                                         Placed.NO_RECORD,
                                         0,
                                         Placed.LARGE_WINDOW,
                                         new int[0]);
        return actors.create(kind, placed, left, top, Actors.CREATED_DELAY, front);
    }

    /**
     * Private constructor.
     */
    private Brood()
    {
        throw new UnsupportedOperationException();
    }
}
