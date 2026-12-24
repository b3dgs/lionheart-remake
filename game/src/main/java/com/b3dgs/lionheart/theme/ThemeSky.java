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

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonValue;

/**
 * The sky of a theme: the colour 0, behind everything, by entry of its list (docs/reference/formats/copper.md,
 * "Colours"). Each stop holds the two colours the original shows in turn and their mean; an entry takes the colours
 * of the last stop at or before it, the first stop before the first one, the last one after the end ({@code extend}
 * {@code repeat-last}).
 * 
 * <pre>
 * "sky": {"lines": 208, "extend": "repeat-last", "divisor": 4, "interlace": true,
 *         "stops": [{"line": 0, "first": "030", "second": "031", "mean": "003309"}]}
 * </pre>
 * 
 * @param lines The entries of the stops, increasing.
 * @param first The first colour of each stop, {@code 0xRRGGBB}.
 * @param second The second colour of each stop.
 * @param mean The mean of the two colours of each stop.
 * @param divisor The part of the camera that moves the sky with one playfield: the entry of the line {@code L} is
 *            {@code cameraY / divisor + L}, 4 by default (copper.md, "Colours": 2 in world 6).
 * @param interlace {@code true} if the stage alternates the two colours (flag {@code INTERLACE},
 *            docs/reference/formats/stage.md), {@code false} by default.
 */
public record ThemeSky(int[] lines, int[] first, int[] second, int[] mean, int divisor, boolean interlace)
{
    /** Default part of the camera that moves the sky with one playfield (copper.md, "Colours"). */
    public static final int DEFAULT_DIVISOR = 4;
    /** Member of the second colour. */
    private static final String MEMBER_SECOND = "second";
    /** Member of the mean colour. */
    private static final String MEMBER_MEAN = "mean";
    /** Member of the divisor. */
    private static final String MEMBER_DIVISOR = "divisor";

    /**
     * Read the sky of a theme file.
     * 
     * @param sky The part of the theme file.
     * @return The sky.
     * @throws com.b3dgs.lionengine.DefinitionException If the part is refused.
     */
    public static ThemeSky read(JsonValue sky)
    {
        final JsonObject object = ThemeJson.object(sky);
        final JsonArray stops = ThemeJson.array(object, "stops");
        if (stops.size() == 0)
        {
            throw ThemeJson.refuse(stops, "At least one stop is expected");
        }
        final int[] lines = new int[stops.size()];
        final int[] first = new int[lines.length];
        final int[] second = new int[lines.length];
        final int[] mean = new int[lines.length];
        for (int i = 0; i < lines.length; i++)
        {
            final JsonObject stop = ThemeJson.object(stops.get(i));
            lines[i] = ThemeJson.integer(stop, "line");
            if (i > 0 && lines[i] <= lines[i - 1])
            {
                throw ThemeJson.refuse(stop, "The lines of the stops must increase");
            }
            first[i] = ThemeJson.color(stop, "first");
            second[i] = stop.has(MEMBER_SECOND) ? ThemeJson.color(stop, MEMBER_SECOND) : first[i];
            mean[i] = stop.has(MEMBER_MEAN) ? ThemeJson.color(stop, MEMBER_MEAN) : first[i];
        }
        final int divisor = ThemeJson.integer(object, MEMBER_DIVISOR, DEFAULT_DIVISOR);
        if (divisor < 1)
        {
            throw ThemeJson.refuse(object.get(MEMBER_DIVISOR), "The divisor must be positive");
        }
        return new ThemeSky(lines, first, second, mean, divisor, ThemeJson.flag(object, "interlace"));
    }

    /**
     * Get the stop of an entry.
     * 
     * @param entry The entry of the list.
     * @return The index of the last stop at or before the entry, 0 before the first one.
     */
    public int stop(int entry)
    {
        int low = 0;
        int high = lines.length - 1;
        while (low < high)
        {
            final int middle = (low + high + 1) >>> 1;
            if (lines[middle] <= entry)
            {
                low = middle;
            }
            else
            {
                high = middle - 1;
            }
        }
        return low;
    }

    /**
     * Get a colour of an entry.
     * 
     * @param entry The entry of the list.
     * @param shown The colour shown.
     * @return The colour, {@code 0xRRGGBB}.
     */
    public int color(int entry, SkyColor shown)
    {
        final int stop = stop(entry);
        return switch (shown)
        {
            case FIRST -> first[stop];
            case SECOND -> second[stop];
            case MEAN -> mean[stop];
        };
    }

    /**
     * Get a colour of an entry, the black of a last stop replaced by the colour of the stop before it: the lists of
     * 3-1, 3-2, 3-3, 5-1, 7-1 and 8-1 end on black, which the original shows on a few lines at the bottom of the map
     * and the taller views would show on more (owner: the colour before the black is repeated instead).
     * 
     * @param entry The entry of the list.
     * @param shown The colour shown.
     * @return The colour, {@code 0xRRGGBB}.
     */
    public int colorWithoutEnd(int entry, SkyColor shown)
    {
        final int color = color(entry, shown);
        final int stop = stop(entry);
        if (color == 0 && stop > 0 && stop == lines.length - 1)
        {
            return color(lines[stop - 1], shown);
        }
        return color;
    }

    @Override
    public boolean equals(Object object)
    {
        return object instanceof ThemeSky other && Arrays.deepEquals(components(), other.components());
    }

    @Override
    public int hashCode()
    {
        return Arrays.deepHashCode(components());
    }

    @Override
    public String toString()
    {
        return "ThemeSky[lines=" + Arrays.toString(lines) + ", first=" + Arrays.toString(first) + ", second="
               + Arrays.toString(second) + ", mean=" + Arrays.toString(mean) + ", divisor=" + divisor + ", interlace="
               + interlace + "]";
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
            lines,
            first,
            second,
            mean,
            Integer.valueOf(divisor),
            Boolean.valueOf(interlace)
        };
    }
}
