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
 * The tables of a {@link MovesFile} in the units of the game: meters, meters per second, the change of a speed in one
 * step in meters per second, steps. Every conversion goes through {@link Scale}. The limits of the ground types are
 * here, the other sections of the file in {@link MovesAccelerations}, {@link MovesJump} and {@link MovesPictures}.
 */
final class Moves
{
    /** Ground types of the table, -1 to 7 (hero.md, "Speeds by ground type"). */
    private static final int TYPES = MovesFile.LAST + 2;

    /** Lowest speed of each ground type, index type + 1, m/s. */
    final double[] min = new double[TYPES];
    /** Speed of rest of each ground type, m/s. */
    final double[] rest = new double[TYPES];
    /** Highest speed of each ground type, m/s. */
    final double[] max = new double[TYPES];
    /** Distance within which he stays on the ground, m. */
    final double[] tolerance = new double[TYPES];
    /** Lowest speed while hanging, m/s. */
    final double[] hangMin = new double[TYPES];
    /** Speed of rest while hanging, m/s. */
    final double[] hangRest = new double[TYPES];
    /** Highest speed while hanging, m/s. */
    final double[] hangMax = new double[TYPES];
    /** The accelerations. */
    final MovesAccelerations accelerations;
    /** The jump. */
    final MovesJump jump;
    /** The durations of the pictures. */
    final MovesPictures pictures;

    /**
     * Convert a moves file.
     * 
     * @param file The moves file.
     */
    Moves(MovesFile file)
    {
        super();

        for (final MovesFile.Ground ground : file.grounds())
        {
            final int index = ground.ground() + 1;
            min[index] = Scale.toSpeed(ground.min());
            rest[index] = Scale.toSpeed(ground.rest());
            max[index] = Scale.toSpeed(ground.max());
            tolerance[index] = Scale.toMeters(ground.tolerance());
            final MovesFile.Limits limits = ground.hang();
            if (limits != null)
            {
                hangMin[index] = Scale.toSpeed(limits.min());
                hangRest[index] = Scale.toSpeed(limits.rest());
                hangMax[index] = Scale.toSpeed(limits.max());
            }
        }
        accelerations = new MovesAccelerations(file.accelerations());
        jump = new MovesJump(file.jump());
        pictures = new MovesPictures(file.pictures());
    }
}
