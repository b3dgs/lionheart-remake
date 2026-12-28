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
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.LevelHeight;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.core.Scale;

/**
 * What the big enemies count from the top of the map, as their specs do (docs/reference/specs/bosses.md, "Constants and
 * tables"): the places in pixels, without the rounding of {@link com.b3dgs.lionheart.actor.ActorUnits}, the feet of the
 * hero, the creation at such a place and the sway.
 */
final class MapUnits
{
    /** The sway table, pixels added to the drawn y, one value for 4 steps (bosses.md, "Constants and tables"). */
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
     * Put an object at a place at once, with no way drawn between both: its picture changes in the same step.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param x The left, pixels.
     * @param y The top, pixels from the top of the map.
     */
    static void put(Actors actors, long id, double x, double y)
    {
        actors.getTransformable(id).place(Scale.toMeters(x), toMetersY(actors, y));
    }

    /**
     * Get {@code heroX} of the hero an object looks at: his middle less 16 pixels.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @return The pixel, {@link com.b3dgs.lionheart.actor.ActorUnits#NO_HERO} without a hero.
     */
    static int lookX(Actors actors, long id)
    {
        final long hero = actors.findHero(id);
        if (hero == World.NO_OBJECT)
        {
            return ActorUnits.NO_HERO;
        }
        final double middle = actors.getSimulation().getTransformables().get(hero).getX();
        return (int) Math.floor(Scale.toPixels(middle)) - ActorUnits.HERO_MIDDLE;
    }

    /**
     * Get {@code heroY} of the hero an object looks at: his feet.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @return The pixel from the top of the map, {@link com.b3dgs.lionheart.actor.ActorUnits#NO_HERO} without a hero.
     */
    static int lookY(Actors actors, long id)
    {
        final long hero = actors.findHero(id);
        if (hero == World.NO_OBJECT)
        {
            return ActorUnits.NO_HERO;
        }
        return (int) Math.floor(Scale.toPixelsY(ActorUnits.feet(actors, hero), mapHeight(actors)));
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
        final Placed placed = Placed.at(kind.getType(), left, top, flags, params);
        return actors.create(kind, placed, left, top, Actors.CREATED_DELAY, false);
    }

    /**
     * Private constructor.
     */
    private MapUnits()
    {
        throw new UnsupportedOperationException();
    }
}
