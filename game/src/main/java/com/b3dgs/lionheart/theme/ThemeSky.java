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
import com.b3dgs.lionengine.graphics.Argb;

/**
 * The sky of a theme: the colour 0, behind everything, by entry of its list (docs/reference/formats/copper.md,
 * "Colours"). Each stop holds the two colours the original shows in turn and their mean; an entry takes the colours
 * of the last stop at or before it, the first stop before the first one, the last one after the end ({@code extend}
 * {@code repeat-last}).
 * 
 * <pre>
 * "sky": {"lines": 208, "extend": "repeat-last", "divisor": 4, "interlace": true,
 *         "stops": [{"line": 0, "first": "030", "second": "031", "mean": "003309"}]}
 * "sky": {"fill": true, "stops": [{"line": 0, "first": "05c"}, {"line": 160, "first": "bef"}]}
 * </pre>
 * 
 * <p>
 * With {@code fill}, the entries between two stops are filled: each one is mixed from both by its place, its two
 * colours rounded to the depth of the theme ({@link ThemeFile#colorDepth()}), and the sky here has a stop for each
 * entry where a colour changes. An entry is one line of the picture, so the colour 0 changes once per line at most. The
 * mean of a filled entry is the one of its two colours inside the limits of the Amiga, as the generator writes it, else
 * it is mixed too. Without {@code fill} a stop keeps its colours to the next one, as the lists of the original do.
 * </p>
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
    /** Largest number of entries from the first stop to the last one of a filled sky. */
    public static final int MAX_FILL = 4096;
    /** Member of the second colour. */
    private static final String MEMBER_SECOND = "second";
    /** Member of the mean colour. */
    private static final String MEMBER_MEAN = "mean";
    /** Member of the filling. */
    private static final String MEMBER_FILL = "fill";
    /** Arrays of a sky: the lines, the two colours, their mean. */
    private static final int COLUMNS = 4;
    /** Weight of the mean of two colours. */
    private static final double HALF = 0.5;
    /** Member of the divisor. */
    private static final String MEMBER_DIVISOR = "divisor";

    /**
     * Read the sky of a theme file without limit of its colours.
     * 
     * @param sky The part of the theme file.
     * @return The sky.
     * @throws com.b3dgs.lionengine.DefinitionException If the part is refused.
     */
    public static ThemeSky read(JsonValue sky)
    {
        return read(sky, ThemeColor.FULL_DEPTH);
    }

    /**
     * Read the sky of a theme file.
     * 
     * @param sky The part of the theme file.
     * @param depth The bits per component of the entries filled.
     * @return The sky.
     * @throws com.b3dgs.lionengine.DefinitionException If the part is refused.
     */
    public static ThemeSky read(JsonValue sky, int depth)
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
        final ThemeSky read = new ThemeSky(lines,
                                           first,
                                           second,
                                           mean,
                                           divisor,
                                           ThemeJson.flag(object, "interlace"));
        return ThemeJson.flag(object, MEMBER_FILL) ? fill(read, object, depth) : read;
    }

    /**
     * Fill the entries between the stops of a sky.
     * 
     * @param read The sky.
     * @param object The part of the theme file.
     * @param depth The bits per component of the colours.
     * @return The sky filled.
     */
    private static ThemeSky fill(ThemeSky read, JsonObject object, int depth)
    {
        final int[] lines = read.lines;
        if ((long) lines[lines.length - 1] - lines[0] > MAX_FILL)
        {
            throw ThemeJson.refuse(object.get(MEMBER_FILL), "At most " + MAX_FILL + " lines can be filled");
        }
        return read.fill(depth);
    }

    /**
     * Fill the entries between the stops.
     * 
     * @param depth The bits per component of the colours.
     * @return The sky, a stop where a colour changes.
     */
    private ThemeSky fill(int depth)
    {
        final int count = lines[lines.length - 1] - lines[0] + 1;
        final int[][] filled = new int[COLUMNS][count];
        int size = 0;
        for (int entry = lines[0]; entry <= lines[lines.length - 1]; entry++)
        {
            final int stop = stop(entry);
            final int next = Math.min(stop + 1, lines.length - 1);
            final double way = next == stop ? 0.0 : (entry - lines[stop]) / (double) (lines[next] - lines[stop]);
            final int one = ThemeColor.round(Argb.mix(first[stop], first[next], way), depth);
            final int two = ThemeColor.round(Argb.mix(second[stop], second[next], way), depth);
            final int both = way > 0.0 && depth == ThemeColor.AMIGA_DEPTH
                             ? Argb.mix(one, two, HALF)
                             : Argb.mix(mean[stop], mean[next], way);
            final int last = size - 1;
            if (size == 0 || filled[1][last] != one || filled[2][last] != two || filled[COLUMNS - 1][last] != both)
            {
                filled[0][size] = entry;
                filled[1][size] = one;
                filled[2][size] = two;
                filled[COLUMNS - 1][size] = both;
                size++;
            }
        }
        return new ThemeSky(Arrays.copyOf(filled[0], size),
                            Arrays.copyOf(filled[1], size),
                            Arrays.copyOf(filled[2], size),
                            Arrays.copyOf(filled[COLUMNS - 1], size),
                            divisor,
                            interlace);
    }

    /**
     * Get the sky in a tint.
     * 
     * @param tint The tint.
     * @return The sky, itself without tint. The mean is never rounded: it is what the eye sees of the two colours, not
     *         a colour of the screen.
     */
    ThemeSky withTint(ThemeTint tint)
    {
        if (tint.isNone())
        {
            return this;
        }
        final int[] one = first.clone();
        final int[] two = second.clone();
        tint.apply(one, 0, one.length);
        tint.apply(two, 0, two.length);
        final int[] both = new int[mean.length];
        for (int i = 0; i < both.length; i++)
        {
            both[i] = Argb.mix(mean[i], tint.color(), tint.amount());
        }
        return new ThemeSky(lines, one, two, both, divisor, interlace);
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
