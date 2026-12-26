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

import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * A row of a panel of the launcher menu: its text, the value drawn at its right when it has one, what left and right
 * do to the value, what the confirmation does, and what the panel says of it under the rows. The rows of a panel are
 * placed by the screen, one under the other in their order: a row has no place of its own, so that a panel grows by
 * adding a row. A row without value is centred: an action, or a link to another panel. A row without action nor change
 * is a label the cursor never rests on; so is a row that is not enabled, drawn darker; a row that is not shown takes
 * no place.
 */
public final class LauncherRow
{
    /** Level of a row that draws no bar. */
    public static final int NO_BAR = -1;
    /** Always true. */
    private static final BooleanSupplier ALWAYS = () -> true;

    /** The text of the row. */
    private final Supplier<String> label;
    /** The value drawn at the right of the text, {@code null} for none. */
    private Supplier<String> value;
    /** The text the columns keep room for, {@code null} for the value. */
    private Supplier<String> reserved;
    /** The level of the bar drawn as the value, {@code null} for no bar. */
    private IntSupplier bar;
    /** The number of levels of the bar. */
    private int levels;
    /** What the panel says of the row when the cursor is on it, {@code null} for nothing. */
    private Supplier<String> hint;
    /** What left and right do, -1 and +1, {@code null} for nothing. */
    private IntConsumer change;
    /** What the confirmation does, {@code null} for nothing. */
    private Runnable activate;
    /** What a digit typed does, {@code null} for nothing. */
    private IntConsumer digit;
    /** Tells if the row can be chosen. */
    private BooleanSupplier enabled = ALWAYS;
    /** Tells if the row is shown. */
    private BooleanSupplier shown = ALWAYS;
    /** {@code true} if a held direction repeats the change. */
    private boolean repeating;

    /**
     * Create a row.
     * 
     * @param label The text of the row.
     */
    public LauncherRow(Supplier<String> label)
    {
        super();

        this.label = label;
    }

    /**
     * Create an empty row: a space between two groups of rows, such as the options of a panel and its actions.
     * 
     * @return The row, which the cursor skips.
     */
    public static LauncherRow space()
    {
        return new LauncherRow(() -> "");
    }

    /**
     * Give the row a value drawn at its right.
     * 
     * @param text The text of the value.
     * @return This row.
     */
    public LauncherRow value(Supplier<String> text)
    {
        value = text;
        return this;
    }

    /**
     * Keep room for another text than the value, which stands in its place for a while: the columns do not move.
     * 
     * @param text The text.
     * @return This row.
     */
    public LauncherRow reserve(Supplier<String> text)
    {
        reserved = text;
        return this;
    }

    /**
     * Give the row a bar drawn as its value, such as a volume.
     * 
     * @param level The level of the bar, from 0 to the count.
     * @param count The number of levels.
     * @return This row.
     */
    public LauncherRow bar(IntSupplier level, int count)
    {
        bar = level;
        levels = count;
        return this;
    }

    /**
     * Give the row a text that the panel shows under its rows while the cursor is on the row.
     * 
     * @param text The text, which may give {@code null} for nothing.
     * @return This row.
     */
    public LauncherRow hint(Supplier<String> text)
    {
        hint = text;
        return this;
    }

    /**
     * Give the row a change by left and right.
     * 
     * @param action Told -1 for left and +1 for right.
     * @return This row.
     */
    public LauncherRow onChange(IntConsumer action)
    {
        change = action;
        return this;
    }

    /**
     * Give the row a change by left and right that repeats while the direction is held.
     * 
     * @param action Told -1 for left and +1 for right.
     * @return This row.
     */
    public LauncherRow onRepeatedChange(IntConsumer action)
    {
        change = action;
        repeating = true;
        return this;
    }

    /**
     * Give the row an action of the confirmation.
     * 
     * @param action The action.
     * @return This row.
     */
    public LauncherRow onActivate(Runnable action)
    {
        activate = action;
        return this;
    }

    /**
     * Set what a digit typed on the keyboard does.
     * 
     * @param action Given the digit, or {@link MenuInput#ERASE}.
     * @return This row.
     */
    public LauncherRow onDigit(IntConsumer action)
    {
        digit = action;
        return this;
    }

    /**
     * Tell when the row can be chosen: else it is drawn darker and the cursor skips it.
     * 
     * @param condition Tells if the row can be chosen.
     * @return This row.
     */
    public LauncherRow enabledWhen(BooleanSupplier condition)
    {
        enabled = condition;
        return this;
    }

    /**
     * Tell when the row is shown: else it takes no place in the panel.
     * 
     * @param condition Tells if the row is shown.
     * @return This row.
     */
    public LauncherRow shownWhen(BooleanSupplier condition)
    {
        shown = condition;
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
     * Get the text the columns keep room for.
     * 
     * @return The text, the value unless the row reserves another one, {@code null} if the row has none.
     */
    String getReserved()
    {
        return reserved == null ? getValue() : reserved.get();
    }

    /**
     * Get the level of the bar of the row.
     * 
     * @return The level, from 0 to {@link #getLevels()}, {@link #NO_BAR} if the row draws no bar.
     */
    public int getBar()
    {
        return bar == null ? NO_BAR : bar.getAsInt();
    }

    /**
     * Get the number of levels of the bar of the row.
     * 
     * @return The number of levels, 0 if the row draws no bar.
     */
    public int getLevels()
    {
        return levels;
    }

    /**
     * Get what the panel says of the row.
     * 
     * @return The text, {@code null} for nothing.
     */
    public String getHint()
    {
        return hint == null ? null : hint.get();
    }

    /**
     * Tell if the row has a value or a bar at its right: else it is centred.
     * 
     * @return {@code true} if it has one.
     */
    public boolean hasValue()
    {
        return value != null || bar != null;
    }

    /**
     * Tell if left and right change the row.
     * 
     * @return {@code true} if it has a change.
     */
    public boolean hasChange()
    {
        return change != null;
    }

    /**
     * Tell if the row is shown.
     * 
     * @return {@code true} if it takes a place in the panel.
     */
    public boolean isShown()
    {
        return shown.getAsBoolean();
    }

    /**
     * Tell if the row is enabled.
     * 
     * @return {@code true} if it is drawn in its colours, {@code false} darker.
     */
    public boolean isEnabled()
    {
        return enabled.getAsBoolean();
    }

    /**
     * Tell if the row can take the cursor: a row with an action or a change, enabled, or not enabled with a hint that
     * says why (it then does nothing).
     * 
     * @return {@code true} if the cursor can go on it.
     */
    public boolean isChoice()
    {
        return (activate != null || change != null) && (hint != null || isEnabled());
    }

    /**
     * Tell if the row takes the digits typed.
     * 
     * @return {@code true} if it does.
     */
    public boolean isTyped()
    {
        return digit != null && isEnabled();
    }

    /**
     * Type a digit.
     * 
     * @param typed The digit, or {@link MenuInput#ERASE}.
     */
    void type(int typed)
    {
        digit.accept(typed);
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
     * @return {@code true} if the row has a change and is enabled.
     */
    boolean change(int direction)
    {
        final boolean changed = change != null && isEnabled();
        if (changed)
        {
            change.accept(direction);
        }
        return changed;
    }

    /**
     * Do the action of the confirmation, else change the value to its next one.
     * 
     * @return {@code true} if the row did something.
     */
    boolean activate()
    {
        final boolean acted = activate != null && isEnabled();
        if (acted)
        {
            activate.run();
        }
        return acted || change(1);
    }
}
