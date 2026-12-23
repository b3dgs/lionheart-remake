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

import com.b3dgs.lionengine.platform.PresentationGeometry;
import com.b3dgs.lionengine.render.ScalingPolicy;

/**
 * The size of a logical frame, in pixels: the size the game draws at, whatever the window.
 * 
 * @param width The width in pixels, positive.
 * @param height The height in pixels, positive.
 */
public record ViewSize(int width, int height)
{
    /**
     * How the engine fits the frame to the window: the largest uniform scale, centered, the rest of the window black.
     */
    public static final ScalingPolicy SCALING = ScalingPolicy.FIT;

    /**
     * Check the size.
     * 
     * @param width The width in pixels.
     * @param height The height in pixels.
     * @throws IllegalArgumentException If a size is not positive.
     */
    public ViewSize
    {
        if (width < 1 || height < 1)
        {
            throw new IllegalArgumentException("Frame of " + width + " x " + height);
        }
    }

    /**
     * Get the place of the frame in a window, as the engine presents it with {@link #SCALING}: the window outside of
     * it is the black border.
     * 
     * @param surfaceWidth The width of the window, in device pixels.
     * @param surfaceHeight The height of the window, in device pixels.
     * @return The place and the scale of the frame in the window.
     */
    public PresentationGeometry present(int surfaceWidth, int surfaceHeight)
    {
        return PresentationGeometry.of(SCALING, width, height, surfaceWidth, surfaceHeight);
    }
}
