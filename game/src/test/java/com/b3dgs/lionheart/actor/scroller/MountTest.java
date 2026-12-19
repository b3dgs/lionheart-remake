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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

/**
 * Test the rules of the dragon of the flight and its fire balls (objects-castle-flight.md, "82 Flugdrache" and "86
 * Feuerball"): the orders, down first, 2 pixels a step, the fire balls of strength 35 and speed 6, the limit near the
 * metal dragon.
 */
final class MountTest
{
    /**
     * The order of the joystick: down wins over up.
     */
    @Test
    void testOrder()
    {
        assertEquals(0, Mount.getOrder(false, false));
        assertNotEquals(0, Mount.getOrder(true, false));
        assertNotEquals(Mount.getOrder(true, false), Mount.getOrder(false, true));
        assertEquals(Mount.getOrder(false, true), Mount.getOrder(true, true), "down wins");
    }

    /**
     * The move: 2 pixels a step, down positive.
     */
    @Test
    void testMove()
    {
        assertEquals(0, Mount.getMove(false, false));
        assertEquals(-2, Mount.getMove(true, false));
        assertEquals(2, Mount.getMove(false, true));
        assertEquals(2, Mount.getMove(true, true));
    }

    /**
     * The constants of the specs: start 72 lines above the hero, 42 columns left, shots after 10 then 20 steps, lines
     * 83 to 324, limit from the column 400 and the line 170 to the line 300.
     */
    @Test
    void testConstants()
    {
        assertEquals(72, Mount.START_Y);
        assertEquals(42, Mount.SHIFT_X);
        assertEquals(10, Mount.SHOTS_FIRST);
        assertEquals(20, Mount.SHOTS_NEXT);
        assertEquals(83, Mount.HIGHEST);
        assertEquals(324, Mount.LOWEST);
        assertEquals(400, Mount.LIMIT_X);
        assertEquals(170, Mount.LIMIT_Y);
        assertEquals(300, Mount.LIMIT_MAX);
        assertEquals(35, MountFireBall.STRENGTH);
        assertEquals(6, MountFireBall.SPEED);
        assertEquals(280, MountFireBall.RIGHT);
    }
}
