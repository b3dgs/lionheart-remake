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

/**
 * A line of ground drawn in the editor (batch F6): a polyline of points on the edges of the cells, each point a column
 * and the height of the ground there in cells, the segments flat or sloped. The heights along a segment must fall on
 * half cells at each column edge, the step of the gentle slopes of the original.
 * 
 * @param points The points, from the left, at least two, their columns increasing.
 */
public record Line(List<Point> points)
{
    /** Half cells per cell. */
    static final int HALVES = 2;

    /**
     * Create a line.
     * 
     * @param points The points, from the left, at least two, their columns increasing.
     * @throws IllegalArgumentException If there are less than two points, a column does not increase or a height does
     *             not fall on a half cell at a column edge.
     */
    public Line
    {
        points = List.copyOf(points);
        if (points.size() < 2)
        {
            throw new IllegalArgumentException("A line needs two points");
        }
        for (int i = 1; i < points.size(); i++)
        {
            final Point from = points.get(i - 1);
            final Point to = points.get(i);
            final int width = to.tx() - from.tx();
            if (width <= 0)
            {
                throw new IllegalArgumentException("Columns must increase: " + List.of(from, to));
            }
            if (HALVES * (to.height() - from.height()) % width != 0)
            {
                throw new IllegalArgumentException("Heights must fall on half cells: " + List.of(from, to));
            }
        }
    }

    /**
     * Create a line from its points.
     * 
     * @param points The points, column then height, in pairs.
     * @return The line.
     * @throws IllegalArgumentException If the count is odd or the line is invalid.
     */
    public static Line of(int... points)
    {
        if (points.length % 2 != 0)
        {
            throw new IllegalArgumentException("Points go in pairs");
        }
        final List<Point> list = new ArrayList<>();
        for (int i = 0; i < points.length; i += 2)
        {
            list.add(new Point(points[i], points[i + 1]));
        }
        return new Line(list);
    }

    /**
     * Get the heights of the line at the edges of its columns, in half cells.
     * 
     * @return The heights, from the left edge of the first column to the right edge of the last.
     */
    int[] edges()
    {
        final int first = points.get(0).tx();
        final int last = points.get(points.size() - 1).tx();
        final int[] edges = new int[last - first + 1];
        for (int i = 1; i < points.size(); i++)
        {
            final Point from = points.get(i - 1);
            final Point to = points.get(i);
            final int width = to.tx() - from.tx();
            final int step = HALVES * (to.height() - from.height()) / width;
            for (int tx = from.tx(); tx <= to.tx(); tx++)
            {
                edges[tx - first] = HALVES * from.height() + step * (tx - from.tx());
            }
        }
        return edges;
    }

    /**
     * Get the first column of the line.
     * 
     * @return The column.
     */
    int first()
    {
        return points.get(0).tx();
    }

    /**
     * A point of a line.
     * 
     * @param tx The column of its edge: the line starts at the left edge of this column.
     * @param height The height of the ground in cells from the bottom of the map: a floor in the row
     *            {@code height - 1}.
     */
    public record Point(int tx, int height)
    {
        // Value.
    }
}
