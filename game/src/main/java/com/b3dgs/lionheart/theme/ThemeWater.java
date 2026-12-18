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

import java.util.Arrays;

import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonValue;

/**
 * The water or the lava of a stage (docs/reference/specs/camera-display.md, "Water", and formats/copper.md, "Water").
 * 
 * <pre>
 * "water": {"line": -48, "shift": 3, "climb": 0, "color": "014", "fade": "7501",
 *           "surface": ["164", "043", "021"], "steps": 4, "wobble": true, "cover": false, "margin": 64}
 * </pre>
 * 
 * @param line The rest line of the surface, in pixels from the bottom of the map, Y down ({@code waterLine} minus
 *            {@code mapH x 16}: -48, -128 in world 3, -46 in world 4, 0 in 7_2).
 * @param shift The shift of the wave, {@code waterHeight}: the wave goes up to {@code 64 >> shift} pixels.
 * @param climb The speed of the rise at each start, {@code waterClimbSpeed} (50 in 7_1, else 0): the surface rises
 *            by {@code climb x 536 / 65536} pixel per step.
 * @param color The colour 0 under the surface, {@code 0xRRGGBB}.
 * @param fade The fade of the other colours under the surface, a word ({@link ThemeColor#fade(int, int)}).
 * @param surface The colours 1 to 3 of the waves, {@code 0xRRGGBB}.
 * @param steps The steps each picture of the waves is shown (4, 8 in world 4).
 * @param wobble {@code true} if the lines under the surface are shifted by groups of 8 (not in world 4).
 * @param cover {@code true} if the colours 9 to 11 of the second playfield take the colour of the water under the
 *            surface (world 4): the background disappears there.
 * @param margin The depth under the surface where the hero is lost, in pixels (64, 20 in 7_2,
 *            camera-display.md, "What the hero feels").
 */
public record ThemeWater(int line,
                         int shift,
                         int climb,
                         int color,
                         int fade,
                         int[] surface,
                         int steps,
                         boolean wobble,
                         boolean cover,
                         int margin)
{
    /** Number of colours of the waves. */
    public static final int SURFACE_COLORS = 3;
    /** Steps by picture of the waves by default (copper.md, "Water"). */
    public static final int DEFAULT_STEPS = 4;
    /** Depth where the hero is lost by default (camera-display.md, "What the hero feels"). */
    public static final int DEFAULT_MARGIN = 64;
    /** Radix of the fade. */
    private static final int HEX = 16;
    /** Member of the fade. */
    private static final String MEMBER_FADE = "fade";

    /**
     * Read the water.
     * 
     * @param water The part of the theme file.
     * @return The water.
     * @throws com.b3dgs.lionengine.DefinitionException If the part is refused.
     */
    public static ThemeWater read(JsonValue water)
    {
        final JsonObject object = ThemeJson.object(water);
        final int[] surface = ThemeJson.colors(object, "surface");
        if (surface == null || surface.length != SURFACE_COLORS)
        {
            throw ThemeJson.refuse(object, "Three colours of the surface are expected");
        }
        final int fade;
        try
        {
            fade = Integer.parseInt(ThemeJson.text(object, MEMBER_FADE), HEX);
        }
        catch (final NumberFormatException exception)
        {
            throw ThemeJson.refuse(object.get(MEMBER_FADE), "A word in hexadecimal is expected");
        }
        final int shift = ThemeJson.integer(object, "shift");
        final int steps = ThemeJson.integer(object, "steps", DEFAULT_STEPS);
        if (shift < 0 || steps < 1)
        {
            throw ThemeJson.refuse(object, "The shift must not be negative and the steps positive");
        }
        return new ThemeWater(ThemeJson.integer(object, "line"),
                              shift,
                              ThemeJson.integer(object, "climb", 0),
                              ThemeJson.color(object, "color"),
                              fade,
                              surface,
                              steps,
                              ThemeJson.flag(object, "wobble"),
                              ThemeJson.flag(object, "cover"),
                              ThemeJson.integer(object, "margin", DEFAULT_MARGIN));
    }

    @Override
    public boolean equals(Object object)
    {
        return object instanceof ThemeWater other && Arrays.deepEquals(components(), other.components());
    }

    @Override
    public int hashCode()
    {
        return Arrays.deepHashCode(components());
    }

    @Override
    public String toString()
    {
        return "ThemeWater[line=" + line + ", shift=" + shift + ", climb=" + climb + ", color=" + color + ", fade="
               + fade + ", surface=" + Arrays.toString(surface) + ", steps=" + steps + ", wobble=" + wobble
               + ", cover=" + cover + ", margin=" + margin + "]";
    }

    /**
     * Get the components, compared and hashed with the content of their arrays.
     * 
     * @return The components.
     */
    private Object[] components()
    {
        return new Object[]
        {
            Integer.valueOf(line),
            Integer.valueOf(shift),
            Integer.valueOf(climb),
            Integer.valueOf(color),
            Integer.valueOf(fade),
            surface,
            Integer.valueOf(steps),
            Boolean.valueOf(wobble),
            Boolean.valueOf(cover),
            Integer.valueOf(margin)
        };
    }
}
