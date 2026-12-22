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
package com.b3dgs.lionheart.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Test the table of the sine.
 */
final class SineTest
{
    /**
     * Test the entries ({@code sinus}, "Root and sine"): 16384 x sin(2 pi i / 512), cut towards 0.
     */
    @Test
    void testEntries()
    {
        assertEquals(0, Sine.get(0));
        assertEquals(11_585, Sine.get(64));
        assertEquals(16_384, Sine.get(128));
        assertEquals(0, Sine.get(256));
        assertEquals(-11_585, Sine.get(320));
        assertEquals(-16_384, Sine.get(384));
    }

    /**
     * Test the index taken modulo a turn, before and after the table.
     */
    @Test
    void testWrap()
    {
        assertEquals(16_384, Sine.get(Sine.TURN + Sine.QUARTER));
        assertEquals(16_382, Sine.get(639), "the cosine of 511");
        assertEquals(-16_384, Sine.get(-Sine.QUARTER));
    }
}
