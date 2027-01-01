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
package com.b3dgs.lionheart.input;

/**
 * Sizes and places of the touch controls (requirement G6), an option of the player: a direction pad on one side, the
 * stroke and the jump on the other, bottom of the frame, kept {@code margin} pixels inside its edges (the safe area).
 * In pixels of the logical frame. The places and sizes are choices of the remake, no spec of the original gives them.
 * 
 * @param pad The diameter of the direction pad.
 * @param button The diameter of the stroke and of the jump.
 * @param margin The distance of the controls from the edges of the frame.
 * @param leftHanded {@code true} for the pad on the right and the buttons on the left.
 */
public record TouchLayout(int pad, int button, int margin, boolean leftHanded)
{
    /** The layout by default. */
    public static final TouchLayout DEFAULT = new TouchLayout(76, 36, 10, false);
    /** Part of the radius of the pad where no direction is held. */
    public static final double DEAD_ZONE = 0.25;
    /** Least slant of a diagonal, the smaller way over the greater one: 24 degrees. */
    public static final double SLANT = 0.45;
    /** Part of the radius of the pad where a thumb that lands is on it, beyond its circle. */
    public static final double REACH = 1.35;
    /** Diameter of the pause, the same for every size of the other controls. */
    public static final int PAUSE = 20;
    /** Vertical centre of the pause, under the panel of a player. */
    public static final int PAUSE_Y = 46;
    /** Smallest size of a control. */
    public static final int MIN_SIZE = 16;

    /**
     * Check the layout.
     * 
     * @param pad The diameter of the direction pad.
     * @param button The diameter of the stroke and of the jump.
     * @param margin The distance of the controls from the edges of the frame.
     * @param leftHanded {@code true} for the pad on the right and the buttons on the left.
     * @throws IllegalArgumentException If a size is below {@link #MIN_SIZE} or the margin is negative.
     */
    public TouchLayout
    {
        if (pad < MIN_SIZE || button < MIN_SIZE || margin < 0)
        {
            throw new IllegalArgumentException("Touch layout too small: pad " + pad + ", button " + button
                                               + ", margin " + margin);
        }
    }

    /**
     * Get the horizontal centre of the pad.
     * 
     * @param width The width of the frame.
     * @return The centre, pixels.
     */
    public double getPadX(int width)
    {
        final double x = margin + pad / 2.0;
        return leftHanded ? width - x : x;
    }

    /**
     * Get the vertical centre of the pad.
     * 
     * @param height The height of the frame.
     * @return The centre, pixels.
     */
    public double getPadY(int height)
    {
        return height - margin - pad / 2.0;
    }

    /**
     * Get the horizontal centre of the stroke, in the corner.
     * 
     * @param width The width of the frame.
     * @return The centre, pixels.
     */
    public double getStrokeX(int width)
    {
        final double x = margin + button / 2.0;
        return leftHanded ? x : width - x;
    }

    /**
     * Get the vertical centre of the stroke.
     * 
     * @param height The height of the frame.
     * @return The centre, pixels.
     */
    public double getStrokeY(int height)
    {
        return height - margin - button / 2.0;
    }

    /**
     * Get the horizontal centre of the jump, beside the stroke towards the middle.
     * 
     * @param width The width of the frame.
     * @return The centre, pixels.
     */
    public double getJumpX(int width)
    {
        final double shift = button + margin / 2.0;
        return leftHanded ? getStrokeX(width) + shift : getStrokeX(width) - shift;
    }

    /**
     * Get the horizontal centre of the pause, at the right, on the side of a right thumb for both hands.
     * 
     * @param width The width of the frame.
     * @return The centre, pixels.
     */
    public double getPauseX(int width)
    {
        return width - margin - PAUSE / 2.0;
    }

    /**
     * Get the vertical centre of the jump, half a button above the stroke.
     * 
     * @param height The height of the frame.
     * @return The centre, pixels.
     */
    public double getJumpY(int height)
    {
        return getStrokeY(height) - button / 2.0;
    }
}
