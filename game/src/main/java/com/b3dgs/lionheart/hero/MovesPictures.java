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
 * The durations of the pictures of a {@link MovesFile} in the units of the game: steps, meters, meters per second.
 */
final class MovesPictures
{
    /** Steps on his knees after a landing. */
    final int landing;
    /** Distance run for one picture, m. */
    final double run;
    /** Most distance counted in one step of the run, m. */
    final double runStep;
    /** Distance along a rope for one picture, m. */
    final double hang;
    /** Counter of a position of the swing. */
    final int swing;
    /** Counter of the picture of the turn at a ledge. */
    final int ledge;
    /** Last value of the counter of the climb up. */
    final int climbUp;
    /** First value of the counter of the climb down. */
    final int climbDown;
    /** Steps of a picture of the climb. */
    final int climb;
    /** Counter of the first picture of the wobble. */
    final int wobbleFirst;
    /** Least counter of a picture of the wobble. */
    final int wobble;
    /** Mask of the random part of the counter of the wobble. */
    final int wobbleRandom;
    /** Speed up to which the slide shows its first picture, m/s. */
    final double slide;
    /** Speed up to which the slide shows its second picture, m/s. */
    final double slideFast;

    /**
     * Convert the durations of the pictures.
     * 
     * @param pictures The pictures of the file.
     */
    MovesPictures(MovesFile.Pictures pictures)
    {
        super();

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
