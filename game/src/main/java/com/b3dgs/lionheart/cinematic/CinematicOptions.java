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
package com.b3dgs.lionheart.cinematic;

/**
 * What the remake adds to a cinematic.
 * 
 * @param effects {@code true} to add the dynamic effects to the shots ({@link SceneEffects}).
 * @param margin The columns of the frame at each side of the screen of the original, pixels: the scenes whose pictures
 *            go on there fill them ({@link Shot#getMargin()}), 0 for the original screen alone.
 */
public record CinematicOptions(boolean effects, int margin)
{
    /** The pictures of the original alone. */
    public static final CinematicOptions NONE = new CinematicOptions(false, 0);

    /**
     * Create the options.
     * 
     * @throws IllegalArgumentException If the margin is negative.
     */
    public CinematicOptions
    {
        if (margin < 0)
        {
            throw new IllegalArgumentException("Negative margin " + margin);
        }
    }

    /**
     * Get the options for a frame.
     * 
     * @param effects {@code true} to add the dynamic effects to the shots.
     * @param frameWidth The width of the frame, pixels.
     * @return The options, with the margin of the frame.
     */
    public static CinematicOptions of(boolean effects, int frameWidth)
    {
        return new CinematicOptions(effects, Math.max(0, frameWidth - CinematicDrawing.WIDTH) / 2);
    }
}
