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
package com.b3dgs.lionheart.actor;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.core.Scale;

/**
 * What the behaviours of the actors share: the whole pixels of the specs (x to the right, y downwards from the bottom
 * of the map, docs/reference/specs/objects-swamp-tower.md, "Conventions of this document"), their speeds in 16.16 fixed
 * point, the hero they look at, the creation of what they make and the aimed speed.
 */
public final class ActorUnits
{
    /** One pixel in 16.16. */
    public static final int ONE = 0x10000;
    /** Distance from {@code heroX} to the middle of the hero, pixels. */
    public static final int HERO_MIDDLE = 16;
    /** The answer of a look at the hero without a hero. */
    public static final int NO_HERO = Integer.MIN_VALUE;
    /** Cells of the ground scans of the launched objects ("scan 2 cells"). */
    public static final int SCAN_CELLS = 2;
    /** Height of the start of a scan over the feet, pixels ({@code y + b - 16}). */
    public static final int SCAN_START = 16;
    /** Error of the sums of the positions, pixels. */
    private static final double EPSILON = 1.0E-6;
    /** Factor of a speed in 1/16 into a speed of the aim ({@code p * 16}). */
    private static final int SIXTEENTH = 16;
    /** The last shift of the aimed speed, to 16.16 ({@code * 256}) (objects-castle-flight.md, "Aimed speed"). */
    private static final int AIM_SHIFT = 8;

    /**
     * Get the whole pixel of a horizontal position.
     * 
     * @param meters The position, meters.
     * @return The whole pixel.
     */
    public static int x(double meters)
    {
        return (int) Math.floor(Scale.toPixels(meters) + EPSILON);
    }

    /**
     * Get the whole pixel of a vertical position, downwards as in the specs.
     * 
     * @param meters The position, meters, y upwards.
     * @return The whole pixel, y downwards.
     */
    public static int y(double meters)
    {
        return (int) Math.floor(-Scale.toPixels(meters) + EPSILON);
    }

    /**
     * Get {@code heroX} of a hero: his middle less 16 pixels.
     * 
     * @param actors The actors of the play.
     * @param hero The hero.
     * @return The whole pixel.
     */
    public static int heroX(Actors actors, long hero)
    {
        return x(actors.getSimulation().getTransformables().get(hero).getX()) - HERO_MIDDLE;
    }

    /**
     * Get the line of the reference point of a hero, {@code heroY} in meters (docs/reference/specs/hero.md, "State"):
     * the bottom of his box, his position being its middle. It is his feet on the ground, his hands when he hangs.
     * 
     * @param actors The actors of the play.
     * @param hero The hero.
     * @return The line, meters, y upwards.
     */
    public static double feet(Actors actors, long hero)
    {
        final Transformable place = actors.getSimulation().getTransformables().get(hero);
        return place.getY() - place.getHeight() / 2.0;
    }

    /**
     * Get {@code heroY} of a hero: the line of his feet, on the ground the first line of the ground.
     * 
     * @param actors The actors of the play.
     * @param hero The hero.
     * @return The whole pixel, y downwards.
     */
    public static int heroY(Actors actors, long hero)
    {
        return y(feet(actors, hero));
    }

    /**
     * Get {@code heroX} of the hero an object looks at.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @return The whole pixel, {@link #NO_HERO} without a hero.
     */
    public static int lookX(Actors actors, long id)
    {
        final long hero = actors.findHero(id);
        return hero == World.NO_OBJECT ? NO_HERO : heroX(actors, hero);
    }

    /**
     * Get {@code heroY} of the hero an object looks at: the line of his feet.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @return The whole pixel, y downwards, {@link #NO_HERO} without a hero.
     */
    public static int lookY(Actors actors, long id)
    {
        final long hero = actors.findHero(id);
        return hero == World.NO_OBJECT ? NO_HERO : heroY(actors, hero);
    }

    /**
     * Get the motion of a step of a speed to the right.
     * 
     * @param speed The speed, 16.16 pixels per step, positive to the right.
     * @return The motion, meters, to the right.
     */
    public static double right(int speed)
    {
        return Scale.toMeters(speed / (double) ONE);
    }

    /**
     * Get the motion of a step of a speed downwards.
     * 
     * @param speed The speed, 16.16 pixels per step, positive downwards.
     * @return The motion, meters, upwards.
     */
    public static double down(int speed)
    {
        return -Scale.toMeters(speed / (double) ONE);
    }

    /**
     * Get the kind of an object of the set named by a value of the type file of an actor.
     * 
     * @param actors The actors of the play.
     * @param actor The actor.
     * @param value The name of the value: an enemy index of the set.
     * @return The kind, {@code null} if the set has none or the value is missing.
     */
    public static ActorKind getKind(Actors actors, Actor actor, String value)
    {
        final int enemy = actor.getKind().getInt(value, -1);
        return enemy < 0 ? null : actors.getSet().getEnemy(enemy);
    }

