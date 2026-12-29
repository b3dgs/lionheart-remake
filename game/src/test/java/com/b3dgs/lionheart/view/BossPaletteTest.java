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
package com.b3dgs.lionheart.view;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.actor.boss.BossBody;
import com.b3dgs.lionheart.theme.ThemePulse;
import com.b3dgs.lionheart.theme.ThemeTint;

/**
 * Test the line palette of the colours of a boss.
 */
final class BossPaletteTest
{
    /** Lines of the frame. */
    private static final int LINES = 3;

    /**
     * Test the slots: the register of each colour of the sheet, 0 for another colour and a transparent pixel.
     */
    @Test
    void testSlots()
    {
        final int[] pixels =
        {
            0xFFCCCCCC, 0xFF669944, 0xFF123456, 0x00CCCCCC, 0xFFCCCCCC
        };

        assertArrayEquals(new byte[]
        {
            1, 2, 0, 0, 1
        }, BossPalette.getSlots(pixels, new int[]
        {
            0xCCC, 0x694
        }));
    }

    /**
     * Test the colours: those of the boss and of the flash on every line, the one of the pulse of its line, and nothing
     * left once closed.
     */
    @Test
    void testColours()
    {
        final RecordingBackend backend = new RecordingBackend();
        final int[] colours = new int[BossBody.COLOURS];
        final int[] objects = new int[LINES * Copper.FOREGROUND_COLORS];
        final ThemePulse pulse = new ThemePulse(11, 1.0, 1, List.of());
        Arrays.setAll(colours, i -> i * 0x111);
        Arrays.setAll(objects, i -> i);
        final BossPalette palette = new BossPalette(backend, LINES);
        palette.update(colours, 0xEEBB99, ThemeTint.NONE, objects, pulse);

        final int[] shown = backend.getLineColors(palette.getHandle());
        for (int line = 0; line < LINES; line++)
        {
            final int first = line * BossPalette.COLORS - 1;
            for (int register = 1; register <= BossPalette.REGISTERS; register++)
            {
                assertEquals(register * 0x111111, shown[first + register], "register " + register);
            }
            assertEquals(line * Copper.FOREGROUND_COLORS + 10, shown[first + BossPalette.PULSE]);
            assertEquals(0xEEBB99, shown[first + BossPalette.FLASH]);
        }
        palette.close();

        assertFalse(backend.isAlive(palette.getHandle()));
    }
}
