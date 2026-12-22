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
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.shooter.ShotField;
import com.b3dgs.lionheart.core.Scale;

/**
 * What the actors of the forced scrolling share beside {@link com.b3dgs.lionheart.actor.ActorUnits}: the screen of the
 * ride (docs/reference/specs/objects-castle-flight.md, "Units") and its table of the sine.
 */
final class ScreenUnits
{
    /** Scale of the sine: one is 16384. */
    static final int SINUS_ONE = 16_384;
    /** Units of a turn of the table of the sine. */
    static final int TURN = 512;
    /** Units of a quarter of a turn: the cosine of {@code a} is the sine of {@code a + 128}. */
    static final int QUARTER = 128;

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
        return ActorUnits.right(speed + ShotField.get(actors).getForceX());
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
        final int left = ActorUnits.x(actors.getTransformable(id).getX());
        return left + margin < ActorUnits.x(actors.getGround().getScreenX());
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
        return ActorUnits.x(actors.getGround().getScreenX());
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
    private ScreenUnits()
    {
        throw new UnsupportedOperationException();
    }
}
