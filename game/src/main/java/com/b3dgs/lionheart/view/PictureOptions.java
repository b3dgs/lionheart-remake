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
package com.b3dgs.lionheart.view;

/**
 * The options of the picture of a stage (requirements V4, V5 and V7, and "What 240 lines ask for").
 * 
 * @param flicker {@code true} for the flicker of the option "Original game" on a display of 50 Hz or a multiple of
 *            it: every element that the original shows one step out of two (the two colours of the sky and its light,
 *            the waves and the second playfield under them) shown so. {@code false} by default: their mean, without
 *            flicker.
 * @param groundContinued {@code true} to continue the 2.5D ground below its 96 lines of the original with the same
 *            progression, the default; {@code false} to stop it there, as the original.
 * @param halfRate {@code true} for the 25 pictures of the option "Original game": 6_1 and 6_e show only the state
 *            after the second step of each picture of the original (objects-castle-flight.md, "Display between steps").
 *            {@code false} by default: drawn at the rate of the screen, between two steps.
 * @param ambience {@code true} for the ambience of the theme (docs/remake/themes.md, "Ambience"), the default;
 *            {@code false} for none, as the original.
 */
public record PictureOptions(boolean flicker, boolean groundContinued, boolean halfRate, boolean ambience)
{
    /** The options by default: no flicker, the ground continued, the rate of the screen, the ambience. */
    public static final PictureOptions DEFAULT = new PictureOptions(false, true, false, true);
    /** The options of the original: flicker, the ground of 96 lines, 25 pictures in the flight, no ambience. */
    public static final PictureOptions ORIGINAL = new PictureOptions(true, false, true, false);

    /**
     * Get the options of the player: the flicker and the half rate of the option "Original game", the ambience, the
     * ground continued as by default.
     * 
     * @param flicker {@code true} for the flicker of the original (requirement V4).
     * @param halfRate {@code true} for 25 pictures per second in the flight (requirement V5).
     * @param ambience {@code true} for the ambience of the themes.
     * @return The options.
     */
    public static PictureOptions of(boolean flicker, boolean halfRate, boolean ambience)
    {
        return new PictureOptions(flicker, DEFAULT.groundContinued(), halfRate, ambience);
    }

    /**
     * Get the part of a step drawn (requirement V5). In a stage of the flight, where a picture of the original has two
     * steps, the option "Original game" shows the state after the second step of each picture, without
     * drawing in between: after the first step (an odd count) the state before it, after the second the state after
     * it. Else the part given by the loop.
     * 
     * @param flight {@code true} in a stage of the flight, 6_1 or 6_e.
     * @param steps The steps of the play ({@link com.b3dgs.lionheart.actor.Actors#getSteps()}).
     * @param alpha The part of a step elapsed since the last step, given by the loop.
     * @return The part of a step to draw.
     */
    public double getAlpha(boolean flight, long steps, double alpha)
    {
        if (!halfRate || !flight)
        {
            return alpha;
        }
        return (steps & 1L) == 0L ? 1.0 : 0.0;
    }
}
