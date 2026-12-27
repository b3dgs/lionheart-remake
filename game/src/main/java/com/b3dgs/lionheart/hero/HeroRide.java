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
package com.b3dgs.lionheart.hero;

import com.b3dgs.lionheart.core.Scale;

/**
 * The tables of the ride of a hero on the mount of world 5 (docs/reference/specs/hero.md, "Ride, world 5"): the
 * picture of the mount, which gives his own picture and the offset of his drawing. The ride is a mode of the hero
 * ({@link Hero#isRiding()}) beside his moves: the flight of world 6 is another one.
 */
final class HeroRide
{
    /** Number of pictures of the mount ({@code blowingInTheWind}, hero.md, "Ride, world 5"). */
    static final int PICTURES = 14;
    /** Pixels of the counter of the ride by picture of the mount (copper.md, "Parallax of the ride": fakeX / 8). */
    static final int PIXELS_BY_PICTURE = 8;
    /** First picture of the rider (hero.md, "19. Picture", case 2: 109). */
    static final int PICTURE_RIDER = 109;
    /** Mask of the picture of the rider: {@code (blowingInTheWind >> 1) and 3} (hero.md, "19. Picture", case 2). */
    private static final int RIDER_MASK = 3;
    /**
     * Vertical offset of the mount and of its rider by picture of the mount, pixels, y downwards (hero.md, "Ride, world
     * 5").
     */
    private static final int[] OFFSETS =
    {
        0, -1, -2, -3, -1, 1, 1, 0, -1, -2, -4, -1, 1, 1
    };

    /**
     * Get the vertical offset of the drawing of the mount and of its rider.
     * 
     * @param mount The picture of the mount, 0 to 13.
     * @return The offset, pixels, y downwards.
     */
    static int getOffset(int mount)
    {
        return OFFSETS[Math.floorMod(mount, PICTURES)];
    }

    /**
     * Get the offset of a hero in the air over the mount: the one it had when he left it, so that his jump has the
     * heights of the rules, never the moves of the mount he does not touch; and not under the saddle, where it is now,
     * so that he lands on it without going back up.
     * 
     * @param left The offset of the mount when he left it, pixels, y downwards, 0 if he came from elsewhere.
     * @param mount The picture of the mount, 0 to 13.
     * @param height The height of his feet over the ground of the ride, pixels.
     * @return The offset, pixels, y downwards.
     */
    static int getAir(int left, int mount, int height)
    {
        return Math.min(left, Math.max(0, height) + getOffset(mount));
    }

    /**
     * Give a hero the offset of his drawing at the end of his step. The original adds the offset of the mount while he
     * sits on it, his feet on the line of the ride (hero.md, "Position" and "19. Picture", case 2).
     * 
     * @param hero The hero.
     * @param feet The line of his feet, m, y upwards.
     * @param line The line of the ground of the ride, m, y upwards, {@link Double#NaN} outside a ride.
     */
    static void sit(Hero hero, double feet, double line)
    {
        final HeroCounters counters = hero.counters;
        final int height = (int) Math.round(Scale.toPixels(feet - line));
        final boolean held = hero.hang || !hero.air && hero.hurt.dead == 0;
        if (Double.isNaN(line) || hero.cheatFlight || held && !counters.mounted)
        {
            counters.leftOffset = 0;
            counters.mountOffset = 0;
        }
        else if (counters.mounted && (held || height <= 0))
        {
            counters.leftOffset = getOffset(counters.mount);
            counters.mountOffset = counters.leftOffset;
        }
        else
        {
            counters.mountOffset = getAir(counters.leftOffset, counters.mount, height);
        }
    }

    /**
     * Get the picture of the rider for a picture of the mount: 109, 109, 110, 110, 111, 111, 112, 112, 109...
     * 
     * @param mount The picture of the mount, 0 to 13.
     * @return The picture of the hero.
     */
    static int getRider(int mount)
    {
        return PICTURE_RIDER + (mount >> 1 & RIDER_MASK);
    }

    /**
     * Get the picture of the mount for the counter of the ride.
     * 
     * @param counter The counter of the ride, pixels.
     * @return The picture, 0 to 13.
     */
    static int getMount(int counter)
    {
        return Math.floorMod(counter / PIXELS_BY_PICTURE, PICTURES);
    }

    /**
     * No instance.
     */
    private HeroRide()
    {
        throw new UnsupportedOperationException();
    }
}
