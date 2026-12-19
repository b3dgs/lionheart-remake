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

import java.util.Arrays;
import java.util.Objects;

/**
 * An area filled: the values of the whole layer before and after, {@code tile * 8 + orientation}, rows from the
 * bottom.
 * 
 * @param area The area.
 * @param width The width of the layer.
 * @param height The height of the layer.
 * @param before The values before.
 * @param after The values after.
 * @param reported The cells reported, where nothing fits.
 * @param reportedCount The count of the cells reported.
 * @param unfilled The cells reported whose class has no value at all.
 */
public record FilledArea(BrushMeasure.Area area,
                     int width,
                     int height,
                     int[] before,
                     int[] after,
                     boolean[] reported,
                     int reportedCount,
                     int unfilled)
{
    @Override
    public boolean equals(Object object)
    {
        return object instanceof FilledArea(BrushMeasure.Area otherArea,
                                        int otherWidth,
                                        int otherHeight,
                                        int[] otherBefore,
                                        int[] otherAfter,
                                        boolean[] otherReported,
                                        int otherCount,
                                        int otherUnfilled)
               && area.equals(otherArea)
               && width == otherWidth
               && height == otherHeight
               && reportedCount == otherCount
               && unfilled == otherUnfilled
               && Arrays.equals(before, otherBefore)
               && Arrays.equals(after, otherAfter)
               && Arrays.equals(reported, otherReported);
    }

    @Override
    public int hashCode()
    {
        return Objects.hash(area, width, height, reportedCount, unfilled)
               + 31 * (Arrays.hashCode(before) + 31 * (Arrays.hashCode(after) + 31 * Arrays.hashCode(reported)));
    }

    @Override
    public String toString()
    {
        return "FilledArea[area=" + area
               + ", width=" + width
               + ", height=" + height
               + ", before=" + Arrays.toString(before)
               + ", after=" + Arrays.toString(after)
               + ", reported=" + Arrays.toString(reported)
               + ", reportedCount=" + reportedCount
               + ", unfilled=" + unfilled + "]";
    }

    /**
     * Count the cells of the area whose value is the one before.
     * 
     * @return The count.
     */
    int same()
    {
        int same = 0;
        for (int ty = area.ty(); ty < area.ty() + BrushMeasure.AREA_HEIGHT; ty++)
        {
            for (int tx = area.tx(); tx < area.tx() + BrushMeasure.AREA_WIDTH; tx++)
            {
                if (before[ty * width + tx] == after[ty * width + tx])
                {
                    same++;
                }
            }
        }
        return same;
    }
}