    /**
     * Ask for the effect named by a value of the type file, if the actor is visible.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param value The name of the value: the number of the effect.
     */
    public static void sound(Actors actors, long id, Actor actor, String value)
    {
        sound(actors, id, actor, value, true);
    }

    /**
     * Ask for the effect named by a value of the type file.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param value The name of the value: the number of the effect.
     * @param visible {@code true} to ask only if the actor is visible, {@code false} to ask always.
     */
    public static void sound(Actors actors, long id, Actor actor, String value, boolean visible)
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
     * Ask for a sound effect of a hero at the place of an actor, visible or not: what he takes, who eats him.
     * 
     * @param actors The actors of the play.
     * @param player The index of the player.
     * @param id The object.
     * @param effect The number of the effect (docs/reference/specs/audio.md).
     */
    public static void soundOfHero(Actors actors, int player, long id, int effect)
    {
        final double y = actors.getTransformable(id).getY();
        actors.getSimulation().getEvents().heroSound(player, effect, actors.getCenterX(id), y);
    }

    /**
     * Ask for a sound effect that the original never asks, at the place of an actor, visible or not: nothing while
     * these effects are off (docs/remake/sound.md, "The three effects").
     * 
     * @param actors The actors of the play.
     * @param player The index of the player for an effect of a hero, negative for another.
     * @param id The object.
     * @param effect The number of the effect (docs/reference/specs/audio.md).
     */
    public static void newSound(Actors actors, int player, long id, int effect)
    {
        final double y = actors.getTransformable(id).getY();
        actors.getSimulation().getEvents().newSound(player, effect, actors.getCenterX(id), y);
    }

    /**
     * Create an object made by another one, seen from its second step ("Creation"), in front of the hero with the flag
     * {@link Placed#FORE_ENEMY}.
     * 
     * @param actors The actors of the play.
     * @param kind The kind of the object.
     * @param x The left, meters.
     * @param top The top, meters, y upwards.
     * @param flags The flags of its record: the window, {@link Placed#FORE_ENEMY}, the low bits of the type.
     * @param params The parameters of its record.
     * @return The object.
     */
    public static long create(Actors actors, ActorKind kind, double x, double top, int flags, int... params)
    {
        final Placed placed = Placed.at(kind.getType(), x, top, flags, params);
        return actors.create(kind, placed, x, top, Actors.CREATED_DELAY, (flags & Placed.FORE_ENEMY) != 0);
    }

    /**
     * Create an object launched by another one, as {@link #create}, at a place in whole pixels.
     * 
     * @param actors The actors of the play.
     * @param kind The kind of the object.
     * @param x The left, whole pixels.
     * @param y The top, whole pixels, y downwards.
     * @param flags The flags of its record.
     * @param params The parameters of its record.
     * @return The object.
     */
    public static long launch(Actors actors, ActorKind kind, int x, int y, int flags, int... params)
    {
        return create(actors, kind, Scale.toMeters(x), -Scale.toMeters(y), flags, params);
    }

    /**
     * Search the ground of an object (docs/reference/specs/objects.md, "EnemyGroundCheck"): down from a point
     * over cells; on the ride, when nothing is found and the search reached {@code realFakeGround}, its line (point 4).
     * 
     * @param actors The actors of the play.
     * @param x The column, m.
     * @param y The line where the search starts, m, y upwards.
     * @param cells The cells searched.
     * @return The line of the ground, m, y upwards, {@link Double#NaN} for none.
     */
    public static double ground(Actors actors, double x, double y, int cells)
    {
        return actors.getGround().findLine(x, y, cells);
    }

    /**
     * Get the whole root of a squared distance (objects.md, "SquareRoot").
     * 
     * @param dx The distance x, pixels.
     * @param dy The distance y, pixels.
     * @return The distance, rounded down.
     */
    public static int distance(int dx, int dy)
    {
        return (int) Math.sqrt((double) dx * dx + (double) dy * dy);
    }

    /**
     * Get the aimed speed (objects-castle-flight.md, "Aimed speed"): {@code ((d * p * 16) /
     * dist) * 256} on each axis, {@code dist} the whole root of the squared distance, divisions towards 0.
     * 
     * @param dx The distance x, pixels, to the right.
     * @param dy The distance y, pixels, down.
     * @param speed The speed p, 1/16 pixel by step.
     * @return The speeds x and y, 16.16, right and down, both 0 for a distance 0 (where the original stops).
     */
    public static int[] aim(int dx, int dy, int speed)
    {
        final int distance = distance(dx, dy);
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
     * Private constructor.
     */
    private ActorUnits()
    {
        throw new UnsupportedOperationException();
    }
}
