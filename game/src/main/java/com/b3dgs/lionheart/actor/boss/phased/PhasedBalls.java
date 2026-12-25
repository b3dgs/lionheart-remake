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
 * Speed rule of the balls of the last boss (docs/reference/specs/bosses.md, "Horizontal speeds of the 17 balls of boss
 * 7").
 */
final class PhasedBalls
{
    /** Rule of a ball speed: one draw out of 16 gives 0. */
    private static final int BALL_STILL = 16;
    /** Rule of a ball speed: the range. */
    private static final int BALL_RANGE = 1025;
    /** Rule of a ball speed: the middle. */
    private static final int BALL_MIDDLE = 512;
    /** Rule of a ball speed: the least. */
    private static final int BALL_LEAST = 96;

    /**
     * Get the speed x of a ball from a draw (bosses.md, "Horizontal speeds of the 17 balls of boss 7"): 0 for a draw
     * multiple of 16, else {@code r mod 1025 - 512} taken 96 further from 0; the ball goes left for a positive value.
     *
     * @param draw The draw of the generator.
     * @return The speed, 1/256 pixel per step, right positive.
     */
    static int getSpeed(int draw)
    {
        if (draw % BALL_STILL == 0)
        {
            return 0;
        }
        final int value = draw % BALL_RANGE - BALL_MIDDLE;
        return value >= 0 ? -(value + BALL_LEAST) : -(value - BALL_LEAST);
    }

    /**
     * Hidden constructor.
     */
    private PhasedBalls()
    {
        throw new java.lang.UnsupportedOperationException();
    }
}
