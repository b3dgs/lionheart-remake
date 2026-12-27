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
package com.b3dgs.lionheart.theme;

import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Values;

/**
 * The speeds of a 2.5D ground, the optional member {@code speeds} of {@code ground} in place of {@code periods}: the
 * period of each line is computed from three numbers. A speed is the part of the camera that a line follows, 1 with the
 * tiles. The line {@code n} of {@code lines} has the speed {@code far + (near - far) x (n / (lines - 1)) ^ stretch}.
 * 
 * <pre>
 * "speeds": {"far": 0.3145, "near": 1.0566, "stretch": 1}
 * </pre>
 * 
 * <p>
 * The ground of 1-1 and of 4-1 is this example: the list computed is the one of the original, line for line. A line
 * repeats after half its period, so a picture without seam is drawn for its speeds.
 * </p>
 * 
 * @param far The speed of the farthest line.
 * @param near The speed of the nearest line, the last one of the place of the ground.
 * @param stretch How the speed goes from one to the other: 1 evenly, a flat ground; more, the far lines stay slow for
 *            longer, the ground bends up to the horizon; less, the far lines go fast at once.
 */
public record ThemeSpeeds(double far, double near, double stretch)
{
    /** Highest speed. */
    public static final double MAX_SPEED = 8.0;
    /** Lowest stretch. */
    public static final double MIN_STRETCH = 0.1;
    /** Highest stretch. */
    public static final double MAX_STRETCH = 10.0;
    /** Lowest speed. */
    private static final double MIN_SPEED = 0.01;
    /** Member of the far speed. */
    private static final String MEMBER_FAR = "far";
    /** Member of the near speed. */
    private static final String MEMBER_NEAR = "near";
    /** Member of the stretch. */
    private static final String MEMBER_STRETCH = "stretch";

    /**
     * Read the speeds of a ground.
     * 
     * @param speeds The member of the ground.
     * @return The speeds.
     * @throws com.b3dgs.lionengine.DefinitionException If the member is refused.
     */
    static ThemeSpeeds read(JsonValue speeds)
    {
        final JsonObject object = ThemeJson.object(speeds);
        ThemeJson.checkMembers(object, MEMBER_FAR, MEMBER_NEAR, MEMBER_STRETCH);
        return new ThemeSpeeds(ThemeJson.number(object, MEMBER_FAR, MIN_SPEED, MAX_SPEED),
                               ThemeJson.number(object, MEMBER_NEAR, MIN_SPEED, MAX_SPEED),
                               ThemeJson.number(object, MEMBER_STRETCH, 1.0, MIN_STRETCH, MAX_STRETCH));
    }

    /**
     * Get the period of each line.
     * 
     * @param lines The number of lines, at least 2.
     * @param unit The period of a line of the speed 1: the divisor of the ground over the part of the camera of its
     *            scroll.
     * @return The periods, from the farthest line, at least 1.
     */
    public int[] periods(int lines, double unit)
    {
        final int[] periods = new int[lines];
        for (int i = 0; i < lines; i++)
        {
            final double way = StrictMath.pow(i / (lines - 1.0), stretch);
            periods[i] = Math.max(1, (int) Math.round(Values.lerp(far, near, way) * unit));
        }
        return periods;
    }
}
