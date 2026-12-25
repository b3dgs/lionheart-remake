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
package com.b3dgs.lionheart.actor.boss.phased;

/**
 * The vertical offset of the demon of boss 7 over its place, and the gravity which acts on it in its jump and its fall
 * (docs/reference/specs/bosses.md, "Boss 7: the demon").
 */
final class PhasedJump
{
    /** Gravity, 1/64 pixel per step per step. */
    static final int GRAVITY = 8;
    /** Units of a pixel of the offset. */
    static final double OFFSET_UNIT = 64.0;

    /** The vertical offset, 1/64 pixel, negative upwards. */
    private int heightOffset;
    /** The vertical speed of the offset, 1/64 pixel per step, upwards. */
    private int speed;
    /** {@code true} while the gravity acts (flag 2). */
    private boolean falling;

    /**
     * Create the offset, on the ground.
     */
    PhasedJump()
    {
        super();
    }

    /**
     * Put it back on the ground, still.
     */
    void reset()
    {
        heightOffset = 0;
        speed = 0;
        falling = false;
    }

    /**
     * Start the gravity.
     * 
     * @param first The speed at the start, 1/64 pixel per step, upwards.
     */
    void start(int first)
    {
        falling = true;
        speed = first;
    }

    /**
     * Stop the gravity where it is.
     */
    void stop()
    {
        falling = false;
        speed = 0;
    }

    /**
     * Move the offset at once.
     * 
     * @param shift The move, 1/64 pixel, negative upwards.
     */
    void shift(int shift)
    {
        heightOffset += shift;
    }

    /**
     * The gravity (bosses.md, "Boss 7: the demon"): offset less speed, then speed less 8; at 0 or more the ground,
     * where it stops.
     *
     * @return {@code true} in the step it reaches the ground.
     */
    boolean apply()
    {
        if (falling)
        {
            heightOffset -= speed;
            speed -= GRAVITY;
            if (heightOffset >= 0)
            {
                heightOffset = 0;
                speed = 0;
                falling = false;
                return true;
            }
        }
        return false;
    }

    /**
     * Get the vertical offset.
     * 
     * @return The offset, pixels, negative upwards.
     */
    double getOffset()
    {
        return heightOffset / OFFSET_UNIT;
    }
}
