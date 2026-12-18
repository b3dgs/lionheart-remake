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
package com.b3dgs.lionheart.hero;

/**
 * The jump of docs/reference/specs/hero.md computed as the original does, in 1/65536 of a pixel: the reference of the
 * tests. Over level ground, without ceiling, up held from the jump step for some steps.
 */
final class JumpReference
{
    /** One pixel. */
    private static final int ONE = 65536;
    /** Speed at the start (hero.md, "Jump": 4.0). */
    private static final int SPEED = 4 * ONE;
    /** Boost at the start. */
    private static final int BOOST = 35328;
    /** Boost lost at each step. */
    private static final int LOSS = 1536;
    /** Gravity (hero.md, "Accelerations"). */
    private static final int GRAVITY = 28672;
    /** Fastest fall. */
    private static final int FASTEST = -8 * ONE;
    /** Most steps computed. */
    private static final int STEPS = 200;

    /** Highest point, pixels. */
    private final double top;
    /** Step of the landing, the jump step being 1. */
    private final int land;

    /**
     * Compute a jump.
     * 
     * @param held The steps up is held, the jump step included.
     */
    JumpReference(int held)
    {
        super();

        long y = SPEED;
        long speed = SPEED - GRAVITY;
        long boost = BOOST;
        long highest = y;
        int landing = 0;
        for (int step = 2; step <= STEPS && landing == 0; step++)
        {
            if (step <= held && boost > 0)
            {
                boost -= LOSS;
                speed += Math.max(0, boost);
            }
            else if (step > held)
            {
                boost = 0;
            }
            y += speed;
            highest = Math.max(highest, y);
            if (y <= 0)
            {
                landing = step;
            }
            speed = Math.max(FASTEST, speed - GRAVITY);
        }
        top = (double) highest / ONE;
        land = landing;
    }

    /**
     * Get the highest point.
     * 
     * @return The height over the start, pixels.
     */
    double top()
    {
        return top;
    }

    /**
     * Get the step of the landing.
     * 
     * @return The step, the jump step being 1.
     */
    int land()
    {
        return land;
    }
}
