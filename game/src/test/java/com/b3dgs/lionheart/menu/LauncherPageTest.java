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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.input.PointerButton;

/**
 * Test {@link LauncherPage}: the cursor, the values, the panels opened and left, the pointer, the rows hidden when a
 * panel has more than the screen shows, and the button waited for.
 */
final class LauncherPageTest
{
    /** A measure of 12 pixels per character in the large font and 7 in the small one. */
    private static final LauncherLayout.Measure MEASURE = (text, large) -> text.length() * (large ? 12 : 7);
    /** The layout of the frame of the base view. */
    private static final LauncherLayout LAYOUT = new LauncherLayout(640, 480, true);

    /** What the rows did. */
    private final List<String> done = new ArrayList<>();
    /** What the player did. */
    private final MenuInput input = new MenuInput();

    /**
     * Create a row with a value.
     * 
     * @param name The name of the row.
     * @return The row.
     */
    private LauncherRow value(String name)
    {
        return new LauncherRow(() -> name).value(() -> "Value").onChange(direction -> done.add(name + " " + direction));
    }

    /**
     * Create a row with an action.
     * 
     * @param name The name of the row.
     * @return The row.
     */
    private LauncherRow action(String name)
    {
        return new LauncherRow(() -> name).onActivate(() -> done.add(name));
    }

    /**
     * Run a step of a page.
     * 
     * @param page The page.
     */
    private void step(LauncherPage page)
    {
        page.update(input, LAYOUT.plan(page.getPanel(), MEASURE));
        input.clear();
    }

    /**
     * Test the cursor: it starts on the first row to choose, goes down and up over the labels, the spaces and the rows
     * that are not enabled, stops at the first and at the last row, and tells its moves.
     */
    @Test
    void testCursor()
    {
        final List<String> moves = new ArrayList<>();
        final LauncherPanel panel = new LauncherPanel(() -> "Heading",
                                                      List.of(new LauncherRow(() -> "Label"),
                                                              value("a"),
                                                              LauncherRow.space(),
                                                              action("b").enabledWhen(() -> false),
                                                              action("c")));
        final LauncherPage page = new LauncherPage(navigator -> panel);
        page.setMoved(() -> moves.add("moved"));

        assertSame(panel, page.getPanel());
        assertEquals(1, page.getCursor());
        assertEquals(0, page.getDepth());
        step(page);
        input.press(false, false, true, false);
        step(page);
        assertEquals(1, page.getCursor(), "the first row");
        assertTrue(moves.isEmpty());

        input.press(false, false, false, true);
        step(page);
        assertEquals(4, page.getCursor(), "over the space and the row that is not enabled");
        input.press(false, false, false, true);
        step(page);
        assertEquals(4, page.getCursor(), "the last row");
        assertEquals(1, moves.size());

        input.act(true, false);
        step(page);
        input.press(false, false, true, false);
        step(page);
        input.press(true, false, false, false);
        step(page);
        input.press(false, true, false, false);
        step(page);
        input.act(true, false);
        step(page);
        assertEquals(List.of("c", "a -1", "a 1", "a 1"), done);
    }

    /**
     * Test a value that repeats while its direction is held, and one that does not.
     */
    @Test
    void testRepeat()
    {
        final LauncherRow repeating = new LauncherRow(() -> "a").value(() -> "Value")
                                                              .onRepeatedChange(direction -> done.add("a " + direction));
        final LauncherPage page = new LauncherPage(navigator -> new LauncherPanel(() -> "Heading",
                                                                                 List.of(repeating, value("b"))));
        input.repeat(false, true);
        step(page);
        assertEquals(List.of("a 1"), done);

        input.press(false, false, false, true);
        step(page);
        input.repeat(false, true);
        step(page);
        assertEquals(List.of("a 1"), done, "no repeat for the row b");
    }

