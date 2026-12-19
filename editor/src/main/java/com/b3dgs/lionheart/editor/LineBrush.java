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
package com.b3dgs.lionheart.editor;

import java.util.List;
import java.util.Random;

/**
 * The line tool of the editor (batch F6): a line of ground drawn as a polyline is written with the columns of a
 * {@link LineSet}: for each column of the line, its cells from the sky above it down to the fill, the fill down to
 * the bottom of the area; at each end of the line, a column learnt as an end of that side. The columns side by side
 * form a chain: the tool chooses one column per place so that the fewest pairs are unseen, exactly, by dynamic
 * programming from the right, then draws among the best columns from the left with a seeded random source weighted by
 * the times each column was seen. The choice takes the sky of the set around the line; the cells above the columns
 * written are kept.
 * 
 * <p>
 * The cells of the columns learnt written (not the fill under them) and the surface cells of a column without any
 * column learnt (an angle the tileset has no class for, a column too deep for the area) are the drawn cells; a cell
 * written is reported when one of its four pairs in the grid after was never seen, a drawn cell of a column without
 * column learnt always.
 * </p>
 */
public final class LineBrush
{
    /**
     * Draw a line on a grid of values.
     * 
     * @param set The columns learnt.
     * @param fill The fill, one of {@link LineSet#getFills()}.
     * @param grid The values before, kept.
     * @param line The line.
     * @param bottom The bottom row of the area: the fill goes down to it.
     * @param seed The seed of the choice among the best columns.
     * @return The line drawn.
     * @throws IllegalArgumentException If the line leaves the grid on a side or the bottom is out of it.
     */
    public static LineDrawn draw(LineSet set, int fill, LineGrid grid, Line line, int bottom, long seed)
    {
        final List<LineSet.Column> columns = set.columns(line);
        if (columns.get(0).tx() < 0 || columns.get(columns.size() - 1).tx() >= grid.width())
        {
            throw new IllegalArgumentException("The line leaves the grid");
        }
        if (bottom < 0 || bottom >= grid.height())
        {
            throw new IllegalArgumentException("Bottom out of the grid: " + bottom);
        }
        return new LineSolver(set, fill, grid, columns, bottom).draw(new Random(seed));
    }

    /**
     * Create the tool.
     */
    private LineBrush()
    {
        throw new UnsupportedOperationException();
    }
}
