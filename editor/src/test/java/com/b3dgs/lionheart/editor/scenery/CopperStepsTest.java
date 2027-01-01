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
package com.b3dgs.lionheart.editor.scenery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.editor.swing.color.ColorDigits;
import com.b3dgs.lionengine.editor.swing.color.ColorKey;
import com.b3dgs.lionheart.theme.ThemeColor;

/**
 * Test {@link CopperSteps} and {@link ColorKey}.
 */
final class CopperStepsTest
{
    /** A red. */
    private static final int RED = 0xCC0000;
    /** A blue. */
    private static final int BLUE = 0x0000CC;

    /**
     * Test that the keys of a sky are written and read the same.
     */
    @Test
    void testSky()
    {
        final Map<String, Object> sky = new LinkedHashMap<>();
        final List<ColorKey> keys = List.of(new ColorKey(0, RED), new ColorKey(7, 0x123456), new ColorKey(90, BLUE));

        CopperSteps.writeSky(sky, keys);

        assertEquals(keys, CopperSteps.readSky(sky));
    }

    /**
     * Test that the list of a register changes on the lines of its turn only, and that its keys are found again.
     */
    @Test
    void testRegister()
    {
        final List<ColorKey> keys = List.of(new ColorKey(3, RED), new ColorKey(200, BLUE));

        final List<Object> list = CopperSteps.writeRegister(keys, 1, 4);

        for (final Object change : list)
        {
            assertEquals(1, ((Number) ((Map<?, ?>) change).get(CopperSteps.LINE)).intValue() % 4);
        }
        final List<ColorKey> read = CopperSteps.readRegister(list);
        for (int line = 10; line < 200; line++)
        {
            final int at = line;
            final int distance = ColorKey.distance(ColorKey.colorAt(keys, line), ColorKey.colorAt(read, line));
            assertTrue(distance <= 40, () -> "Line " + at + ": " + distance);
        }
    }

    /**
     * Test the names of the colours: three digits for those of the Amiga, six for the others.
     */
    @Test
    void testFormat()
    {
        assertEquals("c00", ColorDigits.format(RED));
        assertEquals("123456", ColorDigits.format(0x123456));
        assertEquals(0x123456, ThemeColor.parse(ColorDigits.format(0x123456)));
    }
}