    /**
     * Test the panels: a row opens one, the back action and a row come back to the panel before with its cursor, and
     * the way back is told; on the first panel the back action does nothing.
     */
    @Test
    void testOpenAndBack()
    {
        final LauncherPanel second = new LauncherPanel(() -> "Second", List.of(value("x"), action("y")));
        final LauncherPage[] holder = new LauncherPage[1];
        final LauncherPage page = new LauncherPage(navigator -> new LauncherPanel(() -> "First",
                                                                                 List.of(value("a"),
                                                                                         new LauncherRow(() -> "open").onActivate(() -> navigator.open(() -> second)))));
        holder[0] = page;
        page.setClosed(() -> done.add("closed"));

        input.act(false, true);
        step(page);
        assertEquals(0, page.getDepth());
        assertTrue(done.isEmpty());

        input.press(false, false, false, true);
        step(page);
        input.act(true, false);
        step(page);
        assertSame(second, page.getPanel());
        assertEquals(1, page.getDepth());
        assertEquals(0, page.getCursor());

        input.act(false, true);
        step(page);
        assertEquals("First", page.getPanel().heading().get());
        assertEquals(1, page.getCursor(), "the cursor of the panel is kept");
        assertEquals(List.of("closed"), done);
        assertSame(page, holder[0]);
    }

    /**
     * Test the pointer: it puts the cursor on the row it passes over; a click does the action of a row, gives the next
     * value of a value, and the value before on its left arrow; a click outside does nothing.
     */
    @Test
    void testPointer()
    {
        final LauncherPage page = new LauncherPage(navigator -> new LauncherPanel(() -> "Heading",
                                                                                 List.of(value("a"),
                                                                                         value("b"),
                                                                                         LauncherRow.space(),
                                                                                         action("c"))));
        final LauncherPlan plan = LAYOUT.plan(page.getPanel(), MEASURE);
        final double x = plan.getLabelX() + 4.0;

        page.hover(plan, x, plan.getRowY(1) + 3.0);
        assertEquals(1, page.getCursor());
        page.hover(plan, x, plan.getRowY(2) + 3.0);
        assertEquals(1, page.getCursor(), "a space is not chosen");

        input.click(x, plan.getRowY(0) + 3.0).code(PointerButton.LEFT);
        step(page);
        assertEquals(0, page.getCursor());
        input.click(plan.getValueX() + 2.0, plan.getRowY(1) + 3.0);
        step(page);
        input.click(plan.getCenterX(), plan.getRowY(3) + 3.0);
        step(page);
        input.click(x, plan.getRowY(3) + 60.0);
        step(page);
        input.click(5.0, 5.0);
        step(page);
        assertEquals(List.of("a 1", "b -1", "c"), done);
        assertEquals(3, page.getCursor());
    }

    /**
     * Test a panel with more rows than the screen shows: the rows scroll with the cursor, and a click on the mark of
     * the hidden rows goes to the first row hidden on that side.
     */
    @Test
    void testScroll()
    {
        final List<LauncherRow> rows = new ArrayList<>();
        for (int i = 0; i < 30; i++)
        {
            rows.add(value("row" + i));
        }
        final LauncherPage page = new LauncherPage(navigator -> new LauncherPanel(() -> "Heading", rows));
        final LauncherPlan plan = LAYOUT.plan(page.getPanel(), MEASURE);
        final int shown = plan.getRows();

        assertFalse(plan.isLarge());
        assertTrue(shown > 20 && shown < 30, "rows shown: " + shown);
        assertEquals(0, page.getScroll());
        for (int i = 0; i < shown; i++)
        {
            input.press(false, false, false, true);
            step(page);
        }
        assertEquals(shown, page.getCursor());
        assertEquals(1, page.getScroll(), "the cursor stays inside the rows shown");

        input.click(plan.getCenterX(), plan.getBelowY() + 1.0);
        step(page);
        assertEquals(shown + 1, page.getCursor());
        assertEquals(2, page.getScroll());
        input.click(plan.getCenterX(), plan.getAboveY());
        step(page);
        assertEquals(1, page.getCursor());
        assertEquals(1, page.getScroll());

        input.click(plan.getLabelX() + 4.0, plan.getRowY(2) + 2.0);
        step(page);
        assertEquals(3, page.getCursor(), "the third row shown is the fourth of the panel");
        for (int i = 0; i < 40; i++)
        {
            input.press(false, false, false, true);
            step(page);
        }
        assertEquals(29, page.getCursor());
        assertEquals(30 - shown, page.getScroll());
    }

