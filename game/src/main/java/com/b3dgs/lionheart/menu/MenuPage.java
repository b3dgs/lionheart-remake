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

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/**
 * A page of a menu: its look, its heading, its rows, the cursor and what back does (menu.md, "Screens"). The cursor
 * goes from row to row and stops at the first and at the last, never wraps (menu.md, "Input"); a row that is a label
 * is skipped. Left and right change the value of the row of the cursor, the confirmation does its action, a click
 * puts the cursor on a row and does its action.
 */
public final class MenuPage
{
    /** The texts that are not rows. */
    private final List<Text> texts = new ArrayList<>();
    /** The look. */
    private final Look look;
    /** The heading, {@code null} for none. */
    private final Supplier<String> heading;
    /** The rows. */
    private final List<MenuRow> rows;
    /** What the back action does, {@code null} for nothing. */
    private final Runnable back;
    /** What is told when the cursor moves, {@code null} for nothing. */
    private Runnable moved;
    /** What takes the button pressed while a binding is waited for, {@code null} when none is. */
    private IntConsumer capture;
    /** The row of the cursor. */
    private int cursor;
    /** The place of the text of a row that has a value, bitmap pixels. */
    private int labelX = MenuLayout.LABEL_X;
    /** The place of the value of a row, bitmap pixels. */
    private int valueX = MenuLayout.VALUE_X;
    /** {@code true} if left and right move the cursor and up and down do nothing. */
    private boolean horizontal;

    /**
     * Create a page. The cursor starts on the first row that can be chosen.
     * 
     * @param look The look.
     * @param heading The heading, {@code null} for none.
     * @param rows The rows, in the order of the cursor.
     * @param back What the back action does, {@code null} for nothing.
     */
    public MenuPage(Look look, Supplier<String> heading, List<MenuRow> rows, Runnable back)
    {
        super();

        this.look = look;
        this.heading = heading;
        this.rows = List.copyOf(rows);
        this.back = back;
        cursor = next(-1, 1);
    }

    /**
     * Find the next row that can be chosen.
     * 
     * @param from The row to start from, excluded.
     * @param step 1 downwards, -1 upwards.
     * @return The row, or {@code from} if none.
     */
    private int next(int from, int step)
    {
        for (int i = from + step; i >= 0 && i < rows.size(); i += step)
        {
            if (rows.get(i).isChoice())
            {
                return i;
            }
        }
        return Math.max(from, 0);
    }

    /**
     * Tell the page what to do when the cursor moves.
     * 
     * @param moved The action, a sound.
     */
    public void setMoved(Runnable moved)
    {
        this.moved = moved;
    }

    /**
     * Add a text that is not a row.
     * 
     * @param text The text.
     * @param y The vertical place, bitmap pixels.
     * @param color The index of the colour in the palette.
     */
    public void addText(Supplier<String> text, int y, int color)
    {
        texts.add(new Text(text, y, color));
    }

    /**
     * Get the texts that are not rows.
     * 
     * @return The texts.
     */
    public List<Text> getTexts()
    {
        return texts;
    }

    /**
     * Place the text and the value of the rows that have a value, as the page needs more room than the options of the
     * original, whose words in some languages are wider than its column.
     * 
     * @param labelX The place of the text, bitmap pixels.
     * @param valueX The place of the value, bitmap pixels.
     */
    public void setColumns(int labelX, int valueX)
    {
        this.labelX = labelX;
        this.valueX = valueX;
    }

    /**
     * Get the place of the text of a row that has a value.
     * 
     * @return The place, bitmap pixels.
     */
    public int getLabelX()
    {
        return labelX;
    }

    /**
     * Get the place of the value of a row.
     * 
     * @return The place, bitmap pixels.
     */
    public int getValueX()
    {
        return valueX;
    }

    /**
     * Make the cursor move with left and right, as in the continue (menu.md): left is the first row, right the next.
     * 
     * @param horizontal {@code true} for the continue.
     */
    public void setHorizontal(boolean horizontal)
    {
        this.horizontal = horizontal;
    }

    /**
     * Wait for a button: the next button pressed goes to the consumer, nothing else acts until then.
     * 
     * @param capture The consumer of the code, {@code null} to stop waiting.
     */
    public void setCapture(IntConsumer capture)
    {
        this.capture = capture;
    }

    /**
     * Tell if a button is waited for.
     * 
     * @return {@code true} while a binding is captured.
     */
    public boolean isCapturing()
    {
        return capture != null;
    }

    /**
     * Get the look.
     * 
     * @return The look.
     */
    public Look getLook()
    {
        return look;
    }

    /**
     * Get the heading.
     * 
     * @return The text of the heading, {@code null} for none.
     */
    public String getHeading()
    {
        return heading == null ? null : heading.get();
    }

    /**
     * Get the rows.
     * 
     * @return The rows.
     */
    public List<MenuRow> getRows()
    {
        return rows;
    }

    /**
     * Get the row of the cursor.
     * 
     * @return The index of the row.
     */
    public int getCursor()
    {
        return cursor;
    }

