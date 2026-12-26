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
 * The earthquake: a shake of the picture by a table, step by step (docs/reference/specs/camera-display.md,
 * "Earthquake"). It counts {@value #START_COUNTER} steps down and moves the picture during the first 11 of them. The
 * offsets of a step are read with the counter before it decreases. The shake moves what is drawn, never the camera the
 * logic reads.
 */
public final class Earthquake
{
    /** Value given to the counter at each start (camera-display.md, "Constants and tables"). */
    public static final int START_COUNTER = 16;
    /**
     * Horizontal offset by value of the counter, from 0 to {@value #START_COUNTER}, in pixels (camera-display.md,
     * "Earthquake").
     */
    private static final int[] X =
    {
        0, 0, 0, 0, 0, 0, -2, -2, 2, 2, -1, -1, 1, 1, -2, -2, 2
    };
    /**
     * Vertical offset by value of the counter, from 0 to {@value #START_COUNTER}, in pixels, Y down (camera-display.md,
     * "Earthquake").
     */
    private static final int[] Y =
    {
        0, 0, 0, 0, 0, 0, -1, -1, 1, 1, -2, -2, 2, 2, -3, -3, 3
    };

    /** Steps left. */
    private int counter;
    /** Horizontal offset of the last step, in pixels. */
    private int offsetX;
    /** Vertical offset of the last step, in pixels, Y down. */
    private int offsetY;

    /**
     * Create a still earthquake.
     */
    public Earthquake()
    {
        super();
    }

    /**
     * Start the earthquake, or start it again from the beginning.
     */
    public void start()
    {
        counter = START_COUNTER;
    }

    /**
     * Move the earthquake by one step: read the offsets of the counter, then count down.
     */
    public void step()
    {
        offsetX = X[counter];
        offsetY = Y[counter];
        if (counter > 0)
        {
            counter--;
        }
    }

    /**
     * Get the steps left.
     * 
     * @return The counter.
     */
    public int getCounter()
    {
        return counter;
    }

    /**
     * Get the horizontal offset of the picture at the last step.
     * 
     * @return The offset in pixels, to the right.
     */
    public int getOffsetX()
    {
        return offsetX;
    }

    /**
     * Get the vertical offset of the picture at the last step.
     * 
     * @return The offset in pixels, downward.
     */
    public int getOffsetY()
    {
        return offsetY;
    }

    /**
     * Show the offsets of another camera.
     * 
     * @param x The offset to the right, pixels.
     * @param y The offset downwards, pixels.
     */
    void show(int x, int y)
    {
        offsetX = x;
        offsetY = y;
    }
}
