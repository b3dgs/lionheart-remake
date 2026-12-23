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

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.edit.level.LevelEdits;
import com.b3dgs.lionengine.tilemap.TileClasses;
import com.b3dgs.lionengine.tilemap.TileMap;

/**
 * A line drawn by the line tool ({@link LineBrush}, batch F6): the grid after, the cells written, the cells reported
 * and the cells joined by edges only (batch F9).
 */
public final class LineDrawn
{
    /** The values after. */
    private final LineGrid after;
    /** The cells written. */
    private final boolean[] written;
    /** The cells reported. */
    private final boolean[] reported;
    /** The cells joined by edges only. */
    private final boolean[] joined;
    /** The counts of the cells. */
    private final Counts counts;

    /**
     * Create the line drawn.
     * 
     * @param after The values after.
     * @param written The cells written, kept.
     * @param reported The cells reported, kept.
     * @param joined The cells joined by edges only, kept.
     * @param counts The counts of the cells.
     */
    LineDrawn(LineGrid after, boolean[] written, boolean[] reported, boolean[] joined, Counts counts)
    {
        this.after = after;
        this.written = written;
        this.reported = reported;
        this.joined = joined;
        this.counts = counts;
    }

    /**
     * Get the values after.
     * 
     * @return The grid after.
     */
    public LineGrid getAfter()
    {
        return after;
    }

    /**
     * Tell if a cell was written.
     * 
     * @param tx The column.
     * @param ty The row.
     * @return {@code true} if written.
     */
    public boolean isWritten(int tx, int ty)
    {
        return written[ty * after.width() + tx];
    }

    /**
     * Tell if a cell is reported.
     * 
     * @param tx The column.
     * @param ty The row.
     * @return {@code true} if reported.
     */
    public boolean isReported(int tx, int ty)
    {
        return reported[ty * after.width() + tx];
    }

    /**
     * Tell if a drawn cell is joined by edges only: its four pairs fit, at least one not seen but accepted by the
     * edges of its tiles (batch F9).
     * 
     * @param tx The column.
     * @param ty The row.
     * @return {@code true} if joined by edges only.
     */
    public boolean isJoinedByEdges(int tx, int ty)
    {
        return joined[ty * after.width() + tx];
    }

    /**
     * Get the count of the drawn cells.
     * 
     * @return The count.
     */
    public int getDrawn()
    {
        return counts.drawn();
    }

    /**
     * Get the count of the drawn cells reported.
     * 
     * @return The count.
     */
    public int getReported()
    {
        return counts.reported();
    }

    /**
     * Get the count of the drawn cells joined by edges only (batch F9).
     * 
     * @return The count, {@code 0} for a set judged by the pairs seen only.
     */
    public int getJoinedByEdges()
    {
        return counts.joined();
    }

    /**
     * Get the cells written, as the edits of a tile layer.
     * 
     * @return The cells, rows from the bottom then columns.
     */
    public List<LevelEdits.Cell> cells()
    {
        final List<LevelEdits.Cell> cells = new ArrayList<>();
        for (int index = 0; index < after.width() * after.height(); index++)
        {
            if (written[index])
            {
                cells.add(cell(index % after.width(), index / after.width()));
            }
        }
        return cells;
    }

    /**
     * Get the edit of a cell after.
     * 
     * @param tx The column.
     * @param ty The row.
     * @return The edit.
     */
    private LevelEdits.Cell cell(int tx, int ty)
    {
        final int value = after.get(tx, ty);
        if (value == TileClasses.EMPTY_VALUE)
        {
            return new LevelEdits.Cell(tx, ty, TileMap.EMPTY, 0);
        }
        return new LevelEdits.Cell(tx, ty, TileClasses.tileOf(value), TileClasses.orientationOf(value));
    }

    /**
     * The counts of the cells of a line drawn.
     * 
     * @param drawn The drawn cells.
     * @param reported The drawn cells reported.
     * @param joined The drawn cells joined by edges only.
     */
    record Counts(int drawn, int reported, int joined)
    {
        // Value.
    }
}
