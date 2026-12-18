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
package com.b3dgs.lionheart.convert.level;

import java.util.ArrayList;
import java.util.List;

/**
 * The collision of a ground byte of the original in the form of the engine (docs/reference/specs/collisions.md,
 * "Height of the ground"): a slope with the heights of its surface, or the solid sides of the cell.
 * 
 * <p>
 * Walls: the bit 2, a wall on the right side of the cell, blocks a hero moving left, so it is the solid side
 * {@code right}; the bit 3 is {@code left}; the bit 5, a ground, is {@code top}; the bit 4, a ceiling, is
 * {@code bottom}. A slope is the line between its heights at the left and the right of the cell, fractions of a cell
 * from the bottom: the heights of the table, pixels from the top, counted {@code 1 - h / 16}. A slope of 60 degrees
 * is the steep slope of the engine, two cells for one: its bit 5 tells the cell holding the top of the ramp
 * ({@code 1} to {@code -1}) or the one under it ({@code 2} to {@code 0}); the second ramp that the original has in
 * the other half of a cell is not kept.
 * 
 * @param slope {@code true} for a slope.
 * @param left The height of the surface at the left of the cell, for a slope.
 * @param right The height of the surface at the right of the cell, for a slope.
 * @param sides The solid sides, a mask of {@link #SIDE_LEFT}, {@link #SIDE_RIGHT}, {@link #TOP}, {@link #BOTTOM}.
 */
public record Ground(boolean slope, double left, double right, int sides)
{
    /** Solid side on the left. */
    public static final int SIDE_LEFT = 1;
    /** Solid side on the right. */
    public static final int SIDE_RIGHT = 2;
    /** Solid side on the top. */
    public static final int TOP = 4;
    /** Solid side on the bottom. */
    public static final int BOTTOM = 8;
    /** Names of the sides in a tileset file, by bit. */
    private static final String[] NAMES = {"left", "right", "top", "bottom"};
    /** Pixels of a cell. */
    private static final double CELL = 16.0;
    /** Mask of the slope in a ground byte. */
    private static final int SLOPE_MASK = 3;
    /** Wall on the right side of the cell. */
    private static final int WALL_RIGHT = 4;
    /** Wall on the left side of the cell, or a slope down to the left. */
    private static final int BIT_LEFT = 8;
    /** Ceiling. */
    private static final int CEILING = 16;
    /** Ground, or the half of a slope. */
    private static final int HALF = 32;
    /** Slope of 30 degrees. */
    private static final int SLOPE_30 = 1;
    /** Slope of 45 degrees. */
    private static final int SLOPE_45 = 2;
    /** Half a cell in pixels. */
    private static final int EIGHT = 8;

    /**
     * Decode a ground byte.
     * 
     * @param ground The ground byte.
     * @return The collision.
     */
    public static Ground decode(int ground)
    {
        final int kind = ground & SLOPE_MASK;
        final boolean toLeft = (ground & BIT_LEFT) != 0;
        final boolean half = (ground & HALF) != 0;
        final int ceiling = (ground & CEILING) != 0 ? BOTTOM : 0;
        final Ground result;
        if (kind == 0)
        {
            result = new Ground(false, 0.0, 0.0, sides(ground, toLeft, half, ceiling));
        }
        else
        {
            final double first = first(kind, half);
            final double last = first + span(kind);
            final double a = 1.0 - first / CELL;
            final double b = 1.0 - last / CELL;
            result = new Ground(true, toLeft ? b : a, toLeft ? a : b, ceiling);
        }
        return result;
    }

    /**
     * Get the solid sides of a flat cell.
     * 
     * @param ground The ground byte.
     * @param toLeft {@code true} if the left bit is set.
     * @param half {@code true} if the half bit is set.
     * @param ceiling The ceiling side, or 0.
     * @return The solid sides mask.
     */
    private static int sides(int ground, boolean toLeft, boolean half, int ceiling)
    {
        int sides = ceiling;
        if (half)
        {
            sides |= TOP;
        }
        if ((ground & WALL_RIGHT) != 0)
        {
            sides |= SIDE_RIGHT;
        }
        if (toLeft)
        {
            sides |= SIDE_LEFT;
        }
        return sides;
    }

    /**
     * Get the start height of a slope.
     * 
     * @param kind The slope kind.
     * @param half {@code true} for the half bit.
     * @return The height in pixels from the bottom.
     */
    private static double first(int kind, boolean half)
    {
        final double first;
        if (kind == SLOPE_30)
        {
            first = half ? 0 : EIGHT;
        }
        else if (kind == SLOPE_45)
        {
            first = half ? EIGHT : 0;
        }
        else
        {
            first = half ? 0 : -CELL;
        }
        return first;
    }

    /**
     * Get the height covered by a slope in a cell.
     * 
     * @param kind The slope kind.
     * @return The height in pixels.
     */
    private static double span(int kind)
    {
        final double span;
        if (kind == SLOPE_30)
        {
            span = EIGHT;
        }
        else if (kind == SLOPE_45)
        {
            span = CELL;
        }
        else
        {
            span = 2 * CELL;
        }
        return span;
    }

    /**
     * Check if the cell has a floor to stand on: a slope or a solid top.
     * 
     * @return {@code true} if it has.
     */
    public boolean hasFloor()
    {
        return slope || (sides & TOP) != 0;
    }

    /**
     * Get the names of the sides in a tileset file.
     * 
     * @return The names, in the order left, right, top, bottom.
     */
    public List<String> sideNames()
    {
        final List<String> names = new ArrayList<>();
        for (int i = 0; i < NAMES.length; i++)
        {
            if ((sides & 1 << i) != 0)
            {
                names.add(NAMES[i]);
            }
        }
        return names;
    }

    /**
     * Check if the cell has no collision at all.
     * 
     * @return {@code true} if it is not a slope and has no solid side.
     */
    public boolean isEmpty()
    {
        return !slope && sides == 0;
    }
}
