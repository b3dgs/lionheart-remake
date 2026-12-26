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

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonValue;

/**
 * The pulse of a theme, its optional part {@code pulse}: one colour register of the tiles and of the objects that
 * changes in time over the water, as the red of the hall of 7_2 in the original
 * (docs/reference/specs/camera-display.md, "Red pulse of 7_2").
 * 
 * <pre>
 * "pulse": {"register": 11, "pace": 1.25, "length": 128, "stops": [{"from": 0, "color": "100"},
 *           {"from": 72, "color": "200"}]}
 * </pre>
 * 
 * <p>
 * A counter grows by the pace at each step of the play; its whole part, modulo the length, is the place in the pulse,
 * and the colour is the one of the last stop that is not after it. A colour holds until the next stop, never mixed.
 * </p>
 * 
 * @param register The register, 1 to 63.
 * @param pace The growth of the counter by step, above 0.
 * @param length The places of a whole pulse.
 * @param stops The colours, the first one from the place 0, each from a later place than the one before.
 */
public record ThemePulse(int register, double pace, int length, List<Stop> stops)
{
    /** Smallest pace: a place in a thousand steps. */
    private static final double MIN_PACE = 0.001;
    /** Largest pace. */
    private static final double MAX_PACE = 256.0;
    /** Largest length. */
    private static final int MAX_LENGTH = 4096;
    /** Member of the register. */
    private static final String MEMBER_REGISTER = "register";
    /** Member of the pace. */
    private static final String MEMBER_PACE = "pace";
    /** Member of the length. */
    private static final String MEMBER_LENGTH = "length";
    /** Member of the stops. */
    private static final String MEMBER_STOPS = "stops";
    /** Member of the first place of a stop. */
    private static final String MEMBER_FROM = "from";
    /** Member of the colour of a stop. */
    private static final String MEMBER_COLOR = "color";

    /**
     * Create a pulse.
     * 
     * @param register The register.
     * @param pace The growth of the counter by step.
     * @param length The places of a whole pulse.
     * @param stops The colours, by place.
     */
    public ThemePulse
    {
        stops = List.copyOf(stops);
    }

    /**
     * Read the pulse.
     * 
     * @param pulse The part of the theme file.
     * @return The pulse.
     * @throws com.b3dgs.lionengine.DefinitionException If the part is refused.
     */
    public static ThemePulse read(JsonValue pulse)
    {
        final JsonObject object = ThemeJson.object(pulse);
        ThemeJson.checkMembers(object, MEMBER_REGISTER, MEMBER_PACE, MEMBER_LENGTH, MEMBER_STOPS);
        final int length = ThemeJson.integer(object, MEMBER_LENGTH, 1, MAX_LENGTH);
        return new ThemePulse(ThemeJson.integer(object, MEMBER_REGISTER, 1, ThemeColor.REGISTER_COUNT - 1),
                              ThemeJson.number(object, MEMBER_PACE, MIN_PACE, MAX_PACE),
                              length,
                              readStops(object, length));
    }

    /**
     * Read the colours.
     * 
     * @param object The part of the theme file.
     * @param length The places of a whole pulse.
     * @return The colours, by place.
     */
    private static List<Stop> readStops(JsonObject object, int length)
    {
        final JsonArray array = ThemeJson.array(object, MEMBER_STOPS);
        if (array.size() == 0)
        {
            throw ThemeJson.refuse(array, "One colour at least is expected");
        }
        final List<Stop> stops = new ArrayList<>(array.size());
        int least = 0;
        for (int i = 0; i < array.size(); i++)
        {
            final JsonObject stop = ThemeJson.object(array.get(i));
            ThemeJson.checkMembers(stop, MEMBER_FROM, MEMBER_COLOR);
            final int from = ThemeJson.integer(stop, MEMBER_FROM, least, i == 0 ? 0 : length - 1);
            stops.add(new Stop(from, ThemeJson.color(stop, MEMBER_COLOR)));
            least = from + 1;
        }
        return stops;
    }

    /**
     * Get the place in the pulse at a step.
     * 
     * @param steps The steps of the play since its start.
     * @return The place, from 0 to the length excluded.
     */
    public int getPlace(long steps)
    {
        return (int) Math.floorMod((long) Math.floor(steps * pace), (long) length);
    }

    /**
     * Get the colour of the register at a step.
     * 
     * @param steps The steps of the play since its start.
     * @return The colour, {@code 0xRRGGBB}.
     */
    public int getColor(long steps)
    {
        final int place = getPlace(steps);
        int color = stops.get(0).color();
        for (int i = 1; i < stops.size() && stops.get(i).from() <= place; i++)
        {
            color = stops.get(i).color();
        }
        return color;
    }

    /**
     * A colour of the pulse.
     * 
     * @param from The first place that has it.
     * @param color The colour, {@code 0xRRGGBB}.
     */
    public record Stop(int from, int color)
    {
        // Values only
    }
}
