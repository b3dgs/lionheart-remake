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
package com.b3dgs.lionheart.theme;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.DefinitionException;

/**
 * Test the tints of a theme by group (docs/remake/themes.md, "Tints by group").
 */
final class ThemeGroupsTest
{
    /** The start of the tints of the example. */
    private static final String TINTS = "\"tints\": {";

    /**
     * Read the example with tints by group.
     * 
     * @param groups The member of the groups.
     * @return The parts.
     */
    private static ThemeParts read(String groups)
    {
        return ThemeExample.change(TINTS, TINTS + "\"groups\": " + groups + ", ");
    }

    /**
     * Test the groups read, half of the way by default, a group not named without tint, no group without the member.
     */
    @Test
    void testRead()
    {
        final ThemeGroups groups = read("{\"background\": {\"color\": \"138\", \"amount\": 0.25},"
                                        + " \"enemies\": {\"color\": \"a22\"}}").groups();

        assertEquals(new ThemeTint(0x113388, 0.25, 8), groups.background());
        assertEquals(ThemeTint.NONE, groups.foreground());
        assertEquals(new ThemeTint(0xAA2222, 0.5, 8), groups.enemies());
        assertEquals(ThemeGroups.NONE, ThemeExample.load().groups());
    }

    /**
     * Test a tint: the part of the way to its colour, rounded to the depth of the theme.
     */
    @Test
    void testTint()
    {
        final int[] colors =
        {
            0x000000, 0x000000, 0xFFFFFF
        };
        new ThemeTint(0xFF8000, 0.5, ThemeColor.FULL_DEPTH).apply(colors, 1, 3);

        assertArrayEquals(new int[]
        {
            0x000000, 0x804000, 0xFFC080
        }, colors);
        assertEquals(0x884400, new ThemeTint(0xFF8000, 0.5, ThemeColor.AMIGA_DEPTH).apply(0));
        assertEquals(0x123456, ThemeTint.NONE.apply(0x123456));
        assertEquals(0xFF8000, new ThemeTint(0xFF8000, 1.0, ThemeColor.FULL_DEPTH).apply(0x123456));
    }

    /**
     * Test the sky: it is read in the tint of the background, its mean too, and another tint does not touch it.
     */
    @Test
    void testSky()
    {
        final ThemeSky plain = ThemeExample.load().sky();
        final ThemeSky tinted = read("{\"background\": {\"color\": \"00f\"}}").sky();

        assertEquals(plain, read("{\"enemies\": {\"color\": \"00f\"}}").sky());
        assertEquals(0x110080, tinted.color(120, SkyColor.FIRST));
        assertEquals(0x1A0080, tinted.color(120, SkyColor.SECOND));
        assertEquals(0x130080, tinted.color(120, SkyColor.MEAN));
        assertSame(plain, plain.withTint(ThemeTint.NONE));
    }

    /**
     * Test the refusals: a group unknown, a colour missing, a part out of 0 to 1, a member unknown.
     * 
     * @param groups The groups.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "{\"hero\": {\"color\": \"138\"}}", "{\"enemies\": {\"amount\": 0.5}}",
        "{\"enemies\": {\"color\": \"138\", \"amount\": 1.5}}",
        "{\"enemies\": {\"color\": \"138\", \"amount\": -0.1}}", "{\"enemies\": {\"color\": \"138\", \"part\": 1}}",
        "{\"enemies\": \"138\"}", "[]"
    })
    void testRefusals(String groups)
    {
        final String message = assertThrows(DefinitionException.class, () -> read(groups)).getMessage();
        assertTrue(message.contains(ThemeExample.PATH), message);
    }
}
