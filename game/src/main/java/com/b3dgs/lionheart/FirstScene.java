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
package com.b3dgs.lionheart;

import com.b3dgs.lionengine.render.CommandBuffer;

/**
 * The initial scene: its state changes only in {@link #update(double)}, at the fixed rate of {@link Game#RATE}, and
 * {@link #render()} reads it. Replace its content with the first scene of the game.
 */
public final class FirstScene
{
    /** Maximum number of drawing commands in a frame. */
    private static final int COMMAND_CAPACITY = 1;

    /** The frame, filled again at each rendering. */
    private final CommandBuffer frame;
    /** Number of update steps since the start. */
    private long steps;
    /** Simulated time since the start, in seconds. */
    private double time;

    /**
     * Create the scene in its initial state.
     * 
     * @param width The logical width of the frame, in pixels.
     * @param height The logical height of the frame, in pixels.
     */
    public FirstScene(int width, int height)
    {
        super();
        frame = new CommandBuffer(width, height, COMMAND_CAPACITY);
    }

    /**
     * Advance the state by one fixed step.
     * 
     * @param stepSeconds The duration of the step, in seconds.
     */
    public void update(double stepSeconds)
    {
        steps++;
        time += stepSeconds;
    }

    /**
     * Fill the frame with the drawing commands of the current state.
     * 
     * @return The frame to present. Both backends clear an empty frame to opaque black.
     */
    public CommandBuffer render()
    {
        frame.clear();
        return frame;
    }

    /**
     * Get the number of update steps since the start.
     * 
     * @return The step count.
     */
    public long getSteps()
    {
        return steps;
    }

    /**
     * Get the simulated time since the start.
     * 
     * @return The time in seconds.
     */
    public double getTime()
    {
        return time;
    }
}
