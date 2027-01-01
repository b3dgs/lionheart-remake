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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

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
     * Test that an even change of a colour drawn line by line is read as its two ends.
     */
    @Test
    void testFit()
    {
        final List<ColorKey> ends = List.of(new ColorKey(0, RED), new ColorKey(100, BLUE));
        final List<ColorKey> steps = new ArrayList<>();
        for (int line = 0; line <= 100; line++)
        {
            steps.add(new ColorKey(line, ColorKey.colorAt(ends, line)));
        }

        assertEquals(ends, ColorKey.fit(steps, 4));
    }

    /**
     * Test the colour of a line: before, between and after the keys.
     */
    @Test
    void testColorAt()
    {
        final List<ColorKey> keys = List.of(new ColorKey(10, 0), new ColorKey(20, 0x646464), new ColorKey(40, RED));

        assertEquals(0, ColorKey.colorAt(keys, 0));
        assertEquals(0x323232, ColorKey.colorAt(keys, 15));
        assertEquals(0x646464, ColorKey.colorAt(keys, 20));
        assertEquals(RED, ColorKey.colorAt(keys, 90));
        assertEquals(0xCC, ColorKey.distance(RED, BLUE));
    }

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
        assertEquals("c00", CopperSteps.format(RED));
        assertEquals("123456", CopperSteps.format(0x123456));
        assertEquals(0x123456, ThemeColor.parse(CopperSteps.format(0x123456)));
    }
}
