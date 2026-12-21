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
package com.b3dgs.lionheart.actor.boss.phased;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorAnimation;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacedArea;
import com.b3dgs.lionheart.actor.flyer.LevelHeight;
import com.b3dgs.lionheart.core.Scale;

/**
 * What the objects of the last fight share: the pixels of the specs, x to the right and y downwards from the top of the
 * map (docs/reference/specs/bosses.md, "Boss 7: before the demon": the places are given from the top of the map), the
 * moves to a place, the hero they look at, the aimed speed and the creation of their objects.
 */
final class Units
{
    /** One pixel in 16.16. */
    static final int ONE = 0x10000;
    /** Distance from {@code heroX} to the middle of the hero, pixels. */
    static final int HERO_MIDDLE = 16;
    /** No hero. */
    static final int NO_HERO = Integer.MIN_VALUE;
    /** A speed in 1/16 pixel to the 16.16 of the aimed speed (objects-castle-flight.md, "Aimed speed", 3). */
    private static final int SIXTEENTH = 16;
    /** The last shift of the aimed speed, to 16.16. */
    private static final int AIM_SHIFT = 8;
    /** No enemy named. */
    private static final int NO_ENEMY = -1;
    /** The sway table, pixels added to the drawn y, one value for 4 steps (20061, 20708). */
    private static final int[] SWAY =
    {
        0, 1, 2, 1, 0, -1, -2, -1
    };
    /** Steps of a value of the sway. */
    private static final int SWAY_RATE = 4;
    /** Steps of the sway in all, its counter goes from 0 to this less 1. */
    static final int SWAY_STEPS = SWAY.length * SWAY_RATE;

    /**
     * Get the height of the map.
     *
     * @param actors The actors of the play.
     * @return The height, pixels.
     */
    static double mapHeight(Actors actors)
    {
        return Scale.toPixels(LevelHeight.get(actors).getHeight(actors.getSimulation()));
    }

    /**
     * Get the left of an object.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @return The left, pixels.
     */
    static double x(Actors actors, long id)
    {
        return Scale.toPixels(actors.getTransformable(id).getX());
    }

    /**
     * Get the top of an object.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @return The top, pixels from the top of the map.
     */
    static double y(Actors actors, long id)
    {
        return Scale.toPixelsY(actors.getTransformable(id).getY(), mapHeight(actors));
    }

    /**
     * Convert a place of the specs to the engine.
     *
     * @param actors The actors of the play.
     * @param y The place, pixels from the top of the map.
     * @return The place, meters upwards from the bottom of the map.
     */
    static double toMetersY(Actors actors, double y)
    {
        return Scale.toMetersY(y, mapHeight(actors));
    }

    /**
     * Move an object to a place in this step, and give it the offsets of the frame it shows.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param x The left to reach, pixels.
     * @param y The top to reach, pixels from the top of the map.
     */
    static void moveTo(Actors actors, long id, Actor actor, double x, double y)
    {
        final Transformable transformable = actors.getTransformable(id);
        actor.setMotion(Scale.toMeters(x) - transformable.getX(), toMetersY(actors, y) - transformable.getY());
        final ActorAnimation animation = actor.getAnimation();
        actor.setOffset(animation.getFrameOffsetX(), animation.getFrameOffsetY());
    }

    /**
     * Get {@code heroX} of the hero an object looks at: his middle less 16 pixels.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @return The pixel, {@link #NO_HERO} without a hero.
     */
    static int heroX(Actors actors, long id)
    {
        final long hero = actors.findHero(id);
        if (hero == World.NO_OBJECT)
        {
            return NO_HERO;
        }
        final double middle = actors.getSimulation().getTransformables().get(hero).getX();
        return (int) Math.floor(Scale.toPixels(middle)) - HERO_MIDDLE;
    }

    /**
     * Get {@code heroY} of the hero an object looks at: his feet.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @return The pixel from the top of the map, {@link #NO_HERO} without a hero.
     */
    static int heroY(Actors actors, long id)
    {
        final long hero = actors.findHero(id);
        if (hero == World.NO_OBJECT)
        {
            return NO_HERO;
        }
        final Transformable place = actors.getSimulation().getTransformables().get(hero);
        return (int) Math.floor(Scale.toPixelsY(place.getY() - place.getHeight() / 2.0, mapHeight(actors)));
    }

    /**
     * Get the aimed speed from a place to a target ({@code get_rvector}, objects-castle-flight.md, "Aimed speed"): each
     * axis {@code ((d x p x 16) / dist) x 256}, the division towards 0; none at a distance of 0.
     *
     * @param dx The distance in x, pixels, right positive.
     * @param dy The distance in y, pixels, down positive.
     * @param speed The speed p, 1/16 pixel per step.
     * @return The speeds x and y, 16.16 pixels per step, right and down positive.
     */
    static int[] aim(int dx, int dy, int speed)
    {
        final int distance = (int) Math.sqrt((double) dx * dx + (double) dy * dy);
        if (distance == 0)
        {
            return new int[2];
        }
        return new int[]
        {
            dx * speed * SIXTEENTH / distance << AIM_SHIFT, dy * speed * SIXTEENTH / distance << AIM_SHIFT
        };
    }

    /**
     * Get the sway of a counter (bosses.md, "Constants and tables"): 0, 1, 2, 1, 0, -1, -2, -1, one value for 4 steps,
     * 32 steps in all.
     *
     * @param counter The counter, steps.
     * @return The sway, pixels added to the drawn y.
     */
    static int sway(int counter)
    {
        return SWAY[Math.floorMod(counter, SWAY_STEPS) / SWAY_RATE];
    }

    /**
     * Shift the drawing and the box of an object by its sway: the offset of its picture, the sway added to its y.
     *
     * @param actor Its trait.
     * @param sway The sway, pixels downwards.
     */
    static void shift(Actor actor, int sway)
    {
        final ActorAnimation animation = actor.getAnimation();
        actor.setOffset(animation.getFrameOffsetX(), animation.getFrameOffsetY() - Scale.toMeters(sway));
    }

    /**
     * Get the distance of a vector, its whole part.
     *
     * @param dx The distance in x, pixels.
     * @param dy The distance in y, pixels.
     * @return The distance, pixels.
     */
    static int distance(int dx, int dy)
    {
        return (int) Math.sqrt((double) dx * dx + (double) dy * dy);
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
        final int enemy = actor.getKind().getInt(value, NO_ENEMY);
        return enemy < 0 ? null : actors.getSet().getEnemy(enemy);
    }

    /**
     * Create an object at a place, with an initial delay of -2 (objects.md, "Creation").
     *
     * @param actors The actors of the play.
     * @param kind The kind.
     * @param x The left, pixels.
     * @param y The top, pixels from the top of the map.
     * @param flags The flags of its record.
     * @param params Its parameters, words.
     * @return The object.
     */
    static long launch(Actors actors, ActorKind kind, double x, double y, int flags, int... params)
    {
        final double left = Scale.toMeters(x);
        final double top = toMetersY(actors, y);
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
     * Private constructor.
     */
    private Units()
    {
        throw new UnsupportedOperationException();
    }
}
