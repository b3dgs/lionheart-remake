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
package com.b3dgs.lionheart.view;

/**
 * The three views of the game (requirements V1 and V2): the size of the logical frame of each, at a size of the
 * screen. The frame is chosen once, when the platform is created; the engine then fits it to the window at any size,
 * with black borders ({@link ViewSize#present(int, int)}).
 */
public enum ViewMode
{
    /** The picture of the original: 280 x 208 (docs/reference/specs/camera-display.md, "Size of the picture"). */
    ORIGINAL(208, 280, 280),
    /** Base: 320 x 240. */
    BASE(240, 320, 320),
    /**
     * Wide: 240 high and as wide as the screen, up to 426 (16:9), then black borders on the sides. Never narrower than
     * the base view: on a screen narrower than 4:3, black borders above and below.
     */
    WIDE(240, 320, 426);

    /** Height of the frame, in pixels. */
    private final int height;
    /** Smallest width of the frame, in pixels. */
    private final int minWidth;
    /** Largest width of the frame, in pixels. */
    private final int maxWidth;

    /**
     * Create a view.
     * 
     * @param height The height of the frame, in pixels.
     * @param minWidth The smallest width of the frame, in pixels.
     * @param maxWidth The largest width of the frame, in pixels.
     */
    ViewMode(int height, int minWidth, int maxWidth)
    {
        this.height = height;
        this.minWidth = minWidth;
        this.maxWidth = maxWidth;
    }

    /**
     * Get the logical frame of the view for a screen: its height, and the width of the proportion of the screen,
     * rounded down, kept between the limits of the view.
     * 
     * @param screenWidth The width of the screen or the window, in device pixels.
     * @param screenHeight The height of the screen or the window, in device pixels.
     * @return The size of the frame, in pixels.
     * @throws IllegalArgumentException If a size is not positive.
     */
    public ViewSize size(int screenWidth, int screenHeight)
    {
        if (screenWidth < 1 || screenHeight < 1)
        {
            throw new IllegalArgumentException("Screen of " + screenWidth + " x " + screenHeight);
        }
        final long proportional = (long) height * screenWidth / screenHeight;
        final int width = Math.clamp(proportional, minWidth, Math.max(minWidth, maxWidth));
        return new ViewSize(width, height);
    }

    /**
     * Get the height of the frame.
     * 
     * @return The height in pixels.
     */
    public int getHeight()
    {
        return height;
    }

    /**
     * Get the smallest width of the frame.
     * 
     * @return The width in pixels.
     */
    public int getMinWidth()
    {
        return minWidth;
    }

    /**
     * Get the largest width of the frame.
     * 
     * @return The width in pixels.
     */
    public int getMaxWidth()
    {
        return maxWidth;
    }
}
