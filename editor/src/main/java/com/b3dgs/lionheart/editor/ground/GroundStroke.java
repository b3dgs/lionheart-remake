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
package com.b3dgs.lionheart.editor.ground;

/**
 * A stroke of the brush, from a side of a column to another one.
 * 
 * @param fromX The side where it starts, cells from the left of the map.
 * @param fromY The height where it starts, half tiles from the bottom of the map.
 * @param toX The side where it ends.
 * @param toY The height where it ends.
 */
public record GroundStroke(int fromX, int fromY, int toX, int toY)
{
    /**
     * Get the first column.
     * 
     * @return The column at the left.
     */
    int left()
    {
        return Math.min(fromX, toX);
    }

    /**
     * Get the number of columns.
     * 
     * @return The number of columns, 0 for a click.
     */
    int width()
    {
        return Math.abs(toX - fromX);
    }

    /**
     * Get the heights of the sides of the columns, from the left: a floor, a slope in the middle, a floor.
     * 
     * @param slope The half tiles a column of the slope takes, 0 for a floor at the height
     *            where the stroke starts. The height where the stroke ends is the
     *            nearest one these slopes reach.
     * @return The heights, one more than the columns.
     */
    int[] heights(int slope)
    {
        final int width = width();
        final int wanted = slope == 0 ? 0 : (int) Math.round((toY - fromY) / (double) slope);
        final int steps = Math.clamp(wanted, -width, width);
        final int before = (width - Math.abs(steps)) / 2;
        final int[] heights = new int[width + 1];
        for (int i = 0; i <= width; i++)
        {
            final int done = Math.clamp(i - (long) before, 0, Math.abs(steps));
            final int height = fromY + slope * Integer.signum(steps) * done;
            heights[toX < fromX ? width - i : i] = height;
        }
        return heights;
    }
}
