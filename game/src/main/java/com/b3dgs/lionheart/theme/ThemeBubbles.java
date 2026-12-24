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
 * The bubbles of a water, the optional member {@code bubbles} of {@code water} (docs/remake/desert.md, "Quicksand"): a
 * bubble grows on the surface then bursts, in the colours of the waves, in front of the hero. The map is cut in
 * places of {@code spacing} pixels; each place shows one bubble per {@code period} steps, at a column drawn at random
 * in the place, starting at a step of the period drawn at random. Its pictures are squares of the height of the
 * picture, side by side, each shown {@code steps} steps. No water of the original has bubbles.
 * 
 * <pre>
 * "bubbles": {"image": "worlds/desert/theme/bubbles.png", "spacing": 37, "period": 200, "steps": 7, "line": -3}
 * </pre>
 * 
 * @param image The key of the picture in the resources, its colours those of the pictures of the waves.
 * @param spacing The width of a place of the map, pixels.
 * @param period The steps from a bubble to the next one of a place.
 * @param steps The steps each picture of a bubble is shown.
 * @param line The line of the top of a bubble from the top of the waves, pixels, Y down.
 */
public record ThemeBubbles(String image, int spacing, int period, int steps, int line)
{
    /** Refusal of a number that is not positive. */
    private static final String NOT_POSITIVE = "The spacing, the period and the steps must be positive";

    /**
     * Create the bubbles.
     * 
     * @param image The key of the picture in the resources.
     * @param spacing The width of a place of the map, pixels, positive.
     * @param period The steps from a bubble to the next one of a place, positive.
     * @param steps The steps each picture of a bubble is shown, positive.
     * @param line The line of the top of a bubble from the top of the waves, pixels, Y down.
     * @throws IllegalArgumentException If a number is not positive.
     */
    public ThemeBubbles
    {
        if (spacing < 1 || period < 1 || steps < 1)
        {
            throw new IllegalArgumentException(NOT_POSITIVE);
        }
    }

    /**
     * Read the bubbles.
     * 
     * @param bubbles The part of the water.
     * @return The bubbles.
     * @throws com.b3dgs.lionengine.DefinitionException If the part is refused.
     */
    public static ThemeBubbles read(JsonValue bubbles)
    {
        final JsonObject object = ThemeJson.object(bubbles);
        final int spacing = ThemeJson.integer(object, "spacing");
        final int period = ThemeJson.integer(object, "period");
        final int steps = ThemeJson.integer(object, "steps");
        if (spacing < 1 || period < 1 || steps < 1)
        {
            throw ThemeJson.refuse(object, NOT_POSITIVE);
        }
        return new ThemeBubbles(ThemeJson.text(object, "image"),
                                spacing,
                                period,
                                steps,
                                ThemeJson.integer(object, "line"));
    }
}
