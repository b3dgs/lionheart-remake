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

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/**
 * What the launcher menu shows and where its cursor is: the panel, the panels it was opened from, the row of the
 * cursor and the first row shown. The cursor goes from row to row and stops at the first and at the last, as in the
 * other menu screens (menu.md, "Input"); it skips the labels and the rows that are not enabled. Left and right change
 * the value of its row, the confirmation does its action, the back action comes back to the panel before. The pointer
 * puts the cursor on the row it passes over; a click does the action of the row or gives its next value, the value
 * before on its left arrow. A panel with more rows than the screen shows scrolls with the cursor, and by a click on
 * the mark of its hidden rows.
 */
public final class LauncherPage implements LauncherNavigator
{
    /** Index of the cursor when the panel has no row to choose. */
    public static final int NO_ROW = -1;

    /** The panels left by an opening, to come back to. */
    private final Deque<LauncherPage.Opened> stack = new ArrayDeque<>();
    /** The panel shown. */
    private LauncherPanel panel;
    /** The row of the cursor, {@code null} when the panel has none to choose. */
    private LauncherRow cursor;
    /** The first row shown, among the rows of the panel that are shown. */
    private int scroll;
    /** What is told when the cursor moves, {@code null} for nothing. */
    private Runnable moved;
    /** What is told when a panel is left by the way back, {@code null} for nothing. */
    private Runnable closed;
    /** What takes the button pressed while a binding is waited for, {@code null} when none is. */
    private IntConsumer capture;

    /**
     * Create the page on its first panel.
     * 
     * @param first Creates the first panel, given the navigator that opens the panels after it.
     */
    public LauncherPage(Function<LauncherNavigator, LauncherPanel> first)
    {
        super();

        panel = first.apply(this);
        cursor = first(panel.getShown());
    }

    /**
     * Tell the page what to do when the cursor moves.
     * 
     * @param action The action, a sound.
     */
    public void setMoved(Runnable action)
    {
        moved = action;
    }

    /**
     * Tell the page what to do when a panel is left by the way back.
     * 
     * @param action The action: the options are written.
     */
    public void setClosed(Runnable action)
    {
        closed = action;
    }

    @Override
    public void capture(IntConsumer taker)
    {
        capture = taker;
    }

    @Override
    public boolean isCapturing()
    {
        return capture != null;
    }

    /**
     * Get the panel shown.
     * 
     * @return The panel.
     */
    public LauncherPanel getPanel()
    {
        return panel;
    }

    /**
     * Get the number of panels opened over the first one.
     * 
     * @return The depth, 0 on the first panel.
     */
    int getDepth()
    {
        return stack.size();
    }

    /**
     * Get the row of the cursor.
     * 
     * @return The row, {@code null} when the panel has none to choose.
     */
    public LauncherRow getCursorRow()
    {
        return cursor;
    }

    /**
     * Get the place of the cursor among the rows shown.
     * 
     * @return The index of the row, {@link #NO_ROW} when the panel has none to choose.
     */
    int getCursor()
    {
        return cursor == null ? NO_ROW : panel.getShown().indexOf(cursor);
    }

    /**
     * Get the first row drawn.
     * 
     * @return The index of the row among the rows shown.
     */
    public int getScroll()
    {
        return scroll;
    }

    @Override
    public void open(Supplier<LauncherPanel> next)
    {
        open(next, null);
    }

    @Override
    public void open(Supplier<LauncherPanel> next, Runnable left)
    {
        stack.push(new LauncherPage.Opened(panel, cursor, scroll, left));
        panel = next.get();
        cursor = first(panel.getShown());
        scroll = 0;
    }

    @Override
    public void back()
    {
        if (!stack.isEmpty())
        {
            final LauncherPage.Opened opened = stack.pop();
            panel = opened.panel();
            cursor = opened.cursor();
            scroll = opened.scroll();
            if (opened.left() != null)
            {
                opened.left().run();
            }
            if (closed != null)
            {
                closed.run();
            }
        }
    }

    /**
     * Find the next row that can be chosen.
     * 
     * @param rows The rows shown.
     * @param from The index to start from, excluded.
     * @param step 1 downwards, -1 upwards.
     * @return The row, {@code null} if none.
     */
    private static LauncherRow next(List<LauncherRow> rows, int from, int step)
    {
        LauncherRow found = null;
        for (int i = from + step; found == null && i >= 0 && i < rows.size(); i += step)
        {
            if (rows.get(i).isChoice())
            {
                found = rows.get(i);
            }
        }
        return found;
    }

    /**
     * Find the row the cursor starts on: the first one that is enabled, else the first one that can take it.
     * 
     * @param rows The rows shown.
     * @return The row, {@code null} if none.
     */
    private static LauncherRow first(List<LauncherRow> rows)
    {
        LauncherRow found = null;
        for (int i = 0; found == null && i < rows.size(); i++)
        {
            if (rows.get(i).isChoice() && rows.get(i).isEnabled())
            {
                found = rows.get(i);
            }
        }
        return found != null ? found : next(rows, NO_ROW, 1);
    }

    /**
     * Keep the cursor on a row that can take it and inside the rows drawn: a change may hide or disable its row, a
     * move may take it out of the rows drawn.
     * 
     * @param plan The places of the rows of the panel.
     */
    public void settle(LauncherPlan plan)
    {
        final List<LauncherRow> rows = panel.getShown();
        if (cursor == null || !cursor.isChoice() || !rows.contains(cursor))
        {
            cursor = first(rows);
        }
        final int visible = plan.getRows();
        final int index = rows.indexOf(cursor);
        if (index >= 0 && index < scroll)
        {
            scroll = index;
        }
        else if (index >= scroll + visible)
        {
            scroll = index - visible + 1;
        }
        scroll = Math.clamp(scroll, 0, Math.max(0, rows.size() - visible));
    }

