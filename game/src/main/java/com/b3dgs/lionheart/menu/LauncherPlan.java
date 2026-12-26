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

/**
 * The places of the rows of a panel of the launcher menu, in the font the box holds them in
 * ({@link LauncherLayout#plan}): the heading, the rows one under the other, the actions under them, the column of their
 * texts and the column of their values, the line of what the panel says of a row, the marks of the rows hidden above
 * and below when the rows scroll, and what the pointer is on.
 * 
 * <p>
 * The sizes around the rows and the marks are choices of the remake, no spec of the original gives them.
 * </p>
 */
public final class LauncherPlan
{
    /** Slot of the pointer when it is on no row. */
    public static final int NO_SLOT = -1;
    /** Slot of the pointer on the mark of the rows hidden above. */
    public static final int SLOT_ABOVE = -2;
    /** Slot of the pointer on the mark of the rows hidden below. */
    public static final int SLOT_BELOW = -3;
    /** Room around a row where the pointer still chooses it, pixels. */
    private static final int REACH = 8;
    /** Lines from the top of the first row up to the mark of the rows hidden above. */
    private static final int MARK_ABOVE = 9;
    /** Height of the marks of the hidden rows, where the pointer reaches them, pixels. */
    private static final int MARK_HEIGHT = 8;
    /** Half the width of the marks of the hidden rows, where the pointer reaches them, pixels. */
    private static final int MARK_REACH = 24;

    /** {@code true} when the rows are drawn in the large font. */
    private final boolean large;
    /** The columns. */
    private final Columns columns;
    /** The lines. */
    private final Lines lines;

    /**
     * Create the places.
     * 
     * @param large {@code true} when the rows are drawn in the large font, {@code false} in the small one.
     * @param columns The columns.
     * @param lines The lines.
     */
    LauncherPlan(boolean large, Columns columns, Lines lines)
    {
        super();

        this.large = large;
        this.columns = columns;
        this.lines = lines;
    }

    /**
     * Tell the font of the rows.
     * 
     * @return {@code true} for the large font, {@code false} for the small one.
     */
    public boolean isLarge()
    {
        return large;
    }

    /**
     * Get the lines of a text of the font of the rows.
     * 
     * @return The height of a text, pixels.
     */
    public int getTextLines()
    {
        return large ? LauncherLayout.LARGE_LINES : LauncherLayout.LINES;
    }

    /**
     * Get the room of a value.
     * 
     * @return The widest a value is between its arrows, pixels.
     */
    public int getValueWidth()
    {
        return columns.room();
    }

    /**
     * Get the width of the two columns together, from the texts of the rows to the right arrow of a value.
     * 
     * @return The width, pixels.
     */
    public int getBlock()
    {
        return columns.block();
    }

    /**
     * Get the middle of the texts.
     * 
     * @return The place, pixels of the frame.
     */
    public int getCenterX()
    {
        return columns.center();
    }

    /**
     * Get the top of the heading.
     * 
     * @return The place, pixels of the frame.
     */
    public int getHeadingY()
    {
        return lines.heading();
    }

    /**
     * Get the top of the text of what the panel says of the row of the cursor, in the small font.
     * 
     * @return The place, pixels of the frame.
     */
    public int getHintY()
    {
        return lines.hint();
    }

    /**
     * Get the number of rows shown at most, actions included.
     * 
     * @return The number of rows.
     */
    public int getRows()
    {
        return lines.rows();
    }

    /**
     * Get the lines from a row to the next.
     * 
     * @return The lines, pixels of the frame.
     */
    int getPitch()
    {
        return lines.pitch();
    }

    /**
     * Get the top of a row.
     * 
     * @param slot The place of the row among those shown, from 0.
     * @return The place, pixels of the frame.
     */
    public int getRowY(int slot)
    {
        final LauncherPlan.Groups groups = lines.groups();
        return slot < groups.count() || groups.scrolled() ? groups.first() + slot * lines.pitch()
                                                          : groups.actions() + (slot - groups.count()) * lines.pitch();
    }

    /**
     * Get the left of the text of a row that has a value.
     * 
     * @return The place, pixels of the frame.
     */
    public int getLabelX()
    {
        return columns.label();
    }

    /**
     * Get the left of the value of a row: the place of its left arrow.
     * 
     * @return The place, pixels of the frame.
     */
    public int getValueX()
    {
        return columns.value();
    }

    /**
     * Get the left of the text of the value of a row, after its left arrow.
     * 
     * @return The place, pixels of the frame.
     */
    public int getValueTextX()
    {
        return columns.value() + columns.arrow();
    }

    /**
     * Get the room from the right end of a value to its right arrow.
     * 
     * @return The room, pixels.
     */
    public int getArrowGap()
    {
        return columns.arrow() / 2;
    }

