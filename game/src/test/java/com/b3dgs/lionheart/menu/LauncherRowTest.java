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
package com.b3dgs.lionheart.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Test {@link LauncherRow} and {@link LauncherPanel}.
 */
final class LauncherRowTest
{
    /**
     * Test a label: no value, no bar, no hint, never chosen, nothing done.
     */
    @Test
    void testLabel()
    {
        final LauncherRow row = new LauncherRow(() -> "Text");

        assertEquals("Text", row.getLabel());
        assertNull(row.getValue());
        assertNull(row.getHint());
        assertEquals(LauncherRow.NO_BAR, row.getBar());
        assertFalse(row.hasValue());
        assertFalse(row.hasChange());
        assertFalse(row.isChoice());
        assertTrue(row.isShown());
        assertTrue(row.isEnabled());
        assertFalse(row.change(1));
        assertFalse(row.activate());
    }

    /**
     * Test a value changed by left and right: the confirmation gives the next value.
     */
    @Test
    void testChange()
    {
        final List<Integer> changes = new ArrayList<>();
        final LauncherRow row = new LauncherRow(() -> "Text").value(() -> "Value")
                                                           .hint(() -> "Hint")
                                                           .onChange(changes::add);

        assertEquals("Value", row.getValue());
        assertEquals("Hint", row.getHint());
        assertTrue(row.hasValue());
        assertTrue(row.hasChange());
        assertTrue(row.isChoice());
        assertFalse(row.isRepeating());
        assertTrue(row.change(-1));
        assertTrue(row.activate());
        assertEquals(List.of(Integer.valueOf(-1), Integer.valueOf(1)), changes);
        assertTrue(new LauncherRow(() -> "Text").onRepeatedChange(changes::add).isRepeating());
    }

    /**
     * Test an action: the confirmation runs it, and a row with an action and a change runs the action.
     */
    @Test
    void testActivate()
    {
        final List<String> done = new ArrayList<>();
        final LauncherRow row = new LauncherRow(() -> "Text").onActivate(() -> done.add("act"))
                                                           .onChange(direction -> done.add("change"));

        assertTrue(row.activate());
        assertEquals(List.of("act"), done);
    }

    /**
     * Test a bar: its level and its number of levels, drawn as the value.
     */
    @Test
    void testBar()
    {
        final LauncherRow row = new LauncherRow(() -> "Text").bar(() -> 4, 10);

        assertEquals(4, row.getBar());
        assertEquals(10, row.getLevels());
        assertTrue(row.hasValue());
        assertNull(row.getValue());
    }

    /**
     * Test a row that is not enabled: it is never chosen and does nothing; and a row that is not shown, left out of
     * the rows of its panel.
     */
    @Test
    void testEnabledAndShown()
    {
        final boolean[] state =
        {
            false, false
        };
        final List<String> done = new ArrayList<>();
        final LauncherRow row = new LauncherRow(() -> "Text").onActivate(() -> done.add("act"))
                                                           .onChange(direction -> done.add("change"))
                                                           .enabledWhen(() -> state[0])
                                                           .shownWhen(() -> state[1]);
        final LauncherPanel panel = new LauncherPanel(() -> "Heading", List.of(new LauncherRow(() -> "First"), row));

        assertFalse(row.isEnabled());
        assertFalse(row.isChoice());
        assertFalse(row.change(1));
        assertFalse(row.activate());
        assertTrue(done.isEmpty());
        assertEquals(1, panel.getShown().size());
        assertFalse(panel.logo());

        state[0] = true;
        state[1] = true;
        assertTrue(row.isChoice());
        assertTrue(row.activate());
        assertEquals(2, panel.getShown().size());
        assertEquals("Heading", panel.heading().get());
    }

    /**
     * Test a row that is not enabled and says why: the cursor can go on it, so that its hint is read, and it does
     * nothing.
     */
    @Test
    void testDisabledWithHint()
    {
        final List<String> done = new ArrayList<>();
        final LauncherRow row = new LauncherRow(() -> "Text").onActivate(() -> done.add("act"))
                                                           .onChange(direction -> done.add("change"))
                                                           .enabledWhen(() -> false)
                                                           .hint(() -> "Why");

        assertFalse(row.isEnabled());
        assertTrue(row.isChoice());
        assertFalse(row.activate());
        assertFalse(row.change(1));
        assertTrue(done.isEmpty());
        assertEquals("Why", row.getHint());
    }
}
