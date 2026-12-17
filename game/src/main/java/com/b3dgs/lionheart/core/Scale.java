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
package com.b3dgs.lionheart.core;

/**
 * The single scale of the game: every conversion between the units of the specs and the units of the engine goes
 * through it.
 * 
 * <p>
 * The specs count in pixels with y downwards and in steps of 1/50 second (docs/game.md, "Units"). The engine counts in
 * meters with y upwards and in seconds. One tile is {@value #TILE_PIXELS} pixels and {@value #TILE_METERS} meter, so
 * one meter is {@value #PIXELS_PER_METER} pixels. A y of the specs is measured from the top of a height (a map, a
 * view), a y of the engine from its bottom.
 * 
 * <p>
 * Pixels exist only in the specs, the data of the converters and the drawing. The logic keeps meters and seconds.
 */
public final class Scale
{
    /** Logic steps per second: one step of the original per frame of its 50 Hz display (requirement G4). */
    public static final int RATE = 50;
    /** Duration of a step, in seconds. */
    public static final double STEP_SECONDS = 1.0 / RATE;
    /** Size of a tile in pixels (docs/reference/formats/map.md). */
    public static final int TILE_PIXELS = 16;
    /** Size of a tile in meters. */
    public static final double TILE_METERS = 1.0;
    /** Pixels in one meter. */
    public static final double PIXELS_PER_METER = TILE_PIXELS / TILE_METERS;

    /**
     * Convert a length from pixels to meters.
     * 
     * @param pixels The length in pixels.
     * @return The length in meters.
     */
    public static double toMeters(double pixels)
    {
        return pixels / PIXELS_PER_METER;
    }

    /**
     * Convert a length from meters to pixels.
     * 
     * @param meters The length in meters.
     * @return The length in pixels.
     */
    public static double toPixels(double meters)
    {
        return meters * PIXELS_PER_METER;
    }

    /**
     * Convert a vertical position of the specs, in pixels from the top of a height, to meters from its bottom.
     * 
     * @param pixelY The position in pixels, y downwards from the top.
     * @param heightPixels The height the position is measured in (a map, a view), in pixels.
     * @return The position in meters, y upwards from the bottom.
     */
    public static double toMetersY(double pixelY, double heightPixels)
    {
        return toMeters(heightPixels - pixelY);
    }

    /**
     * Convert a vertical position in meters from the bottom of a height to pixels from its top.
     * 
     * @param metersY The position in meters, y upwards from the bottom.
     * @param heightPixels The height the position is measured in (a map, a view), in pixels.
     * @return The position in pixels, y downwards from the top.
     */
    public static double toPixelsY(double metersY, double heightPixels)
    {
        return heightPixels - toPixels(metersY);
    }

    /**
     * Convert a count of steps to seconds.
     * 
     * @param steps The count of steps.
     * @return The duration in seconds.
     */
    public static double toSeconds(long steps)
    {
        return steps * STEP_SECONDS;
    }

    /**
     * Convert a duration in seconds to the nearest count of steps.
     * 
     * @param seconds The duration in seconds.
     * @return The count of steps.
     */
    public static long toSteps(double seconds)
    {
        return Math.round(seconds * RATE);
    }

    /**
     * Convert a horizontal speed of the specs to the engine.
     * 
     * @param pixelsPerStep The speed in pixels per step, positive to the right.
     * @return The speed in meters per second, positive to the right.
     */
    public static double toSpeed(double pixelsPerStep)
    {
        return toMeters(pixelsPerStep) * RATE;
    }

    /**
     * Convert a vertical speed of the specs, y downwards, to the engine, y upwards.
     * 
     * @param pixelsPerStepDown The speed in pixels per step, positive downwards.
     * @return The speed in meters per second, positive upwards.
     */
    public static double toSpeedY(double pixelsPerStepDown)
    {
        return -toSpeed(pixelsPerStepDown);
    }

    /**
     * Convert a horizontal acceleration of the specs to the engine.
     * 
     * @param pixelsPerStepSquared The change of speed in pixels per step, at each step, positive to the right.
     * @return The acceleration in meters per second squared, positive to the right.
     */
    public static double toAcceleration(double pixelsPerStepSquared)
    {
        return toMeters(pixelsPerStepSquared) * RATE * RATE;
    }

    /**
     * Convert a vertical acceleration of the specs, y downwards, to the engine, y upwards.
     * 
     * @param pixelsPerStepSquaredDown The change of speed in pixels per step, at each step, positive downwards.
     * @return The acceleration in meters per second squared, positive upwards.
     */
    public static double toAccelerationY(double pixelsPerStepSquaredDown)
    {
        return -toAcceleration(pixelsPerStepSquaredDown);
    }

    /**
     * Get the value to draw between the last two steps: the drawing never computes a state, it only interpolates.
     * 
     * @param previous The value at the start of the last step.
     * @param current The value at its end.
     * @param alpha The part of a step elapsed since the last step, in [0, 1], given by the loop to the drawing.
     * @return The value to draw.
     */
    public static double interpolate(double previous, double current, double alpha)
    {
        return previous + (current - previous) * alpha;
    }

    /**
     * Private constructor.
     */
    private Scale()
    {
        throw new UnsupportedOperationException();
    }
}
