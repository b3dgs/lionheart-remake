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
 * Test {@link Rgb12}: the colour of 12 bits on 8 bits by component.
 */
final class Rgb12Test
{
    /**
     * Test the widening of black, white and a mixed colour; the bits above the colour are ignored.
     */
    @Test
    void testToRgb()
    {
        assertEquals(0x000000, Rgb12.toRgb(0x000));
        assertEquals(0xFFFFFF, Rgb12.toRgb(0xFFF));
        assertEquals(0x1188EE, Rgb12.toRgb(0x18E));
        assertEquals(0x1188EE, Rgb12.toRgb(0xF18E));
    }

    /**
     * Test a component both ways: narrowed, it is rounded down.
     */
    @Test
    void testComponent()
    {
        for (int component = 0; component < 16; component++)
        {
            assertEquals(component * 17, Rgb12.widen(component));
            assertEquals(component, Rgb12.narrow(Rgb12.widen(component)));
        }
        assertEquals(1, Rgb12.narrow(0x21));
    }
}
