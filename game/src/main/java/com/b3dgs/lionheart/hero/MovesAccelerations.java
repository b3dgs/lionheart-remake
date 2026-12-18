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
 * The accelerations of a {@link MovesFile} in the units of the game: the gains, the frictions and the gravity, the
 * change of a speed in one step in meters per second.
 */
final class MovesAccelerations
{
    /** Gain on the ground in one step, m/s. */
    final double ground;
    /** Gain in the air in one step, m/s. */
    final double air;
    /** Gain on his knees or at a ledge in one step, m/s. */
    final double slow;
    /** Factor of the gain when he looks the other way. */
    final double turn;
    /** Friction in the air in one step, m/s. */
    final double frictionAir;
    /** Friction on the ground in one step, the stick to a side, m/s. */
    final double frictionSide;
    /** Friction on the ground in one step, the stick not to a side, m/s. */
    final double frictionReleased;
    /** Divisor of the friction, the stick to a side and a ground type below 4. */
    final double frictionSideDivisor;
    /** Gravity, speed lost in one step, m/s. */
    final double gravity;
    /** Fastest fall, m/s, positive. */
    final double fastestFall;

    /**
     * Convert the accelerations.
     * 
     * @param accelerations The accelerations of the file.
     */
    MovesAccelerations(MovesFile.Accelerations accelerations)
    {
        super();

        ground = Scale.toSpeed(accelerations.ground());
        air = Scale.toSpeed(accelerations.air());
        slow = Scale.toSpeed(accelerations.slow());
        turn = accelerations.turn();
        frictionAir = Scale.toSpeed(accelerations.frictionAir());
        frictionSide = Scale.toSpeed(accelerations.frictionSide());
        frictionReleased = Scale.toSpeed(accelerations.frictionReleased());
        frictionSideDivisor = accelerations.frictionSideDivisor();
        gravity = Scale.toSpeed(accelerations.gravity());
        fastestFall = Scale.toSpeed(accelerations.fastestFall());
    }
}
