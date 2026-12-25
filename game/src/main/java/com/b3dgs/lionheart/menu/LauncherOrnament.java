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

/**
 * An ornament of the box of the launcher menu ({@link LauncherLayout}): its pixels in the larger frame picture, which
 * holds each of them as it is drawn, and its place on the box.
 * 
 * <p>
 * The places are choices of the remake (docs/remake/launcher.md, "Constants and tables").
 * </p>
 */
public enum LauncherOrnament
{
    /** The corner at the left of the top edge. */
    TOP_LEFT(16, 21, 95, 48, -1, -1),
    /** The corner at the right of the top edge. */
    TOP_RIGHT(188, 21, 95, 48, 1, -1),
    /** The corner at the left of the bottom edge. */
    BOTTOM_LEFT(16, 136, 95, 48, -1, 1),
    /** The corner at the right of the bottom edge. */
    BOTTOM_RIGHT(188, 136, 95, 48, 1, 1),
    /** The crown in the middle of the top edge. */
    TOP(112, 0, 75, 41, 0, -1),
    /** The crown in the middle of the bottom edge. */
    BOTTOM(112, 159, 75, 41, 0, 1),
    /** The ornament in the middle of the left edge. */
    LEFT(0, 77, 24, 51, -1, 0),
    /** The ornament in the middle of the right edge. */
    RIGHT(273, 77, 24, 51, 1, 0);

    /** Top of the corners under the top of the box, and over its bottom. */
    public static final int CORNER_Y = 21;

    /** Left of its pixels in the picture. */
    private final int x;
    /** Top of its pixels in the picture. */
    private final int y;
    /** Width of its pixels. */
    private final int width;
    /** Height of its pixels. */
    private final int height;
    /** Its side of the box: -1 left, 0 middle, 1 right. */
    private final int side;
    /** Its level of the box: -1 top, 0 middle, 1 bottom. */
    private final int level;

    /**
     * Create an ornament.
     * 
     * @param x The left of its pixels in the picture.
     * @param y The top of its pixels in the picture.
     * @param width The width of its pixels.
     * @param height The height of its pixels.
     * @param side Its side of the box: -1 left, 0 middle, 1 right.
     * @param level Its level of the box: -1 top, 0 middle, 1 bottom.
     */
    LauncherOrnament(int x, int y, int width, int height, int side, int level)
    {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.side = side;
        this.level = level;
    }

    /**
     * Get the left of its pixels in the picture.
     * 
     * @return The column.
     */
    public int getPictureX()
    {
        return x;
    }

    /**
     * Get the top of its pixels in the picture.
     * 
     * @return The row.
     */
    public int getPictureY()
    {
        return y;
    }

    /**
     * Get the width of its pixels.
     * 
     * @return The width.
     */
    public int getWidth()
    {
        return width;
    }

    /**
     * Get the height of its pixels.
     * 
     * @return The height.
     */
    public int getHeight()
    {
        return height;
    }

    /**
     * Get its left in a box.
     * 
     * @param left The left of the box.
     * @param boxWidth The width of the box.
     * @return The place: at the left, in the middle or at the right of the box.
     */
    public int getX(int left, int boxWidth)
    {
        return left + (side + 1) * (boxWidth - width) / 2;
    }

    /**
     * Get its top in a box.
     * 
     * @param top The top of the box.
     * @param boxHeight The height of the box.
     * @return The place: a corner {@value #CORNER_Y} lines under the top or over the bottom of the box, a crown on
     *         its top or its bottom, the ornament of a side in its middle.
     */
    public int getY(int top, int boxHeight)
    {
        final int offset = side == 0 ? 0 : CORNER_Y;
        return top + (level + 1) * (boxHeight - height) / 2 - level * offset;
    }
}
