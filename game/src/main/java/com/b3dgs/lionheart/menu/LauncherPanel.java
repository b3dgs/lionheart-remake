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
 * A panel of the launcher menu: its heading and its rows, in the order of the cursor. The first panel shows the logo
 * in place of its heading. A panel is a list: the screen places its rows and scrolls them when they are more than it
 * shows, so a new option is a new row ({@link LauncherPanels}).
 * 
 * @param heading The heading.
 * @param rows The rows, in the order of the cursor.
 * @param logo {@code true} if the logo is drawn in place of the heading where the frame has room for it.
 */
public record LauncherPanel(Supplier<String> heading, List<LauncherRow> rows, boolean logo)
{
    /**
     * Keep the values.
     * 
     * @param heading The heading.
     * @param rows The rows, in the order of the cursor.
     * @param logo {@code true} if the logo is drawn in place of the heading.
     */
    public LauncherPanel
    {
        rows = List.copyOf(rows);
    }

    /**
     * Create a panel under its heading.
     * 
     * @param heading The heading.
     * @param rows The rows, in the order of the cursor.
     */
    public LauncherPanel(Supplier<String> heading, List<LauncherRow> rows)
    {
        this(heading, rows, false);
    }

    /**
     * Get the rows that are shown now.
     * 
     * @return The rows that take a place, in the order of the cursor.
     */
    public List<LauncherRow> getShown()
    {
        final List<LauncherRow> shown = new ArrayList<>(rows.size());
        for (final LauncherRow row : rows)
        {
            if (row.isShown())
            {
                shown.add(row);
            }
        }
        return shown;
    }
}
