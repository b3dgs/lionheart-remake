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
import java.util.function.Supplier;

/**
 * A panel of the launcher menu: its heading, its rows and its actions, in the order of the cursor. The rows are drawn
 * in the middle of the box, the actions, which leave the panel or act on all of it, at its bottom
 * ({@link LauncherLayout}). The first panel shows the logo in place of its heading. A panel is a list: the screen
 * places its rows and scrolls them when they are more than it shows, so a new option is a new row
 * ({@link LauncherPanels}).
 * 
 * @param heading The heading.
 * @param rows The rows, in the order of the cursor.
 * @param actions The actions, under the rows, in the order of the cursor.
 * @param logo {@code true} if the logo is drawn in place of the heading where the frame has room for it.
 * @param places Number of rows the middle is for, whatever the rows and the actions shown, so that one that appears
 *            moves none of the rows; {@value #SHOWN} for the number of rows shown.
 */
public record LauncherPanel(Supplier<String> heading,
                            List<LauncherRow> rows,
                            List<LauncherRow> actions,
                            boolean logo,
                            int places)
{
    /** Number of rows the middle is for when it is the number of rows shown. */
    public static final int SHOWN = 0;

    /**
     * Keep the values.
     * 
     * @param heading The heading.
     * @param rows The rows, in the order of the cursor.
     * @param actions The actions, under the rows, in the order of the cursor.
     * @param logo {@code true} if the logo is drawn in place of the heading.
     * @param places Number of rows the middle is for, {@value #SHOWN} for the number of rows shown.
     */
    public LauncherPanel
    {
        rows = List.copyOf(rows);
        actions = List.copyOf(actions);
    }

    /**
     * Create a panel under its heading.
     * 
     * @param heading The heading.
     * @param rows The rows, in the order of the cursor.
     * @param actions The actions, under the rows, in the order of the cursor.
     */
    public LauncherPanel(Supplier<String> heading, List<LauncherRow> rows, List<LauncherRow> actions)
    {
        this(heading, rows, actions, false, SHOWN);
    }

    /**
     * Create a panel under its heading, without actions.
     * 
     * @param heading The heading.
     * @param rows The rows, in the order of the cursor.
     */
    public LauncherPanel(Supplier<String> heading, List<LauncherRow> rows)
    {
        this(heading, rows, List.of());
    }

    /**
     * Get the rows and the actions, shown or not.
     * 
     * @return The rows, then the actions, in the order of the cursor.
     */
    public List<LauncherRow> getAll()
    {
        final List<LauncherRow> all = new ArrayList<>(rows);
        all.addAll(actions);
        return all;
    }

    /**
     * Get the number of rows that are shown now, without the actions.
     * 
     * @return The number of rows.
     */
    public int countRows()
    {
        return (int) rows.stream().filter(LauncherRow::isShown).count();
    }

    /**
     * Get the rows and the actions that are shown now.
     * 
     * @return The rows, then the actions, that take a place, in the order of the cursor.
     */
    public List<LauncherRow> getShown()
    {
        return getAll().stream().filter(LauncherRow::isShown).toList();
    }
}
