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

/**
 * The line of the horizon, {@code bergePos} of the original (docs/reference/formats/copper.md, "Height of the
 * background" and "Parallax of the ride"), from {@code h = mapH x 16 - cameraY}, at most {@code max}:
 * <ul>
 * <li>{@code map}: {@code h / divisor + offset}, rounded down;</li>
 * <li>{@code ride}: {@code (h - height) x numerator / denominator + offset}, rounded towards 0.</li>
 * </ul>
 * 
 * <pre>
 * "horizon": {"kind": "map", "divisor": 4, "offset": -14, "max": 128}
 * "horizon": {"kind": "ride", "height": 224, "numerator": 100, "denominator": 120, "offset": -112, "max": 128}
 * </pre>
 * 
 * @param ride {@code true} for the kind {@code ride}, {@code false} for {@code map}.
 * @param divisor The divisor of the kind {@code map}.
 * @param height The height subtracted by the kind {@code ride}.
 * @param numerator The numerator of the kind {@code ride}.
 * @param denominator The denominator of the kind {@code ride}.
 * @param offset The lines added.
 * @param max The highest line.
 */
public record ThemeHorizon(boolean ride, int divisor, int height, int numerator, int denominator, int offset, int max)
{
    /** Member of the kind. */
    private static final String KIND = "kind";
    /** Member of the offset. */
    private static final String MEMBER_OFFSET = "offset";
    /** Member of the highest line. */
    private static final String MEMBER_MAX = "max";

    /**
     * Read a horizon.
     * 
     * @param horizon The member of the layers.
     * @return The horizon.
     * @throws com.b3dgs.lionengine.DefinitionException If the member is refused.
     */
    public static ThemeHorizon read(JsonValue horizon)
    {
        final JsonObject object = ThemeJson.object(horizon);
        final String kind = ThemeJson.text(object, KIND);
        final ThemeHorizon read;
        if ("map".equals(kind))
        {
            read = new ThemeHorizon(false,
                                    ThemeJson.integer(object, "divisor"),
                                    0,
                                    1,
                                    1,
                                    ThemeJson.integer(object, MEMBER_OFFSET),
                                    ThemeJson.integer(object, MEMBER_MAX));
        }
        else if ("ride".equals(kind))
        {
            read = new ThemeHorizon(true,
                                    1,
                                    ThemeJson.integer(object, "height"),
                                    ThemeJson.integer(object, "numerator"),
                                    ThemeJson.integer(object, "denominator"),
                                    ThemeJson.integer(object, MEMBER_OFFSET),
                                    ThemeJson.integer(object, MEMBER_MAX));
        }
        else
        {
            throw ThemeJson.refuse(object.get(KIND), "Unknown horizon: " + kind);
        }
        if (read.divisor() < 1 || read.denominator() < 1)
        {
            throw ThemeJson.refuse(object, "The divisor and the denominator must be positive");
        }
        return read;
    }

    /**
     * Get the line of the horizon.
     * 
     * @param mapHeight The height of the map, in pixels.
     * @param cameraY The vertical camera of the original, in pixels from the top of the map.
     * @return The line, in lines of the picture of the original.
     */
    public int line(int mapHeight, int cameraY)
    {
        final int h = mapHeight - cameraY;
        final int value;
        if (ride)
        {
            value = (h - height) * numerator / denominator + offset;
        }
        else
        {
            value = Math.floorDiv(h, divisor) + offset;
        }
        return Math.min(max, value);
    }
}
