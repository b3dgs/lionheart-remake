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
package com.b3dgs.lionheart.view.ambience;

/**
 * A view of the ambience tests, placed by hand: its place at the start and at the end of the last step.
 */
final class PlacedView implements AmbienceView
{
    /** The left at the end of the step. */
    private int left;
    /** The left at the start of the step. */
    private int previousLeft;
    /** The top at the end of the step, y upwards. */
    private int top;
    /** The top at the start of the step, y upwards. */
    private int previousTop;
    /** The width. */
    private int width;
    /** The height. */
    private int height;

    /**
     * Create a view.
     * 
     * @param left Its left, pixels of the level.
     * @param top Its top, pixels from the bottom of the level.
     * @param width Its width.
     * @param height Its height.
     */
    PlacedView(int left, int top, int width, int height)
    {
        super();

        this.width = width;
        this.height = height;
        cut(left, top);
    }

    /**
     * Move with the play.
     * 
     * @param columns The pixels to the right.
     * @param lines The pixels upwards.
     */
    void move(int columns, int lines)
    {
        previousLeft = left;
        previousTop = top;
        left += columns;
        top += lines;
    }

    /**
     * Go elsewhere at once.
     * 
     * @param x The left.
     * @param y The top, y upwards.
     */
    void cut(int x, int y)
    {
        left = x;
        previousLeft = x;
        top = y;
        previousTop = y;
    }

    /**
     * Change the size around the same middle.
     * 
     * @param columns The columns added on each side.
     * @param lines The lines added on each side.
     */
    void grow(int columns, int lines)
    {
        width += 2 * columns;
        height += 2 * lines;
        cut(left - columns, top + lines);
    }

    @Override
    public int getPixelLeft(double alpha)
    {
        return (int) Math.round(previousLeft + (left - previousLeft) * alpha);
    }

    @Override
    public int getPixelTop(double alpha)
    {
        return (int) Math.round(previousTop + (top - previousTop) * alpha);
    }

    @Override
    public int getWidth()
    {
        return width;
    }

    @Override
    public int getHeight()
    {
        return height;
    }

    @Override
    public int getGuardLeft()
    {
        return 0;
    }

    @Override
    public int getGuardRight()
    {
        return 0;
    }
}
