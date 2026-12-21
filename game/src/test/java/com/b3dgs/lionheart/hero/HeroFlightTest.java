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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Test the orders and the pictures of the flight (hero.md, "8. Flight"): up and down go to the dragon and leave the
 * stick, unless fire alone held up a jump; the pictures 117 to 120 by {@code blowingInTheWind}.
 */
final class HeroFlightTest
{
    /**
     * Make a flying hero.
     * 
     * @return The hero.
     */
    private static Hero flying()
    {
        final Hero hero = new Hero();
        hero.getSteed().setFlying(true);
        return hero;
    }

    /**
     * The orders up and down go to the dragon and are taken from the stick.
     */
    @Test
    void testOrders()
    {
        final Hero hero = flying();
        hero.stick.up = true;
        HeroFlight.readOrders(hero, false);
        assertTrue(hero.getSteed().isFlyingUp());
        assertFalse(hero.getSteed().isFlyingDown());
        assertFalse(hero.stick.up, "taken from the stick");

        hero.stick.down = true;
        HeroFlight.readOrders(hero, false);
        assertTrue(hero.getSteed().isFlyingDown());
        assertFalse(hero.getSteed().isFlyingUp());
        assertFalse(hero.stick.down);
    }

    /**
     * Fire alone starts a flight jump: up then stays on the stick, for the jump, until fire is released.
     */
    @Test
    void testJump()
    {
        final Hero hero = flying();
        HeroFlight.readOrders(hero, true);
        hero.stick.up = true;
        HeroFlight.readOrders(hero, true);
        assertFalse(hero.getSteed().isFlyingUp());
        assertTrue(hero.stick.up, "kept for the jump");
        HeroFlight.readOrders(hero, false);
        assertTrue(hero.getSteed().isFlyingUp());
    }

    /**
     * No order on the ground: the stick is kept.
     */
    @Test
    void testNotFlying()
    {
        final Hero hero = new Hero();
        hero.stick.up = true;
        HeroFlight.readOrders(hero, false);
        assertFalse(hero.getSteed().isFlyingUp());
        assertTrue(hero.stick.up);
    }

    /**
     * The pictures: {@code 117 + ((blowingInTheWind >> 2) & 3)}.
     */
    @Test
    void testPictures()
    {
        assertEquals(117, HeroFlight.getPicture(0));
        assertEquals(117, HeroFlight.getPicture(3));
        assertEquals(118, HeroFlight.getPicture(4));
        assertEquals(120, HeroFlight.getPicture(15));
        assertEquals(117, HeroFlight.getPicture(16));
    }
}
