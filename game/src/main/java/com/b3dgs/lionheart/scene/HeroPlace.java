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
package com.b3dgs.lionheart.scene;

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.ActorGround;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.view.PlayerView;

/**
 * The place of a hero as the original keeps it, from the position of his object.
 */
final class HeroPlace
{
    /** Bits of the fraction of a position of the original, 16.16 (hero.md, "Variables"). */
    private static final int FRACTION = 16;
    /**
     * Column where the ground of a start is searched, right of {@code heroX}, pixels (game-loop.md, "Start and
     * restart", point 10: {@code heroX + 8}).
     */
    static final int START_COLUMN = 8;
    /** Rows searched down for the ground of a start (game-loop.md, "Start and restart", point 10: 21 rows). */
    static final int START_ROWS = 21;
    /** Part of a pixel under which a line is a whole one. */
    private static final double EDGE = 1.0E-6;
    /** Half a pixel, m: the feet of a start in the row of their pixel line, not in the row over it. */
    private static final double HALF_PIXEL = Scale.toMeters(0.5);

    /**
     * Get {@code heroX} of the original, the left of the picture of the hero.
     * 
     * @param place The position of the hero.
     * @return The x, pixels in 16.16.
     */
    static int getX(Transformable place)
    {
        return getX(place.getX());
    }

    /**
     * Get {@code heroX} of the original from the horizontal place of the middle of the hero.
     * 
     * @param x The horizontal place of the middle of the hero, m.
     * @return The x, pixels in 16.16.
     */
    static int getX(double x)
    {
        return (int) Math.round((Scale.toPixels(x) - StageLevel.HERO_MIDDLE) * (1 << FRACTION));
    }

    /**
     * Get the whole column of the middle of the hero the camera follows: {@code heroX} without its fraction, as the
     * original draws him (hero.md, "Position": "The fractions are ignored").
     * 
     * @param x The horizontal place of the middle of the hero, m.
     * @return The column, pixels from the left of the level.
     */
    static int getColumn(double x)
    {
        return (getX(x) >> FRACTION) + StageLevel.HERO_MIDDLE;
    }

    /**
     * Get the whole line of the bottom of the box of the hero the camera follows.
     * 
     * @param y The vertical place of the middle of the box, m, y upwards.
     * @param height The height of the box, m.
     * @return The line, pixels from the bottom of the level, y upwards.
     */
    static int getLine(double y, double height)
    {
        return (int) Math.round(Scale.toPixels(y - height / 2.0));
    }

    /**
     * Get the whole line where the bottom of the box of the hero is drawn. On an object it is the next whole line
     * upwards, as the object is drawn ({@link PlayerView#getLine(Transformable)}), so he keeps his place on one that
     * moves by parts of a pixel (5_e recording of the owner, 209 s: the stone of the catapult).
     * 
     * @param y The vertical place of the middle of the box, m, y upwards.
     * @param height The height of the box, m.
     * @param standing {@code true} if he stands on an object.
     * @return The line, pixels from the bottom of the level, y upwards.
     */
    static int getDrawnLine(double y, double height, boolean standing)
    {
        return standing ? (int) Math.ceil(Scale.toPixels(y - height / 2.0) - EDGE) : getLine(y, height);
    }

    /**
     * Get the feet of a hero at a start or a restart, as the original puts him (game-loop.md, "Start and restart",
     * point 10; hero.md, "Variables": {@code heroY} is the screen + 152, then the ground found
     * for the point {@code heroX + 8, heroY}, limited to {@code fakeGround}): the first ground
     * of the column {@value #START_COLUMN} pixels right of {@code heroX}, from the row of the feet of the entry or the
     * checkpoint down over {@value #START_ROWS} rows, so the hero stands at once instead of falling; it can also be up
     * to the top of the row of the feet. The invented ground of the ride or the flight ({@code fakeGround}) is the
     * lowest place. Without a ground and an invented ground, the feet are kept (the original gives the line 65535: no
     * stage has a start without a ground under it).
     * 
     * @param ground The search of the ground on the tiles of the play.
     * @param x The horizontal place of the middle of the hero, m.
     * @param feet The feet of the entry or the checkpoint, m, y upwards ({@code y + 2} of the record).
     * @param invented The invented ground ({@code fakeGround}), m, y upwards, {@link Double#NaN} for none.
     * @return The feet where the hero starts, m, y upwards.
     */
    static double findFeet(ActorGround ground, double x, double feet, double invented)
    {
        final double column = getFoot(x);
        final boolean found = ground.find(column, feet - HALF_PIXEL, START_ROWS);
        double start = feet;
        if (found)
        {
            start = ground.getHeight();
        }
        if (!Double.isNaN(invented) && (!found || invented > start))
        {
            start = invented;
        }
        return start;
    }

    /**
     * Get the column where the ground under a hero is searched.
     * 
     * @param x The middle of the hero, meters.
     * @return The column, meters.
     */
    static double getFoot(double x)
    {
        return x - Scale.toMeters((double) StageLevel.HERO_MIDDLE - START_COLUMN);
    }

    /**
     * No instance.
     */
    private HeroPlace()
    {
        throw new UnsupportedOperationException();
    }
}