    /**
     * Test the cursor of a row that a change hides or disables: it goes to the first row to choose.
     */
    @Test
    void testSettle()
    {
        final boolean[] shown =
        {
            true
        };
        final LauncherPage page = new LauncherPage(navigator -> new LauncherPanel(() -> "Heading",
                                                                                 List.of(value("a"),
                                                                                         value("b").shownWhen(() -> shown[0]))));
        input.press(false, false, false, true);
        step(page);
        assertEquals(1, page.getCursor());

        shown[0] = false;
        step(page);
        assertEquals(0, page.getCursor());
        assertEquals("a", page.getCursorRow().getLabel());

        final LauncherPage empty = new LauncherPage(navigator -> new LauncherPanel(() -> "Heading",
                                                                                  List.of(new LauncherRow(() -> "Label"))));
        input.act(true, false);
        step(empty);
        assertEquals(LauncherPage.NO_ROW, empty.getCursor());
        assertNull(empty.getCursorRow());
    }

    /**
     * Test a row that is not enabled and has a hint: the cursor starts on the first row that is enabled, goes on the
     * other to show its hint, where nothing acts; with no row enabled the cursor starts on the first one.
     */
    @Test
    void testDisabledWithHint()
    {
        final LauncherRow why = action("x").enabledWhen(() -> false).hint(() -> "Why");
        final LauncherPage page = new LauncherPage(navigator -> new LauncherPanel(() -> "Heading",
                                                                                 List.of(why, value("a"))));
        assertEquals(1, page.getCursor());
        input.press(false, false, true, false);
        step(page);
        assertEquals(0, page.getCursor());
        assertEquals("Why", page.getCursorRow().getHint());
        input.act(true, false);
        step(page);
        input.press(false, true, false, false);
        step(page);
        assertTrue(done.isEmpty());

        final LauncherPage alone = new LauncherPage(navigator -> new LauncherPanel(() -> "Heading", List.of(why)));
        assertEquals(0, alone.getCursor());
    }

    /**
     * Test the button waited for: the next key goes to the consumer and nothing else acts; a button of the pointer is
     * not taken and stops waiting, as the back action does.
     */
    @Test
    void testCapture()
    {
        final List<Integer> codes = new ArrayList<>();
        final LauncherPage page = new LauncherPage(navigator -> new LauncherPanel(() -> "Heading",
                                                                                 List.of(value("a"), value("b"))));
        page.capture(codes::add);
        assertTrue(page.isCapturing());

        input.press(false, false, false, true);
        step(page);
        assertEquals(0, page.getCursor(), "nothing else acts");
        input.code(Key.A);
        step(page);
        assertFalse(page.isCapturing());
        assertEquals(List.of(Integer.valueOf(Key.A)), codes);

        page.capture(codes::add);
        final LauncherPlan plan = LAYOUT.plan(page.getPanel(), MEASURE);
        input.click(plan.getLabelX() + 2.0, plan.getRowY(1) + 2.0).code(PointerButton.LEFT);
        step(page);
        assertFalse(page.isCapturing(), "a click or a tap stops waiting: a touch screen has no key to give");
        assertEquals(1, codes.size(), "a button of the pointer is not taken");
        assertEquals(0, page.getCursor(), "the click does nothing else");
        assertTrue(done.isEmpty());

        page.capture(codes::add);
        input.act(false, true).code(Key.ESCAPE);
        step(page);
        assertFalse(page.isCapturing());
        assertEquals(1, codes.size(), "the back action stops waiting");
        assertEquals(0, page.getDepth());
    }
}
