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

import java.util.function.IntConsumer;
import java.util.function.Supplier;

/**
 * An item of a menu page (menu.md, "Text items"): its text, drawn at the place of the original in bitmap pixels, the
 * value drawn at its right when it has one, what a press of left or right does to the value, what the confirmation
 * does. The cursor moves on the rows in order; a row without action is a label that the cursor never rests on.
 */
public final class MenuRow
{
    /** The place of a row that is centred, or at the column of its label when it has a value. */
    public static final int CENTERED = -1;

    /** The text of the row. */
    private final Supplier<String> label;
    /** The value drawn at the right of the text, {@code null} for none. */
    private Supplier<String> value;
    /** The horizontal place of the left of the row, bitmap pixels, {@link #CENTERED} to centre it. */
    private int x = CENTERED;
    /** The vertical place of the row, bitmap pixels (menu.md, "Pictures and their positions"). */
    private final int y;
    /** What left and right do, -1 and +1, {@code null} for nothing. */
    private IntConsumer change;
    /** What the confirmation does, {@code null} for nothing. */
    private Runnable activate;
    /** {@code true} if a held direction repeats the change. */
    private boolean repeating;

    /**
     * Create a row.
     * 
     * @param label The text of the row.
     * @param y The vertical place, bitmap pixels.
     */
    public MenuRow(Supplier<String> label, int y)
    {
        super();

        this.label = label;
        this.y = y;
    }

    /**
     * Put the row at a place of its own: its text starts there.
     * 
     * @param x The horizontal place, bitmap pixels.
     * @return This row.
     */
    public MenuRow at(int x)
    {
        this.x = x;
        return this;
    }

    /**
     * Give the row a value drawn at its right.
     * 
     * @param value The text of the value.
     * @return This row.
     */
    public MenuRow value(Supplier<String> value)
    {
        this.value = value;
        return this;
    }

    /**
     * Give the row a change by left and right.
     * 
     * @param change Told -1 for left and +1 for right.
     * @return This row.
     */
    public MenuRow onChange(IntConsumer change)
    {
        this.change = change;
        return this;
    }

    /**
     * Give the row a change by left and right that repeats while the direction is held.
     * 
     * @param change Told -1 for left and +1 for right.
     * @return This row.
     */
    public MenuRow onRepeatedChange(IntConsumer change)
    {
        this.change = change;
        repeating = true;
        return this;
    }

    /**
     * Give the row an action of the confirmation.
     * 
     * @param activate The action.
     * @return This row.
     */
    public MenuRow onActivate(Runnable activate)
    {
        this.activate = activate;
        return this;
    }

    /**
     * Get the text of the row.
     * 
     * @return The text.
     */
    public String getLabel()
    {
        return label.get();
    }

    /**
     * Get the value of the row.
     * 
     * @return The text of the value, {@code null} if the row has none.
     */
    public String getValue()
    {
        return value == null ? null : value.get();
    }

    /**
     * Get the horizontal place of the row.
     * 
     * @return The place of the left of the text, bitmap pixels, {@link #CENTERED} for a centred text.
     */
    public int getX()
    {
        return x;
    }

    /**
     * Get the vertical place of the row.
     * 
     * @return The place, bitmap pixels.
     */
    public int getY()
    {
        return y;
    }

    /**
     * Tell if the row can be chosen.
     * 
     * @return {@code true} if it has an action or a change.
     */
    public boolean isChoice()
    {
        return activate != null || change != null;
    }

    /**
     * Tell if a held direction repeats the change.
     * 
     * @return {@code true} if it does.
     */
    public boolean isRepeating()
    {
        return repeating;
    }

    /**
     * Change the value.
     * 
     * @param direction -1 for left, +1 for right.
     * @return {@code true} if the row has a change.
     */
    boolean change(int direction)
    {
        if (change == null)
        {
            return false;
        }
        change.accept(direction);
        return true;
    }

    /**
     * Do the action of the confirmation, else change the value to its next one.
     * 
     * @return {@code true} if the row did something.
     */
    boolean activate()
    {
        if (activate != null)
        {
            activate.run();
            return true;
        }
        return change(1);
    }
}
