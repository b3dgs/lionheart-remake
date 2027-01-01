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
package com.b3dgs.lionheart.editor.object;

/**
 * The unit of a parameter of an object: how the integer of the original is shown (docs/reference/specs, tables of the
 * types).
 */
public enum ObjectUnit
{
    /** Steps of the game, shown in seconds: 50 steps for a second. */
    STEPS(0.02, "s"),
    /** Hundredths of a pixel for each step. */
    SPEED100(0.01, ObjectUnit.PACE),
    /** Sixteenths of a pixel for each step. */
    SPEED16(1.0 / 16, ObjectUnit.PACE),
    /** Parts of 32 of a pixel for each step. */
    SPEED32(1.0 / 32, ObjectUnit.PACE),
    /** Pixels. */
    PIXELS(1.0, "px"),
    /** Tiles. */
    TILES(1.0, "tiles"),
    /** A number of things, 0 or more. */
    COUNT(1.0, ""),
    /** A number with a meaning of its own. */
    NUMBER(1.0, ""),
    /** An angle, 512 for a turn, shown in degrees. */
    ANGLE(0.703125, "°"),
    /** A turn for each step, 512 for a whole turn, shown in degrees. */
    TURN(0.703125, "°/step"),
    /** One of a few values. */
    CHOICE(1.0, ""),
    /** A value the game does not read. */
    RAW(1.0, "");

    /** The unit of a speed. */
    private static final String PACE = "px/step";

    /** The value shown for 1. */
    private final double scale;
    /** The unit shown. */
    private final String label;

    /**
     * Create a unit.
     * 
     * @param scale The value shown for 1.
     * @param label The unit shown.
     */
    ObjectUnit(double scale, String label)
    {
        this.scale = scale;
        this.label = label;
    }

    /**
     * Get the value shown of a parameter.
     * 
     * @param value The value of the file.
     * @return The value shown.
     */
    public double toShown(int value)
    {
        return value * scale;
    }

    /**
     * Get the value of a parameter from the one shown.
     * 
     * @param shown The value shown.
     * @return The value of the file, the nearest.
     */
    public int toValue(double shown)
    {
        return (int) Math.round(shown / scale);
    }

    /**
     * Get the step between two values shown.
     * 
     * @return The value shown for 1.
     */
    public double getScale()
    {
        return scale;
    }

    /**
     * Get the unit shown.
     * 
     * @return The text, empty for none.
     */
    public String getLabel()
    {
        return label;
    }
}
