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
package com.b3dgs.lionheart.actor.scroller;

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacedArea;
import com.b3dgs.lionheart.actor.shooter.ShotField;
import com.b3dgs.lionheart.core.Scale;

/**
 * What the actors of the package share: the whole pixels of the specs (x to the right, y downwards,
 * docs/reference/specs/objects-castle-flight.md, "Units"), their speeds in 16.16 fixed point, the hero they look at,
 * the creation of what they launch and the ground of the ride.
 */
final class Units
{
    /** One pixel in 16.16. */
    static final int ONE = 0x10000;
    /** Distance from {@code heroX} to the middle of the hero, pixels. */
    static final int HERO_MIDDLE = 16;
    /** Cells of the ground scans of the launched objects ("scan 2 cells"). */
    static final int SCAN_CELLS = 2;
    /** Height of the start of a scan over the feet, pixels ({@code y + b - 16}). */
    static final int SCAN_START = 16;
    /** Error of the sums of the positions, pixels. */
    private static final double EPSILON = 1.0E-6;
    /** Factor of a speed in 1/16 into a speed of the aim ({@code p * 16}). */
    private static final int SIXTEENTH = 16;
    /** Factor of the aim into 16.16 ({@code * 256}). */
    private static final int AIM_SCALE = 256;
    /** Scale of the sine: one is 16384. */
    static final int SINUS_ONE = 16_384;
    /** Units of a turn of the table of the sine. */
    static final int TURN = 512;
    /** Units of a quarter of a turn: the cosine of {@code a} is the sine of {@code a + 128}. */
    static final int QUARTER = 128;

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
     * Create an object launched by another one, seen from its second step ("Creation").
     *
     * @param actors The actors of the play.
     * @param kind The kind of the object.
     * @param x The left, whole pixels.
     * @param y The top, whole pixels, y downwards.
     * @param flags The flags of its record: the window, {@link Placed#FORE_ENEMY}, the low bits of the type.
     * @param params The parameters of its record.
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
     * Search the ground of an object ({@code EnemyGroundCheck}, docs/reference/specs/objects.md): down from a point
     * over cells; on the ride, when nothing is found and the search reached {@code realFakeGround}, its line (point 4).
     *
     * @param actors The actors of the play.
     * @param x The column, m.
     * @param y The line where the search starts, m, y upwards.
     * @param cells The cells searched.
     * @return The line of the ground, m, y upwards, {@link Double#NaN} for none.
     */
    static double ground(Actors actors, double x, double y, int cells)
    {
        return actors.getGround().findLine(x, y, cells);
    }

    /**
     * Get the aimed speed of {@code get_rvector} (objects-castle-flight.md, "Aimed speed"): {@code ((d * p * 16) /
     * dist) * 256} on each axis, {@code dist} the whole root of the squared distance, divisions towards 0.
     *
     * @param dx The distance x, pixels, to the right.
     * @param dy The distance y, pixels, down.
     * @param speed The speed, 1/16 pixel by step.
     * @return The speeds x and y, 16.16, right and down, both 0 for a distance 0 (where the original stops).
     */
    static int[] aim(int dx, int dy, int speed)
    {
        final int dist = distance(dx, dy);
        if (dist == 0)
        {
            return new int[]
            {
                0, 0
            };
        }
        return new int[]
        {
            dx * speed * SIXTEENTH / dist * AIM_SCALE, dy * speed * SIXTEENTH / dist * AIM_SCALE
        };
    }

    /**
     * Get the whole root of a squared distance ({@code SquareRoot}, 24365-24379).
     *
     * @param dx The distance x, pixels.
     * @param dy The distance y, pixels.
     * @return The distance, rounded down.
     */
    static int distance(int dx, int dy)
    {
        return (int) Math.sqrt((double) dx * dx + (double) dy * dy);
    }

    /**
     * Get an entry of the table of the sine ({@code sinus}): 16384 x sin(2 pi i / 512), cut towards 0.
     *
     * @param index The entry, any value: taken modulo 512.
     * @return The sine, 16384 for one.
     */
    static int sinus(int index)
    {
        return (int) (SINUS_ONE * Math.sin(2.0 * Math.PI * Math.floorMod(index, TURN) / TURN));
    }

    /**
     * Get the speed of the objects relative to the screen: the forced scrolling added (objects-castle-flight.md, "83
     * ReitFlugi1": "All speeds below are relative to the screen").
     *
     * @param actors The actors of the play.
     * @param speed The speed relative to the screen, 16.16, to the right.
     * @return The motion in the map, m.
     */
    static double screen(Actors actors, int speed)
    {
        return right(speed + ShotField.get(actors).getForceX());
    }

    /**
     * Tell whether an object is out of the left of the screen by a margin ({@code x + margin < screenX}).
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param margin The margin, pixels.
     * @return {@code true} if out.
     */
    static boolean isLeftOfScreen(Actors actors, long id, int margin)
    {
        return x(actors.getTransformable(id).getX()) + margin < x(actors.getGround().getScreenX());
    }

    /**
     * Tell whether this step is the first of a frame of world 6, where a frame has two steps, the first with
     * {@code forceX}, the second without and with {@code dontFlash} (objects-castle-flight.md, "Units").
     *
     * @param actors The actors of the play.
     * @return {@code true} for the first step of a frame: an odd pass over the actors.
     */
    static boolean isFirstStep(Actors actors)
    {
        return (actors.getSteps() & 1L) == 1L;
    }

    /**
     * Get the whole pixel of the left of the screen ({@code screenX}).
     *
     * @param actors The actors of the play.
     * @return The x, pixels.
     */
    static int screenX(Actors actors)
    {
        return x(actors.getGround().getScreenX());
    }

    /**
     * Set the place of an object at once, without a move drawn in between.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param x The left, whole pixels.
     * @param y The top, whole pixels, y downwards.
     */
    static void jump(Actors actors, long id, int x, int y)
    {
        final double left = Scale.toMeters(x);
        final double top = -Scale.toMeters(y);
        final Transformable transformable = actors.getTransformable(id);
        transformable.setPosition(left, top);
        transformable.setPreviousPosition(left, top);
    }

    /**
     * Private constructor.
     */
    private Units()
    {
        throw new UnsupportedOperationException();
    }
}
