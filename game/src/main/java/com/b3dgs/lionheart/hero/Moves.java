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
 * step in meters per second, steps. Every conversion goes through {@link Scale}.
 */
final class Moves
{
    /** Ground types of the table, -1 to 7. */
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
    /** Gain on the ground in one step, m/s. */
    double accelerationGround;
    /** Gain in the air in one step, m/s. */
    double accelerationAir;
    /** Gain on his knees or at a ledge in one step, m/s. */
    double accelerationSlow;
    /** Factor of the gain when he looks the other way. */
    double turn;
    /** Friction in the air in one step, m/s. */
    double frictionAir;
    /** Friction on the ground in one step, the stick to a side, m/s. */
    double frictionSide;
    /** Friction on the ground in one step, the stick not to a side, m/s. */
    double frictionReleased;
    /** Divisor of the friction, the stick to a side and a ground type below 4. */
    double frictionSideDivisor;
    /** Gravity, speed lost in one step, m/s. */
    double gravity;
    /** Fastest fall, m/s, positive. */
    double fastestFall;
    /** Upward speed at the start of a jump, m/s. */
    double jumpSpeed;
    /** Boost at the start of a jump, m/s. */
    double boost;
    /** Boost from a 60 degree slope, m/s. */
    double boostSteep;
    /** Horizontal speed of a jump from a 60 degree slope, m/s. */
    double speedSteep;
    /** Boost lost in one step, m/s. */
    double boostLoss;
    /** Boost at or below which the picture of the rise is shown, m/s. */
    double boostPicture;
    /** Steps on his knees after a landing. */
    int landing;
    /** Distance run for one picture, m. */
    double run;
    /** Most distance counted in one step of the run, m. */
    double runStep;
    /** Distance along a rope for one picture, m. */
    double hang;
    /** Counter of a position of the swing. */
    int swing;
    /** Counter of the picture of the turn at a ledge. */
    int ledge;
    /** Last value of the counter of the climb up. */
    int climbUp;
    /** First value of the counter of the climb down. */
    int climbDown;
    /** Steps of a picture of the climb. */
    int climb;
    /** Counter of the first picture of the wobble. */
    int wobbleFirst;
    /** Least counter of a picture of the wobble. */
    int wobble;
    /** Mask of the random part of the counter of the wobble. */
    int wobbleRandom;
    /** Speed up to which the slide shows its first picture, m/s. */
    double slide;
    /** Speed up to which the slide shows its second picture, m/s. */
    double slideFast;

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
        readAccelerations(file.accelerations());
        readJump(file.jump());
        readPictures(file.pictures());
    }

    /**
     * Convert the accelerations.
     * 
     * @param accelerations The accelerations of the file.
     */
    private void readAccelerations(MovesFile.Accelerations accelerations)
    {
        accelerationGround = Scale.toSpeed(accelerations.ground());
        accelerationAir = Scale.toSpeed(accelerations.air());
        accelerationSlow = Scale.toSpeed(accelerations.slow());
        turn = accelerations.turn();
        frictionAir = Scale.toSpeed(accelerations.frictionAir());
        frictionSide = Scale.toSpeed(accelerations.frictionSide());
        frictionReleased = Scale.toSpeed(accelerations.frictionReleased());
        frictionSideDivisor = accelerations.frictionSideDivisor();
        gravity = Scale.toSpeed(accelerations.gravity());
        fastestFall = Scale.toSpeed(accelerations.fastestFall());
    }

    /**
     * Convert the jump.
     * 
     * @param jump The jump of the file.
     */
    private void readJump(MovesFile.Jump jump)
    {
        jumpSpeed = Scale.toSpeed(jump.speed());
        boost = Scale.toSpeed(jump.boost());
        boostSteep = Scale.toSpeed(jump.boostSteep());
        speedSteep = Scale.toSpeed(jump.speedSteep());
        boostLoss = Scale.toSpeed(jump.boostLoss());
        boostPicture = Scale.toSpeed(jump.boostPicture());
    }

    /**
     * Convert the durations of the pictures.
     * 
     * @param pictures The pictures of the file.
     */
    private void readPictures(MovesFile.Pictures pictures)
    {
        landing = pictures.landing();
        run = Scale.toMeters(pictures.run());
        runStep = Scale.toMeters(pictures.runStep());
        hang = Scale.toMeters(pictures.hang());
        swing = pictures.swing();
        ledge = pictures.ledge();
        climbUp = pictures.climbUp();
        climbDown = pictures.climbDown();
        climb = pictures.climb();
        wobbleFirst = pictures.wobbleFirst();
        wobble = pictures.wobble();
        wobbleRandom = pictures.wobbleRandom();
        slide = Scale.toSpeed(pictures.slide());
        slideFast = Scale.toSpeed(pictures.slideFast());
    }
}
