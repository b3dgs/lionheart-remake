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
package com.b3dgs.lionheart.panel;

import com.b3dgs.lionengine.render.Viewport;

/**
 * The places of buttons of one size in columns and rows over a view, in the pixels of the view: where they are drawn
 * ({@link GridView}) and what a click or a tap finds.
 * 
 * @param left The left of the first button.
 * @param top The top of the first button.
 * @param width The width of a button.
 * @param height The height of a button.
 * @param columns The number of columns.
 * @param rows The number of rows.
 */
public record GridLayout(int left, int top, int width, int height, int columns, int rows)
{
    /** Pixels between two buttons. */
    public static final int GAP = 4;
    /** Pixels between the buttons and the sides of the view. */
    public static final int MARGIN = 6;
    /** No button. */
    public static final int NONE = -1;

    /**
     * Create the layout of buttons that fill a view.
     * 
     * @param view The view.
     * @param columns The number of columns.
     * @param rows The number of rows.
     * @return The layout.
     */
    public static GridLayout fill(Viewport view, int columns, int rows)
    {
        return new GridLayout(view.x() + MARGIN,
                              view.y() + MARGIN,
                              (view.width() - 2 * MARGIN - (columns - 1) * GAP) / columns,
                              (view.height() - 2 * MARGIN - (rows - 1) * GAP) / rows,
                              columns,
                              rows);
    }

    /**
     * Create the layout of one button in the middle of a view.
     * 
     * @param view The view.
     * @param width The width of the button.
     * @param height The height of the button.
     * @return The layout.
     */
    public static GridLayout middle(Viewport view, int width, int height)
    {
        return new GridLayout(view.x() + (view.width() - width) / 2,
                              view.y() + (view.height() - height) / 2,
                              width,
                              height,
                              1,
                              1);
    }

    /**
     * Get the left of a button.
     * 
     * @param cell The index of the button, by row then by column.
     * @return The left, pixels.
     */
    public int getX(int cell)
    {
        return left + cell % columns * (width + GAP);
    }

    /**
     * Get the top of a button.
     * 
     * @param cell The index of the button, by row then by column.
     * @return The top, pixels.
     */
    public int getY(int cell)
    {
        return top + cell / columns * (height + GAP);
    }

    /**
     * Find the button under a point.
     * 
     * @param x The horizontal place, pixels.
     * @param y The vertical place, pixels.
     * @return The index of the button, {@link #NONE} for none.
     */
    public int find(double x, double y)
    {
        for (int cell = 0; cell < columns * rows; cell++)
        {
            final double dx = x - getX(cell);
            final double dy = y - getY(cell);
            if (dx >= 0 && dx < width && dy >= 0 && dy < height)
            {
                return cell;
            }
        }
        return NONE;
    }
}