    /**
     * Get the top of the mark of the rows hidden above the first one shown.
     * 
     * @return The place, pixels of the frame.
     */
    public int getAboveY()
    {
        return getRowY(0) - MARK_ABOVE;
    }

    /**
     * Get the top of the mark of the rows hidden below the last one shown.
     * 
     * @return The place, pixels of the frame.
     */
    public int getBelowY()
    {
        return getRowY(lines.rows()) - 2;
    }

    /**
     * Find what the pointer is on.
     * 
     * @param x The horizontal place of the pointer, pixels of the frame.
     * @param y The vertical place of the pointer, pixels of the frame.
     * @return The place of the row among those shown, from 0; {@link #SLOT_ABOVE} or {@link #SLOT_BELOW} on a mark of
     *         the hidden rows; {@link #NO_SLOT} elsewhere.
     */
    public int getSlotAt(double x, double y)
    {
        final int slot;
        final boolean scrolled = lines.groups().scrolled();
        if (scrolled && isMark(x, y, getAboveY() - 1))
        {
            slot = SLOT_ABOVE;
        }
        else if (scrolled && isMark(x, y, getBelowY()))
        {
            slot = SLOT_BELOW;
        }
        else
        {
            slot = getRowAt(x, y);
        }
        return slot;
    }

    /**
     * Tell if the pointer is on a mark of the hidden rows.
     * 
     * @param x The horizontal place of the pointer, pixels of the frame.
     * @param y The vertical place of the pointer, pixels of the frame.
     * @param mark The top of the place of the mark, pixels of the frame.
     * @return {@code true} on the mark.
     */
    private boolean isMark(double x, double y, int mark)
    {
        return Math.abs(x - columns.center()) < MARK_REACH && y >= mark && y < mark + MARK_HEIGHT;
    }

    /**
     * Find the row the pointer is on.
     * 
     * @param x The horizontal place of the pointer, pixels of the frame.
     * @param y The vertical place of the pointer, pixels of the frame.
     * @return The place of the row among those shown, from 0, {@link #NO_SLOT} if the pointer is on none.
     */
    private int getRowAt(double x, double y)
    {
        final LauncherPlan.Groups groups = lines.groups();
        final double reach = Math.max((double) columns.center() - columns.label(), columns.span() / 2.0) + REACH;
        final double row = Math.floor((y - groups.first()) / lines.pitch());
        final double action = Math.floor((y - groups.actions()) / lines.pitch()) + groups.count();
        final int slot;
        if (Math.abs(x - columns.center()) >= reach)
        {
            slot = NO_SLOT;
        }
        else if (row >= 0 && row < groups.count())
        {
            slot = (int) row;
        }
        else if (!groups.scrolled() && action >= groups.count() && action < lines.rows())
        {
            slot = (int) action;
        }
        else
        {
            slot = NO_SLOT;
        }
        return slot;
    }

    /**
     * Tell if the pointer is on the left arrow of the value of a row, where a click gives the value before.
     * 
     * @param x The horizontal place of the pointer, pixels of the frame.
     * @return {@code true} on the left arrow, {@code false} elsewhere, where a click gives the next value.
     */
    public boolean isDecrease(double x)
    {
        return x >= getValueX() - REACH && x < getValueTextX();
    }

    /**
     * The columns of the rows.
     * 
     * @param center The middle of the texts, pixels of the frame.
     * @param label The left of the texts of the rows that have a value.
     * @param value The left of the values: the place of their left arrow.
     * @param arrow The room from the left arrow of a value to its text, pixels.
     * @param room The widest a value is between its arrows, pixels.
     * @param block The width of the two columns together, from the texts to the right arrow of a value, pixels.
     * @param span The width of the widest row, where the pointer chooses a row, pixels.
     */
    record Columns(int center, int label, int value, int arrow, int room, int block, int span)
    {
        // Record
    }

    /**
     * The lines of a panel.
     * 
     * @param heading The top of the heading, pixels of the frame.
     * @param hint The top of what the panel says of a row, pixels of the frame.
     * @param pitch The lines from a row to the next.
     * @param rows The number of rows shown at most, actions included.
     * @param groups The places of the rows and of the actions.
     */
    record Lines(int heading, int hint, int pitch, int rows, Groups groups)
    {
        // Record
    }

    /**
     * The places of the rows and of the actions.
     * 
     * @param first The top of the first row, pixels of the frame.
     * @param count The number of rows before the first action.
     * @param actions The top of the first action, pixels of the frame.
     * @param scrolled {@code true} when the actions follow the rows in one list, of which some are hidden.
     */
    record Groups(int first, int count, int actions, boolean scrolled)
    {
        // Record
    }
}