    /**
     * Put the cursor on a row.
     * 
     * @param cursor The index of the row.
     * @throws IllegalArgumentException If there is no such row.
     */
    public void setCursor(int cursor)
    {
        if (cursor < 0 || cursor >= rows.size())
        {
            throw new IllegalArgumentException("No row " + cursor);
        }
        this.cursor = cursor;
    }

    /**
     * Find the row at a place.
     * 
     * @param x The horizontal place, bitmap pixels.
     * @param y The vertical place, bitmap pixels.
     * @return The index of the row, {@code -1} if none can be chosen there.
     */
    public int getRowAt(double x, double y)
    {
        for (int i = 0; i < rows.size(); i++)
        {
            final MenuRow row = rows.get(i);
            final int top = row.getY() - MenuLayout.ROW_MARGIN;
            final boolean inside = row.getX() == MenuRow.CENTERED
                                   || x >= row.getX() - MenuLayout.ROW_MARGIN && x < row.getX() + MenuLayout.HIT_WIDTH;
            if (row.isChoice() && inside && y >= top && y < top + MenuLayout.ROW_HEIGHT)
            {
                return i;
            }
        }
        return -1;
    }

    /**
     * Run a step: the back action, a click, the directions, the confirmation. At most one of them acts.
     * 
     * @param input What the player did.
     * @param pointerX The horizontal place of the pointer in bitmap pixels ({@link MenuLayout#toBitmapX(double, int)}),
     *            used by a click.
     * @param pointerY The vertical place of the pointer in bitmap pixels ({@link MenuLayout#toBitmapY(double, int)}),
     *            used by a click.
     */
    public void update(MenuInput input, double pointerX, double pointerY)
    {
        if (capture != null)
        {
            if (input.isBindable())
            {
                final IntConsumer taker = capture;
                capture = null;
                taker.accept(input.getCode());
            }
            return;
        }
        if (input.isBack())
        {
            if (back != null)
            {
                back.run();
            }
        }
        else if (input.isClicked())
        {
            click(pointerX, pointerY);
        }
        else if (horizontal)
        {
            moveSideways(input);
        }
        else if (!changeValue(input))
        {
            move(input);
        }
    }

    /**
     * Put the cursor on the row under the pointer, as the mouse passes over it.
     * 
     * @param x The horizontal place of the pointer, bitmap pixels.
     * @param y The vertical place of the pointer, bitmap pixels.
     */
    public void hover(double x, double y)
    {
        final int row = getRowAt(x, y);
        if (row >= 0 && !isCapturing())
        {
            moveTo(row);
        }
    }

    /**
     * Click on a row: the cursor goes there and the row acts.
     * 
     * @param x The horizontal place, bitmap pixels.
     * @param y The place, bitmap pixels.
     */
    private void click(double x, double y)
    {
        final int row = getRowAt(x, y);
        if (row >= 0)
        {
            moveTo(row);
            rows.get(row).activate();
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
        final MenuRow row = rows.get(cursor);
        final boolean left = row.isRepeating() ? input.isLeftRepeated() : input.isLeft();
        final boolean right = row.isRepeating() ? input.isRightRepeated() : input.isRight();
        if (left)
        {
            row.change(-1);
        }
        else if (right)
        {
            row.change(1);
        }
        return left || right;
    }

    /**
     * Move the cursor with left and right, or confirm.
     * 
     * @param input What the player did.
     */
    private void moveSideways(MenuInput input)
    {
        if (input.isConfirm())
        {
            rows.get(cursor).activate();
        }
        else if (input.isLeft())
        {
            moveTo(next(cursor, -1));
        }
        else if (input.isRight())
        {
            moveTo(next(cursor, 1));
        }
    }

    /**
     * Move the cursor, or confirm.
     * 
     * @param input What the player did.
     */
    private void move(MenuInput input)
    {
        if (input.isConfirm())
        {
            rows.get(cursor).activate();
        }
        else if (input.isUp())
        {
            moveTo(next(cursor, -1));
        }
        else if (input.isDown())
        {
            moveTo(next(cursor, 1));
        }
    }

    /**
     * Move the cursor to a row, telling the listener if it moved.
     * 
     * @param row The row.
     */
    private void moveTo(int row)
    {
        if (row != cursor)
        {
            cursor = row;
            if (moved != null)
            {
                moved.run();
            }
        }
    }

    /** The look of the page: which pictures and which palette. */
    public enum Look
    {
        /** The main menu: the frame with the palette of the title, the logo. */
        TITLE,
        /** The options and their pages: the frame, the crown. */
        OPTIONS,
        /** The continue: the frame, the crown, the hero. */
        CONTINUE,
        /** The game over: the frame, the crown. */
        GAME_OVER
    }

    /**
     * A text of the page that is not a row, centred in the bitmap.
     * 
     * @param text The text.
     * @param y The vertical place, bitmap pixels.
     * @param color The index of its colour in the palette: 1 white, 8 grey, 9 light blue.
     */
    public record Text(Supplier<String> text, int y, int color)
    {
        // Record
    }
}
