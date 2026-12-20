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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionheart.menu.MenuPage.Look;

/**
 * Test {@link MenuPage}: the cursor of the original (one row per press, no wrap, labels skipped), the values changed
 * by left and right, the confirmation, the click and the wait for a button.
 */
final class MenuPageTest
{
    /** The rows' values. */
    private final int[] values = new int[3];
    /** What the page did. */
    private final List<String> done = new ArrayList<>();
    /** The page under test: a label, three rows, one of them with a value. */
    private final MenuPage page = create();

    /**
     * Create the page.
     * 
     * @return The page.
     */
    private MenuPage create()
    {
        final List<MenuRow> rows = new ArrayList<>();
        rows.add(new MenuRow(() -> "label", 100));
        rows.add(new MenuRow(() -> "first", 130).value(() -> String.valueOf(values[0]))
                                                .onChange(direction -> values[0] += direction)
                                                .onActivate(() -> done.add("first")));
        rows.add(new MenuRow(() -> "second", 165).onActivate(() -> done.add("second")));
        rows.add(new MenuRow(() -> "third", 200).onRepeatedChange(direction -> values[2] += direction));
        final MenuPage created = new MenuPage(Look.OPTIONS, () -> "HEAD", rows, () -> done.add("back"));
        created.setMoved(() -> done.add("moved"));
        return created;
    }

    /**
     * Test the start: the cursor on the first row that can be chosen, the label skipped, the heading.
     */
    @Test
    void testStart()
    {
        assertEquals(1, page.getCursor());
        assertEquals("HEAD", page.getHeading());
        assertEquals(Look.OPTIONS, page.getLook());
        assertEquals(4, page.getRows().size());
        assertEquals("first", page.getRows().get(1).getLabel());
        assertEquals("0", page.getRows().get(1).getValue());
        assertNull(page.getRows().get(2).getValue());
        assertEquals(165, page.getRows().get(2).getY());
        assertEquals(MenuRow.CENTERED, page.getRows().get(2).getX());
        assertFalse(page.getRows().get(0).isChoice());
    }

    /**
     * Test the cursor: down, up, stops at the ends, never wraps, tells it moved only when it did.
     */
    @Test
    void testCursor()
    {
        final MenuInput input = new MenuInput();
        page.update(input.press(false, false, false, true), 0, 0);
        assertEquals(2, page.getCursor());
        page.update(input.press(false, false, false, true), 0, 0);
        assertEquals(3, page.getCursor());
        page.update(input.press(false, false, false, true), 0, 0);
        assertEquals(3, page.getCursor());
        page.update(input.press(false, false, true, false), 0, 0);
        page.update(input.press(false, false, true, false), 0, 0);
        assertEquals(1, page.getCursor());
        page.update(input.press(false, false, true, false), 0, 0);
        assertEquals(1, page.getCursor());
        assertEquals(List.of("moved", "moved", "moved", "moved"), done);
    }

    /**
     * Test the values: left and right change the value of the row of the cursor, a held direction repeats only for a
     * row that repeats.
     */
    @Test
    void testValues()
    {
        final MenuInput input = new MenuInput();
        page.update(input.press(false, true, false, false), 0, 0);
        page.update(input.press(false, true, false, false), 0, 0);
        page.update(input.press(true, false, false, false), 0, 0);
        assertEquals(1, values[0]);
        page.update(input.clear().repeat(false, true), 0, 0);
        assertEquals(1, values[0]);

        page.update(input.clear().press(false, false, false, true), 0, 0);
        page.update(input.clear().press(false, false, false, true), 0, 0);
        assertEquals(3, page.getCursor());
        page.update(input.clear().repeat(false, true), 0, 0);
        page.update(input.clear().repeat(false, true), 0, 0);
        assertEquals(2, values[2]);
    }

    /**
     * Test the confirmation: the action of the row, else the value goes to the next one; back runs its action.
     */
    @Test
    void testConfirmAndBack()
    {
        final MenuInput input = new MenuInput();
        page.update(input.act(true, false), 0, 0);
        assertEquals(List.of("first"), done);
        page.update(input.clear().press(false, false, false, true).act(false, false), 0, 0);
        page.update(input.clear().act(true, false), 0, 0);
        assertEquals("second", done.get(done.size() - 1));
        page.update(input.clear().press(false, false, false, true), 0, 0);
        page.update(input.clear().act(true, false), 0, 0);
        assertEquals(1, values[2]);
        page.update(input.clear().act(false, true), 0, 0);
        assertEquals("back", done.get(done.size() - 1));
    }

    /**
     * Test the click and the pointer over a row: the cursor goes there, the row acts; a click on a label does nothing.
     */
    @Test
    void testClick()
    {
        final MenuInput input = new MenuInput();
        page.update(input.click(0, 0), 320.0, 166.0);
        assertEquals(2, page.getCursor());
        assertEquals(List.of("moved", "second"), done);
        assertEquals(-1, page.getRowAt(320.0, 101.0));
        assertEquals(1, page.getRowAt(0.0, 131.0));
        page.update(input.clear().click(0, 0), 320.0, 101.0);
        assertEquals(2, page.getCursor());
        page.hover(320.0, 201.0);
        assertEquals(3, page.getCursor());
        page.hover(320.0, 10.0);
        assertEquals(3, page.getCursor());
    }

    /**
     * Test the wait for a button: nothing else acts, a button of the pointer is not taken, a key is.
     */
    @Test
    void testCapture()
    {
        final MenuInput input = new MenuInput();
        final int[] code =
        {
            -1
        };
        page.setCapture(taken -> code[0] = taken);
        assertTrue(page.isCapturing());
        page.update(input.press(false, false, false, true).act(false, true), 0, 0);
        assertEquals(1, page.getCursor());
        assertTrue(page.isCapturing());
        page.update(input.clear().code(Key.Q), 0, 0);
        assertEquals(Key.Q, code[0]);
        assertFalse(page.isCapturing());
        assertEquals(List.of(), done);
    }

    /**
     * Test the continue's way: left and right move the cursor and up and down do nothing.
     */
    @Test
    void testHorizontal()
    {
        final List<MenuRow> rows = List.of(new MenuRow(() -> "YES", 200).at(208).onActivate(() -> done.add("yes")),
                                           new MenuRow(() -> "NO", 200).at(400).onActivate(() -> done.add("no")));
        final MenuPage horizontal = new MenuPage(Look.CONTINUE, null, rows, null);
        horizontal.setHorizontal(true);
        final MenuInput input = new MenuInput();

        horizontal.update(input.press(false, false, false, true), 0, 0);
        assertEquals(0, horizontal.getCursor());
        horizontal.update(input.clear().press(false, true, false, false), 0, 0);
        assertEquals(1, horizontal.getCursor());
        horizontal.update(input.clear().press(true, false, false, false), 0, 0);
        assertEquals(0, horizontal.getCursor());
        assertEquals(1, horizontal.getRowAt(410.0, 201.0));
        assertEquals(-1, horizontal.getRowAt(380.0, 201.0));
        assertNull(horizontal.getHeading());
        horizontal.addText(() -> "text", 10, 1);
        assertEquals(1, horizontal.getTexts().size());
        assertThrows(IllegalArgumentException.class, () -> horizontal.setCursor(2));
    }
}
