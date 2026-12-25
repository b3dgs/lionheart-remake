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
