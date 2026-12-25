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
 * The flight of the hero on his dragon, world 6 (docs/reference/specs/hero.md, "Flight, world 6", "8. Flight" and "19.
 * Picture", case 1): the dragon is an object he stands on; up and down are the orders of the dragon, not his moves;
 * fire pressed with the stick centred, then up, makes him leave it by a jump.
 */
final class HeroFlight
{
    /** No flight in the stage. */
    static final int NONE = 0;
    /** Flight outside a boss part: on the ground he flies ({@code flying} = true, hero.md, "19. Picture"). */
    static final int STAGE = 1;
    /** Flight of a boss part: the saddle of the dragon decides if he flies (hero.md, "Flight, world 6"). */
    static final int PART = 2;
    /** First picture on the dragon (hero.md, "19. Picture", case 1: 117 + ((blowingInTheWind >> 2) and 3)). */
    static final int PICTURE_FLYING = 117;
    /** Shift of the counter of the pictures on the dragon (hero.md, "19. Picture", case 1: 2). */
    private static final int PICTURE_SHIFT = 2;
    /** Mask of the pictures on the dragon (hero.md, "19. Picture", case 1: 3). */
    private static final int PICTURE_MASK = 3;

    /**
     * Get the picture on the dragon.
     * 
     * @param blowing The counter {@code blowingInTheWind}, after its increase.
     * @return The picture, 117 to 120.
     */
    static int getPicture(int blowing)
    {
        return PICTURE_FLYING + (blowing >> PICTURE_SHIFT & PICTURE_MASK);
    }

    /**
     * Read the orders of the dragon from the stick of a hero who flies (hero.md, "8. Flight"): fire released forbids
     * the jump, fire pressed with the stick centred allows it; allowed, up stays and he will jump; else up and down
     * leave the stick and become the orders of the dragon. The orders are cleared first in every case.
     * 
     * @param hero The hero, his stick read.
     * @param fire {@code true} if fire is held.
     */
    static void readOrders(Hero hero, boolean fire)
    {
        hero.counters.flyingUp = false;
        hero.counters.flyingDown = false;
        if (!hero.counters.flying)
        {
            return;
        }
        final HeroStick stick = hero.stick;
        if (!fire)
        {
            hero.counters.flightJump = false;
        }
        else if (!stick.left && !stick.right && !stick.up && !stick.down)
        {
            hero.counters.flightJump = true;
        }
        if (!hero.counters.flightJump || !stick.up)
        {
            hero.counters.flyingDown = stick.down;
            hero.counters.flyingUp = stick.up;
            stick.down = false;
            stick.up = false;
        }
    }

    /**
     * Private constructor.
     */
    private HeroFlight()
    {
        throw new UnsupportedOperationException();
    }
}
