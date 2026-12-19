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

import com.b3dgs.lionheart.core.Scale;

/**
 * The jump of a {@link MovesFile} in the units of the game: its speed and its boost, meters per second.
 */
final class MovesJump
{
    /** Upward speed at the start of a jump, m/s. */
    final double speed;
    /** Boost at the start of a jump, m/s. */
    final double boost;
    /** Boost at the start of a jump from the dragon, m/s (hero.md, "Jump": 27648 while {@code flying}). */
    final double boostFlying;
    /** Boost from a 60 degree slope, m/s. */
    final double boostSteep;
    /** Horizontal speed of a jump from a 60 degree slope, m/s. */
    final double speedSteep;
    /** Boost lost in one step, m/s. */
    final double boostLoss;
    /** Boost at or below which the picture of the rise is shown, m/s. */
    final double boostPicture;

    /**
     * Convert the jump.
     * 
     * @param jump The jump of the file.
     */
    MovesJump(MovesFile.Jump jump)
    {
        super();

        speed = Scale.toSpeed(jump.speed());
        boost = Scale.toSpeed(jump.boost());
        boostFlying = Scale.toSpeed(jump.boostFlying());
        boostSteep = Scale.toSpeed(jump.boostSteep());
        speedSteep = Scale.toSpeed(jump.speedSteep());
        boostLoss = Scale.toSpeed(jump.boostLoss());
        boostPicture = Scale.toSpeed(jump.boostPicture());
    }
}
