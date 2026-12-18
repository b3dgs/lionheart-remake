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
package com.b3dgs.lionheart.actor.shooter;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacedArea;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;

/**
 * What the shooters share: the whole pixels of the specs (x to the right, y downwards, docs/reference/specs/
 * objects-swamp-tower.md, "Conventions of this document"), their stored speeds in 16.16 fixed point (subtracted from
 * the position: positive to the left and up), the hero they look at and the creation of their shots.
 */
final class Units
{
    /** Speed factor: a parameter of 100 gives 65,600 / 65,536 pixels per step ("Hundredths"). */
    static final int HUNDREDTHS = 656;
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
     * Get the motion of a step of a stored horizontal speed.
     * 
     * @param stored The stored speed, 16.16 pixels per step, positive to the left.
     * @return The motion, meters, to the right.
     */
    static double motionX(int stored)
    {
        return -Scale.toMeters(stored / (double) ONE);
    }

    /**
     * Get the motion of a step of a stored vertical speed.
     * 
     * @param stored The stored speed, 16.16 pixels per step, positive upwards.
     * @return The motion, meters, upwards.
     */
    static double motionY(int stored)
    {
        return Scale.toMeters(stored / (double) ONE);
    }

    /**
     * Find the hero an object looks at: the nearest living hero (docs/game.md, "Open points", "Hero of the
     * actors").
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @return The hero, {@link World#NO_OBJECT} for none.
     */
    static long findHero(Actors actors, long id)
    {
        final Simulation simulation = actors.getSimulation();
        final Transformable self = actors.getTransformable(id);
        long found = World.NO_OBJECT;
        double best = Double.POSITIVE_INFINITY;
        for (int player = 0; player < simulation.getPlayerCount(); player++)
        {
            final long hero = simulation.getHero(player);
            if (hero != World.NO_OBJECT && simulation.getWorld().isAlive(hero))
            {
                final Transformable place = simulation.getTransformables().get(hero);
                final double distance = Math.abs(place.getX() - self.getX()) + Math.abs(place.getY() - self.getY());
                if (distance < best)
                {
                    best = distance;
                    found = hero;
                }
            }
        }
        return found;
    }

    /**
     * Get {@code heroX} of a hero: his middle less 16 pixels.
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
     * Get {@code heroY} of a hero: the line of his feet.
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
     * Make the record of a shot (type 19) at a place, in front of the objects behind ({@code FORE_ENEMY}).
     * 
     * @param kind The kind of the shot.
     * @param x The left, meters.
     * @param top The top, meters, y upwards.
     * @param flags The flags of its record: the bits of {@link Shot} and the window.
     * @param params The parameters of its record ({@link Shot#params(int, int, int, int)}).
     * @return The record.
     */
    static Placed getShotRecord(ActorKind kind, double x, double top, int flags, int... params)
    {
        return new Placed(Placed.NO_RECORD,
                          Placed.NO_TYPE,
                          kind.getType(),
                          new PlacedArea(x, top, 0.0, 0.0),
                          Placed.NO_RECORD,
                          0,
                          Placed.FORE_ENEMY | flags,
                          params);
    }

    /**
     * Create a shot (type 19) from its record, seen from its second step ("Creation").
     * 
     * @param actors The actors of the play.
     * @param kind The kind of the shot.
     * @param placed Its record ({@link #getShotRecord(ActorKind, double, double, int, int...)}).
     * @return The shot.
     */
    static long createShot(Actors actors, ActorKind kind, Placed placed)
    {
        return actors.create(kind, placed, placed.getX(), placed.getTop(), Actors.CREATED_DELAY, true);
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
     * Private constructor.
     */
    private Units()
    {
        throw new UnsupportedOperationException();
    }
}