    /**
     * Run a step: the button of a binding waited for, else the back action, a click, the directions or the
     * confirmation. At most one of them acts.
     * 
     * @param input What the player did; the place of its pointer in pixels of the frame.
     * @param plan The places of the rows of the panel.
     */
    public void update(MenuInput input, LauncherPlan plan)
    {
        settle(plan);
        if (capture != null)
        {
            capture(input);
        }
        else if (cursor != null && cursor.isTyped() && input.getDigit() != MenuInput.NO_DIGIT)
        {
            cursor.type(input.getDigit());
        }
        else if (input.isBack())
        {
            back();
        }
        else if (input.isClicked())
        {
            click(plan, input.getPointerX(), input.getPointerY());
        }
        else if (cursor != null && !changeValue(input))
        {
            move(input);
        }
        settle(plan);
    }

    /**
     * Take the button of the binding waited for; the back action, a click or a tap stop waiting (a touch screen has no
     * key to give).
     * 
     * @param input What the player did.
     */
    private void capture(MenuInput input)
    {
        if (input.isBack() || input.isClicked())
        {
            capture = null;
        }
        else if (input.isBindable())
        {
            final IntConsumer taker = capture;
            capture = null;
            taker.accept(input.getCode());
        }
    }

    /**
     * Put the cursor on the row under the pointer, as the mouse passes over it.
     * 
     * @param plan The places of the rows of the panel.
     * @param x The horizontal place of the pointer, pixels of the frame.
     * @param y The vertical place of the pointer, pixels of the frame.
     */
    public void hover(LauncherPlan plan, double x, double y)
    {
        final LauncherRow row = getRowAt(plan, x, y);
        if (row != null && row.isChoice() && capture == null)
        {
            moveTo(row);
        }
    }

    /**
     * Get the row under the pointer.
     * 
     * @param plan The places of the rows of the panel.
     * @param x The horizontal place of the pointer, pixels of the frame.
     * @param y The vertical place of the pointer, pixels of the frame.
     * @return The row, {@code null} if the pointer is on none.
     */
    private LauncherRow getRowAt(LauncherPlan plan, double x, double y)
    {
        final List<LauncherRow> rows = panel.getShown();
        final int slot = plan.getSlotAt(x, y);
        final int index = scroll + slot;
        return slot >= 0 && index < rows.size() ? rows.get(index) : null;
    }

    /**
     * Click: on a row, the cursor goes there and the row acts, its value going back on its left arrow; on a mark of
     * the hidden rows, the cursor goes to the first row hidden on that side.
     * 
     * @param plan The places of the rows of the panel.
     * @param x The horizontal place of the pointer, pixels of the frame.
     * @param y The vertical place of the pointer, pixels of the frame.
     */
    private void click(LauncherPlan plan, double x, double y)
    {
        final List<LauncherRow> rows = panel.getShown();
        final int slot = plan.getSlotAt(x, y);
        final LauncherRow row = getRowAt(plan, x, y);
        if (slot == LauncherPlan.SLOT_ABOVE)
        {
            moveTo(next(rows, scroll, -1));
        }
        else if (slot == LauncherPlan.SLOT_BELOW)
        {
            moveTo(next(rows, scroll + plan.getRows() - 1, 1));
        }
        else if (row != null && row.isChoice())
        {
            moveTo(row);
            if (!row.hasChange() || x < plan.getValueX() || !row.change(plan.isDecrease(x) ? -1 : 1))
            {
                row.activate();
            }
        }
    }

    /**
     * Change the value of the row of the cursor.
     * 
     * @param input What the player did.
     * @return {@code true} if a value was asked to change, whether the row has one or not.
     */
    private boolean changeValue(MenuInput input)
    {
        final boolean left = cursor.isRepeating() ? input.isLeftRepeated() : input.isLeft();
        final boolean right = cursor.isRepeating() ? input.isRightRepeated() : input.isRight();
        if (left)
        {
            cursor.change(-1);
        }
        else if (right)
        {
            cursor.change(1);
        }
        return left || right;
    }

    /**
     * Move the cursor, or confirm.
     * 
     * @param input What the player did.
     */
    private void move(MenuInput input)
    {
        final List<LauncherRow> rows = panel.getShown();
        if (input.isConfirm())
        {
            cursor.activate();
        }
        else if (input.isUp())
        {
            moveTo(next(rows, rows.indexOf(cursor), -1));
        }
        else if (input.isDown())
        {
            moveTo(next(rows, rows.indexOf(cursor), 1));
        }
    }

    /**
     * Move the cursor to a row, telling the listener if it moved.
     * 
     * @param row The row, {@code null} to stay.
     */
    private void moveTo(LauncherRow row)
    {
        if (row != null && row != cursor)
        {
            cursor = row;
            if (moved != null)
            {
                moved.run();
            }
        }
    }

    /**
     * A panel left by an opening.
     * 
     * @param panel The panel.
     * @param cursor The row of its cursor.
     * @param scroll The first row it drew.
     * @param left Called when the panel opened over it is left, {@code null} for nothing.
     */
    private record Opened(LauncherPanel panel, LauncherRow cursor, int scroll, Runnable left)
    {
        // Record
    }
}
